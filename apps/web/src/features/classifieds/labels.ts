import type { ClassifiedCategory, ClassifiedStatus } from '@conectauce/contracts';

export const CATEGORY_LABELS: Record<ClassifiedCategory, string> = {
  BOOKS: 'Libros y apuntes',
  ELECTRONICS: 'Electrónica',
  SUPPLIES: 'Útiles y materiales',
  CLOTHING: 'Ropa y accesorios',
  SERVICES: 'Servicios estudiantiles',
  OTHER: 'Otros',
};

export const CATEGORY_OPTIONS: ClassifiedCategory[] = [
  'BOOKS',
  'ELECTRONICS',
  'SUPPLIES',
  'CLOTHING',
  'SERVICES',
  'OTHER',
];

export const STATUS_LABELS: Record<ClassifiedStatus, string> = {
  ACTIVE: 'Activa',
  PAUSED: 'Pausada',
  SOLD: 'Vendida',
  DELETED: 'Eliminada',
};

export const EDITABLE_STATUSES: Array<Exclude<ClassifiedStatus, 'DELETED'>> = [
  'ACTIVE',
  'PAUSED',
  'SOLD',
];

export function formatPrice(price: number): string {
  return new Intl.NumberFormat('es-EC', {
    style: 'currency',
    currency: 'USD',
    minimumFractionDigits: 2,
  }).format(price);
}

export function formatDate(isoDate: string): string {
  return new Intl.DateTimeFormat('es-EC', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(isoDate));
}
