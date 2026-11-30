/**
 * Página de prueba del login (issue #1). Solo desarrollo: se sirve en /auth-test.html con
 * `npm run dev:web` y no forma parte del build de producción.
 * Las llamadas van a /api/... y el proxy de Vite las reenvía al backend en localhost:8080.
 */
import './auth-test.css';

interface UserResponse {
  id: string;
  email: string;
  fullName: string;
  role: string;
  faculty: string | null;
  career: string | null;
  avatarUrl: string | null;
}

interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  refreshToken: string;
  user: UserResponse;
}

interface ApiError {
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}

interface CallResult<T = unknown> {
  status: number;
  data: T | null;
}

const DEV_EMAIL = 'prueba@uce.edu.ec';
const DEV_PASSWORD = 'ConectaUCE_dev_2026';

const $ = <T extends HTMLElement>(id: string): T => {
  const element = document.getElementById(id);
  if (!element) throw new Error(`Falta el elemento #${id}`);
  return element as T;
};

// ---------- Llamadas a la API y registro ----------

const logList = $<HTMLOListElement>('log');

async function call<T = unknown>(
  method: 'GET' | 'POST',
  path: string,
  options: { body?: unknown; token?: string } = {},
): Promise<CallResult<T>> {
  const headers: Record<string, string> = {};
  if (options.body !== undefined) headers['Content-Type'] = 'application/json';
  if (options.token) headers.Authorization = `Bearer ${options.token}`;

  const started = performance.now();
  let status = 0;
  let data: T | null = null;
  try {
    const response = await fetch(path, {
      method,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
    status = response.status;
    const text = await response.text();
    data = text ? (JSON.parse(text) as T) : null;
  } catch {
    data = null;
  }
  addLogEntry(method, path, options.body, status, data, Math.round(performance.now() - started));
  return { status, data };
}

function addLogEntry(method: string, path: string, body: unknown, status: number,
    data: unknown, ms: number): void {
  const item = document.createElement('li');
  const head = document.createElement('div');
  head.className = 'log-head';

  const badge = document.createElement('span');
  badge.className = `status s${String(status).charAt(0)}`;
  badge.textContent = status === 0 ? 'sin conexión' : String(status);

  const line = document.createElement('code');
  line.textContent = `${method} ${path}`;

  const time = document.createElement('span');
  time.className = 'ms';
  time.textContent = `${ms} ms`;

  head.append(badge, line, time);
  item.append(head);

  const details = document.createElement('details');
  const summary = document.createElement('summary');
  summary.textContent = 'Ver detalle';
  const pre = document.createElement('pre');
  const parts: string[] = [];
  if (body !== undefined) parts.push(`→ ${JSON.stringify(maskSecrets(body), null, 2)}`);
  parts.push(status === 0
    ? '← No se pudo conectar. ¿Está corriendo el backend en el puerto 8080?'
    : `← ${data === null ? '(sin cuerpo)' : JSON.stringify(maskSecrets(data), null, 2)}`);
  pre.textContent = parts.join('\n\n');
  details.append(summary, pre);
  item.append(details);

  logList.prepend(item);
}

/** Oculta la contraseña y acorta los tokens en el registro. */
function maskSecrets(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(maskSecrets);
  if (value && typeof value === 'object') {
    return Object.fromEntries(Object.entries(value).map(([key, inner]) => {
      if (key === 'password') return [key, '***'];
      if ((key === 'accessToken' || key === 'refreshToken') && typeof inner === 'string') {
        return [key, `${inner.slice(0, 12)}…(${inner.length} caracteres)`];
      }
      return [key, maskSecrets(inner)];
    }));
  }
  return value;
}

$('btn-clear').addEventListener('click', () => logList.replaceChildren());

// ---------- Estado de la API ----------

async function checkHealth(): Promise<void> {
  const indicator = $('api-status');
  const { status, data } = await call<{ status?: string }>('GET', '/api/v1/health');
  const online = status === 200;
  indicator.classList.toggle('online', online);
  indicator.classList.toggle('offline', !online);
  indicator.lastChild!.textContent = online
    ? `API ${data?.status ?? 'OK'}`
    : 'API no disponible: arranca el backend';
}

// ---------- Sesión (solo en memoria) ----------

let session: AuthResponse | null = null;
let previousRefreshToken: string | null = null;
let countdownTimer: number | undefined;

function decodeJwt(token: string): Record<string, unknown> | null {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(Array.from(atob(payload))
      .map((char) => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`).join(''));
    return JSON.parse(json) as Record<string, unknown>;
  } catch {
    return null;
  }
}

function setSession(next: AuthResponse | null): void {
  if (session && next) previousRefreshToken = session.refreshToken;
  if (!next) previousRefreshToken = null;
  session = next;
  renderSession();
}

function renderSession(): void {
  $('session').hidden = !session;
  $('session-empty').hidden = Boolean(session);
  $<HTMLButtonElement>('btn-reuse').disabled = !previousRefreshToken;
  window.clearInterval(countdownTimer);
  if (!session) return;

  const user = session.user;
  const rows: [string, string][] = [
    ['Nombre', user.fullName],
    ['Correo', user.email],
    ['Rol', user.role],
    ['Facultad', user.faculty ?? '—'],
    ['Carrera', user.career ?? '—'],
    ['ID', user.id],
  ];
  $('user-data').replaceChildren(...rows.flatMap(([label, value]) => {
    const dt = document.createElement('dt');
    dt.textContent = label;
    const dd = document.createElement('dd');
    dd.textContent = value;
    return [dt, dd];
  }));

  const claims = decodeJwt(session.accessToken);
  $('claims').textContent = JSON.stringify(claims, null, 2);

  const exp = typeof claims?.exp === 'number' ? claims.exp * 1000 : Date.now() + session.expiresIn * 1000;
  const tick = () => {
    const left = Math.max(0, Math.round((exp - Date.now()) / 1000));
    $('countdown').textContent = left === 0
      ? 'vencido: usa «Renovar»'
      : `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`;
  };
  tick();
  countdownTimer = window.setInterval(tick, 1000);
}

$('toggle-claims').addEventListener('click', () => {
  const claims = $('claims');
  claims.hidden = !claims.hidden;
});

async function login(email: string, password: string): Promise<CallResult<AuthResponse>> {
  const result = await call<AuthResponse>('POST', '/api/v1/auth/login', { body: { email, password } });
  if (result.status === 200 && result.data) {
    previousRefreshToken = null;
    setSession(result.data);
  }
  return result;
}

$<HTMLFormElement>('login-form').addEventListener('submit', (event) => {
  event.preventDefault();
  void login($<HTMLInputElement>('email').value, $<HTMLInputElement>('password').value);
});

const quickCases: Record<string, { email: string; password: string }> = {
  'wrong-password': { email: DEV_EMAIL, password: 'incorrecta' },
  'unknown-email': { email: 'no.existe@uce.edu.ec', password: 'cualquiera' },
  gmail: { email: 'alguien@gmail.com', password: 'cualquiera' },
  empty: { email: '', password: '' },
};
document.querySelectorAll<HTMLButtonElement>('[data-case]').forEach((button) => {
  button.addEventListener('click', () => {
    const testCase = quickCases[button.dataset.case ?? ''];
    if (testCase) void call('POST', '/api/v1/auth/login', { body: testCase });
  });
});

$('btn-me').addEventListener('click', () => {
  if (session) void call('GET', '/api/v1/auth/me', { token: session.accessToken });
});

$('btn-refresh').addEventListener('click', async () => {
  if (!session) return;
  const result = await call<AuthResponse>('POST', '/api/v1/auth/refresh',
    { body: { refreshToken: session.refreshToken } });
  if (result.status === 200 && result.data) setSession(result.data);
});

$('btn-reuse').addEventListener('click', async () => {
  if (!previousRefreshToken) return;
  await call('POST', '/api/v1/auth/refresh', { body: { refreshToken: previousRefreshToken } });
  alert('El backend detectó un refresh token reutilizado y cerró todas las sesiones de este usuario. '
    + 'Ahora «Renovar» también devolverá 401; vuelve a iniciar sesión.');
});

$('btn-logout').addEventListener('click', async () => {
  if (!session) return;
  await call('POST', '/api/v1/auth/logout', { body: { refreshToken: session.refreshToken } });
  setSession(null);
});

$('btn-me-anon').addEventListener('click', () => void call('GET', '/api/v1/auth/me'));
$('btn-me-bad').addEventListener('click', () =>
  void call('GET', '/api/v1/auth/me', { token: 'eyJhbGciOiJIUzI1NiJ9.e30.firma-falsa' }));
$('btn-health').addEventListener('click', () => void checkHealth());
$('btn-lockout').addEventListener('click', () => void lockoutCheck());

/** 5 fallos con un correo inventado: el sexto intento debe responder 429. */
async function lockoutCheck(): Promise<string | null> {
  const email = `bloqueo.${Date.now()}@uce.edu.ec`;
  for (let attempt = 1; attempt <= 5; attempt++) {
    const { status } = await call('POST', '/api/v1/auth/login', { body: { email, password: 'mala' } });
    if (status !== 401) return `intento ${attempt} devolvió ${status}, se esperaba 401`;
  }
  const sixth = await call<ApiError>('POST', '/api/v1/auth/login', { body: { email, password: 'mala' } });
  return expect(sixth, 429, 'TOO_MANY_ATTEMPTS');
}

// ---------- Checklist de criterios de aceptación ----------

/** Devuelve null si pasa, o el motivo del fallo. */
type Check = () => Promise<string | null>;

function expect(result: CallResult, status: number, code?: string): string | null {
  if (result.status === 0) return 'sin conexión con el backend';
  if (result.status !== status) return `devolvió ${result.status}, se esperaba ${status}`;
  const actualCode = (result.data as ApiError | null)?.code;
  if (code && actualCode !== code) return `código ${actualCode ?? '(ninguno)'}, se esperaba ${code}`;
  return null;
}

// Estado compartido entre los pasos del checklist (independiente de la sesión de la izquierda).
let flow: { first?: AuthResponse } = {};

const checks: { label: string; run: Check }[] = [
  {
    label: '/api/v1/health es público → 200',
    run: async () => expect(await call('GET', '/api/v1/health'), 200),
  },
  {
    label: 'Credenciales válidas → 200 con accessToken y refreshToken',
    run: async () => {
      const result = await call<AuthResponse>('POST', '/api/v1/auth/login',
        { body: { email: DEV_EMAIL, password: DEV_PASSWORD } });
      const failure = expect(result, 200);
      if (failure) return `${failure} (¿arrancó con el perfil dev?)`;
      if (!result.data?.accessToken || !result.data.refreshToken) return 'faltan tokens en la respuesta';
      flow.first = result.data;
      return null;
    },
  },
  {
    label: 'El token es utilizable: GET /me con token → 200',
    run: async () => {
      if (!flow.first) return 'depende del login anterior';
      const result = await call<UserResponse>('GET', '/api/v1/auth/me', { token: flow.first.accessToken });
      const failure = expect(result, 200);
      if (failure) return failure;
      return result.data?.email === DEV_EMAIL ? null : `devolvió el correo ${result.data?.email}`;
    },
  },
  {
    label: 'Contraseña incorrecta → 401 INVALID_CREDENTIALS',
    run: async () => expect(await call('POST', '/api/v1/auth/login',
      { body: { email: DEV_EMAIL, password: 'incorrecta' } }), 401, 'INVALID_CREDENTIALS'),
  },
  {
    label: 'Correo inexistente → mismo 401 y mensaje (no revela si existe)',
    run: async () => {
      const wrong = await call<ApiError>('POST', '/api/v1/auth/login',
        { body: { email: DEV_EMAIL, password: 'incorrecta' } });
      const unknown = await call<ApiError>('POST', '/api/v1/auth/login',
        { body: { email: `no.existe.${Date.now()}@uce.edu.ec`, password: 'incorrecta' } });
      const failure = expect(unknown, 401, 'INVALID_CREDENTIALS');
      if (failure) return failure;
      return wrong.data?.message === unknown.data?.message ? null : 'los mensajes son distintos';
    },
  },
  {
    label: 'Correo que no es @uce.edu.ec → 400 VALIDATION_ERROR',
    run: async () => expect(await call('POST', '/api/v1/auth/login',
      { body: { email: 'alguien@gmail.com', password: 'x' } }), 400, 'VALIDATION_ERROR'),
  },
  {
    label: 'Endpoint protegido sin token → 401',
    run: async () => expect(await call('GET', '/api/v1/auth/me'), 401),
  },
  {
    label: 'Endpoint protegido con token falso → 401',
    run: async () => expect(await call('GET', '/api/v1/auth/me',
      { token: 'eyJhbGciOiJIUzI1NiJ9.e30.firma-falsa' }), 401),
  },
  {
    label: 'Refresh → 200 con tokens nuevos',
    run: async () => {
      if (!flow.first) return 'depende del login';
      const result = await call<AuthResponse>('POST', '/api/v1/auth/refresh',
        { body: { refreshToken: flow.first.refreshToken } });
      const failure = expect(result, 200);
      if (failure) return failure;
      if (result.data?.refreshToken === flow.first.refreshToken) return 'el refresh token no cambió';
      return null;
    },
  },
  {
    label: 'Logout → 204 y ese refresh token deja de servir (401)',
    run: async () => {
      const fresh = await call<AuthResponse>('POST', '/api/v1/auth/login',
        { body: { email: DEV_EMAIL, password: DEV_PASSWORD } });
      if (!fresh.data?.refreshToken) return 'no se pudo iniciar sesión';
      const refreshToken = fresh.data.refreshToken;
      const logout = expect(await call('POST', '/api/v1/auth/logout', { body: { refreshToken } }), 204);
      if (logout) return `logout ${logout}`;
      return expect(await call('POST', '/api/v1/auth/refresh', { body: { refreshToken } }),
        401, 'INVALID_REFRESH_TOKEN');
    },
  },
  {
    label: 'Reusar un refresh token ya usado → 401 INVALID_REFRESH_TOKEN',
    run: async () => {
      if (!flow.first) return 'depende del login';
      return expect(await call('POST', '/api/v1/auth/refresh',
        { body: { refreshToken: flow.first.refreshToken } }), 401, 'INVALID_REFRESH_TOKEN');
    },
  },
  {
    label: '5 fallos seguidos con el mismo correo → 429 TOO_MANY_ATTEMPTS',
    run: lockoutCheck,
  },
];

const checkList = $<HTMLOListElement>('checks');
const checkItems = checks.map(({ label }) => {
  const item = document.createElement('li');
  const icon = document.createElement('span');
  icon.className = 'icon';
  icon.textContent = '○';
  const text = document.createElement('span');
  text.textContent = label;
  const reason = document.createElement('small');
  item.append(icon, text, reason);
  checkList.append(item);
  return { item, icon, reason };
});

const note = document.createElement('li');
note.className = 'note';
note.textContent = 'Cuenta no verificada → 403: el perfil dev no crea un usuario sin verificar; '
  + 'lo cubre el test automático AuthControllerTest.shouldReturn403ForUnverifiedAccount.';
checkList.append(note);

$<HTMLButtonElement>('btn-run-all').addEventListener('click', async (event) => {
  const button = event.currentTarget as HTMLButtonElement;
  button.disabled = true;
  flow = {};
  checkItems.forEach(({ item, icon, reason }) => {
    item.className = '';
    icon.textContent = '○';
    reason.textContent = '';
  });

  let passed = 0;
  for (const [index, check] of checks.entries()) {
    const { item, icon, reason } = checkItems[index];
    item.className = 'running';
    icon.textContent = '…';
    const failure = await check.run().catch((error: unknown) => String(error));
    item.className = failure ? 'fail' : 'pass';
    icon.textContent = failure ? '✗' : '✓';
    reason.textContent = failure ?? '';
    if (!failure) passed++;
  }

  const summary = $('checks-summary');
  summary.textContent = `${passed} de ${checks.length} pruebas correctas.`
    + ' Nota: reusar el refresh token cierra todas las sesiones del usuario de prueba;'
    + ' si tenías una sesión abierta a la izquierda, vuelve a iniciar sesión.';
  summary.className = `summary ${passed === checks.length ? 'ok' : 'ko'}`;
  button.disabled = false;
});

void checkHealth();
renderSession();
