export interface ApiHealthResponse {
  application: string;
  status: 'UP' | 'DOWN';
  version: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type UserRole = 'STUDENT' | 'MODERATOR' | 'ADMIN';
export type AccountStatus = 'PENDING' | 'ACTIVE' | 'SUSPENDED' | 'DELETED';

export interface StudentProfileSummary {
  id: string;
  fullName: string;
  faculty?: string;
  career?: string;
  avatarUrl?: string;
}

export interface PublicationSummary {
  id: string;
  author: StudentProfileSummary;
  content: string;
  createdAt: string;
  commentCount: number;
  reactionCount: number;
  reactedByCurrentUser: boolean;
}

export type ClassifiedCategory =
  | 'BOOKS'
  | 'ELECTRONICS'
  | 'SUPPLIES'
  | 'CLOTHING'
  | 'SERVICES'
  | 'OTHER';

export type ClassifiedStatus = 'ACTIVE' | 'PAUSED' | 'SOLD' | 'DELETED';

export interface ClassifiedImage {
  id: string;
  url: string;
  contentType: string;
  sizeBytes: number;
  displayOrder: number;
}

export interface ClassifiedListing {
  id: string;
  title: string;
  description: string;
  category: ClassifiedCategory;
  price: number;
  status: ClassifiedStatus;
  seller: StudentProfileSummary;
  images: ClassifiedImage[];
  createdAt: string;
  updatedAt: string;
}

export interface CreateClassifiedRequest {
  title: string;
  description: string;
  category: ClassifiedCategory;
  price: number;
}

export interface UpdateClassifiedRequest extends CreateClassifiedRequest {
  status?: Exclude<ClassifiedStatus, 'DELETED'>;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  path: string;
  fieldErrors: Record<string, string>;
}
