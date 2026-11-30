import type {
  ApiErrorResponse,
  ClassifiedImage,
  ClassifiedListing,
  CreateClassifiedRequest,
  UpdateClassifiedRequest,
} from '@conectauce/contracts';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';

export class ApiClientError extends Error {
  readonly status: number;
  readonly code?: string;
  readonly fieldErrors: Record<string, string>;

  constructor(
    message: string,
    status: number,
    code?: string,
    fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

async function parseError(response: Response): Promise<ApiClientError> {
  try {
    const data = (await response.json()) as Partial<ApiErrorResponse>;
    return new ApiClientError(
      data.message || `Error ${response.status} al comunicarse con la API.`,
      response.status,
      data.code,
      data.fieldErrors ?? {},
    );
  } catch {
    if (response.status === 401 || response.status === 403) {
      return new ApiClientError(
        'No autorizado. Inicia sesión o levanta el backend con el perfil dev para pruebas locales.',
        response.status,
      );
    }
    return new ApiClientError(`Error ${response.status} al comunicarse con la API.`, response.status);
  }
}

async function requestJson<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {}),
    },
  });

  if (!response.ok) {
    throw await parseError(response);
  }
  return (await response.json()) as T;
}

export function resolveImageUrl(url: string): string {
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url;
  }
  return `${API_BASE_URL}${url}`;
}

export function fetchMyClassifieds(): Promise<ClassifiedListing[]> {
  return requestJson<ClassifiedListing[]>('/api/v1/clasificados/mine');
}

export function fetchClassifiedById(id: string): Promise<ClassifiedListing> {
  return requestJson<ClassifiedListing>(`/api/v1/clasificados/${id}`);
}

export function createClassified(payload: CreateClassifiedRequest): Promise<ClassifiedListing> {
  return requestJson<ClassifiedListing>('/api/v1/clasificados', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateClassified(
  id: string,
  payload: UpdateClassifiedRequest,
): Promise<ClassifiedListing> {
  return requestJson<ClassifiedListing>(`/api/v1/clasificados/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export async function deleteClassified(id: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}/api/v1/clasificados/${id}`, {
    method: 'DELETE',
  });
  if (!response.ok) {
    throw await parseError(response);
  }
}

export async function uploadClassifiedImage(
  listingId: string,
  file: File,
): Promise<ClassifiedImage> {
  const formData = new FormData();
  formData.append('file', file);

  const response = await fetch(`${API_BASE_URL}/api/v1/clasificados/${listingId}/images`, {
    method: 'POST',
    body: formData,
  });

  if (!response.ok) {
    throw await parseError(response);
  }
  return (await response.json()) as ClassifiedImage;
}

export async function deleteClassifiedImage(listingId: string, imageId: string): Promise<void> {
  const response = await fetch(
    `${API_BASE_URL}/api/v1/clasificados/${listingId}/images/${imageId}`,
    { method: 'DELETE' },
  );
  if (!response.ok) {
    throw await parseError(response);
  }
}
