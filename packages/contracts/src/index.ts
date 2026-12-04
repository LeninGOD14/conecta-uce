/**
 * Contratos de la API REST de ConectaUCE compartidos por web y móvil.
 * Deben coincidir con los DTO de `backend/.../interfaces/rest`. Solo se agregan tipos de
 * endpoints que ya existen en el backend.
 */

// ---- Compartido ----------------------------------------------------------

export interface ApiHealthResponse {
  application: string;
  status: 'UP' | 'DOWN';
  version: string;
}

/** Formato uniforme de error (`shared/interfaces/rest/ApiError`). */
export interface ApiError {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  path: string;
  fieldErrors: Record<string, string>;
}

/**
 * Formato uniforme de listados paginados (`shared/interfaces/rest/PageResponse`).
 * Query params de la petición: `page` (base 0, por defecto 0), `size` (por defecto 20, máximo 50)
 * y `sort` (`"campo"` o `"campo,asc|desc"`).
 */
export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

// ---- Identidad (/api/v1/auth) -------------------------------------------

export type UserRole = 'STUDENT' | 'MODERATOR' | 'ADMIN';

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshRequest {
  refreshToken: string;
}

export interface UserResponse {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  faculty: string | null;
  career: string | null;
  avatarUrl: string | null;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: 'Bearer';
  /** Segundos de vida del access token. */
  expiresIn: number;
  refreshToken: string;
  user: UserResponse;
}

// ---- Foro (/api/v1/foro) -------------------------------------------------

export type QuestionStatus = 'OPEN' | 'RESOLVED' | 'CLOSED';

export interface ForumCategoryResponse {
  id: string;
  name: string;
  description: string | null;
}

export interface ForumQuestionRequest {
  categoryId: string;
  title: string;
  content: string;
}

/** El autor se referencia solo por `authorId`; no incluye datos de identidad. */
export interface ForumQuestionResponse {
  id: string;
  authorId: string;
  categoryId: string;
  title: string;
  content: string;
  status: QuestionStatus;
  createdAt: string;
  updatedAt: string;
}
