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

export interface ChangeUserRoleRequest {
  role: UserRole;
}

// ---- Moderación (/api/v1/moderacion) -------------------------------------

export type ReportContentType = 'PUBLICACION' | 'PREGUNTA' | 'RESPUESTA' | 'ARTICULO';

export type ReportStatus = 'PENDING' | 'DISMISSED' | 'RESOLVED';

export type ModerationAction =
  | 'DISMISS_REPORT'
  | 'HIDE_CONTENT'
  | 'DELETE_CONTENT'
  | 'SUSPEND_USER';

export interface CreateReportRequest {
  contentId: string;
  contentType: ReportContentType;
  targetAuthorId?: string | null;
  reason: string;
}

export interface ContentReportResponse {
  id: string;
  reporterId: string;
  contentId: string;
  contentType: ReportContentType;
  targetAuthorId: string | null;
  reason: string;
  status: ReportStatus;
  reviewedById: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface ModerationActionRequest {
  action: ModerationAction;
  targetUserId?: string | null;
  reason: string;
}

export interface ModerationAuditLogResponse {
  id: string;
  reportId: string;
  moderatorId: string;
  action: ModerationAction;
  contentId: string;
  contentType: ReportContentType;
  targetUserId: string | null;
  reason: string;
  createdAt: string;
}

export interface ModerationActionResultResponse {
  report: ContentReportResponse;
  auditLog: ModerationAuditLogResponse;
}
