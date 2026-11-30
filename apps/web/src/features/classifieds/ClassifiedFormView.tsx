import { useEffect, useState } from 'react';
import type {
  ClassifiedCategory,
  ClassifiedImage,
  ClassifiedListing,
  ClassifiedStatus,
} from '@conectauce/contracts';
import {
  ApiClientError,
  createClassified,
  deleteClassifiedImage,
  fetchClassifiedById,
  resolveImageUrl,
  updateClassified,
  uploadClassifiedImage,
} from '../../api/classifieds';
import {
  CATEGORY_LABELS,
  CATEGORY_OPTIONS,
  EDITABLE_STATUSES,
  STATUS_LABELS,
} from './labels';

const MAX_IMAGES = 5;
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const ALLOWED_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);

interface ClassifiedFormViewProps {
  initialListing?: ClassifiedListing;
  onCancel: () => void;
  onSaved: (listing: ClassifiedListing) => void;
}

interface PendingFile {
  file: File;
  previewUrl: string;
}

export function ClassifiedFormView({
  initialListing,
  onCancel,
  onSaved,
}: ClassifiedFormViewProps) {
  const isEditing = Boolean(initialListing);

  const [title, setTitle] = useState(initialListing?.title ?? '');
  const [description, setDescription] = useState(initialListing?.description ?? '');
  const [category, setCategory] = useState<ClassifiedCategory>(
    initialListing?.category ?? 'BOOKS',
  );
  const [price, setPrice] = useState(
    initialListing !== undefined ? String(initialListing.price) : '',
  );
  const [status, setStatus] = useState<Exclude<ClassifiedStatus, 'DELETED'>>(
    initialListing && initialListing.status !== 'DELETED'
      ? initialListing.status
      : 'ACTIVE',
  );
  const [existingImages, setExistingImages] = useState<ClassifiedImage[]>(
    initialListing?.images ?? [],
  );
  const [pendingFiles, setPendingFiles] = useState<PendingFile[]>([]);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    return () => {
      pendingFiles.forEach((item) => URL.revokeObjectURL(item.previewUrl));
    };
  }, [pendingFiles]);

  const totalImages = existingImages.length + pendingFiles.length;

  function handleFilesSelected(event: React.ChangeEvent<HTMLInputElement>) {
    const fileList = event.target.files;
    if (!fileList || fileList.length === 0) return;

    setFormError(null);
    const nextFiles: PendingFile[] = [];
    const remainingSlots = MAX_IMAGES - totalImages;

    for (const file of Array.from(fileList)) {
      if (nextFiles.length >= remainingSlots) {
        setFormError(`Puedes adjuntar hasta ${MAX_IMAGES} imágenes por publicación.`);
        break;
      }
      if (!ALLOWED_TYPES.has(file.type)) {
        setFormError('Solo se permiten imágenes en formato JPG, PNG o WebP.');
        continue;
      }
      if (file.size > MAX_IMAGE_BYTES) {
        setFormError(`"${file.name}" supera el límite de 5 MB.`);
        continue;
      }
      nextFiles.push({ file, previewUrl: URL.createObjectURL(file) });
    }

    if (nextFiles.length > 0) {
      setPendingFiles((prev) => [...prev, ...nextFiles]);
    }
    event.target.value = '';
  }

  function removePendingFile(index: number) {
    setPendingFiles((prev) => {
      const target = prev[index];
      if (target) URL.revokeObjectURL(target.previewUrl);
      return prev.filter((_, i) => i !== index);
    });
  }

  async function removeExistingImage(imageId: string) {
    if (!initialListing) return;
    setFormError(null);
    try {
      await deleteClassifiedImage(initialListing.id, imageId);
      setExistingImages((prev) => prev.filter((img) => img.id !== imageId));
    } catch (err) {
      setFormError(
        err instanceof Error ? err.message : 'No se pudo eliminar la imagen.',
      );
    }
  }

  function validate(): boolean {
    const errors: Record<string, string> = {};
    const trimmedTitle = title.trim();
    const trimmedDescription = description.trim();
    const parsedPrice = Number(price);

    if (trimmedTitle.length < 3 || trimmedTitle.length > 150) {
      errors.title = 'El título debe tener entre 3 y 150 caracteres.';
    }
    if (trimmedDescription.length < 10 || trimmedDescription.length > 4000) {
      errors.description = 'La descripción debe tener entre 10 y 4000 caracteres.';
    }
    if (price.trim() === '' || Number.isNaN(parsedPrice) || parsedPrice < 0) {
      errors.price = 'Ingresa un precio válido mayor o igual a 0.';
    }

    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setFormError(null);
    if (!validate()) return;

    setSubmitting(true);
    try {
      const parsedPrice = Number(Number(price).toFixed(2));
      let saved: ClassifiedListing;

      if (initialListing) {
        saved = await updateClassified(initialListing.id, {
          title: title.trim(),
          description: description.trim(),
          category,
          price: parsedPrice,
          status,
        });
      } else {
        saved = await createClassified({
          title: title.trim(),
          description: description.trim(),
          category,
          price: parsedPrice,
        });
      }

      for (const pending of pendingFiles) {
        await uploadClassifiedImage(saved.id, pending.file);
      }

      const refreshed =
        pendingFiles.length > 0 ? await fetchClassifiedById(saved.id) : saved;
      onSaved(refreshed);
    } catch (err) {
      if (err instanceof ApiClientError) {
        setFormError(err.message);
        if (Object.keys(err.fieldErrors).length > 0) {
          setFieldErrors(err.fieldErrors);
        }
      } else {
        setFormError('Ocurrió un error al guardar la publicación.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="classifieds-panel">
      <div className="classifieds-header">
        <div>
          <p className="eyebrow">CLASIFICADOS UCE</p>
          <h2>{isEditing ? 'Editar publicación' : 'Nueva publicación'}</h2>
        </div>
        <button className="secondary-button" type="button" onClick={onCancel} disabled={submitting}>
          Volver
        </button>
      </div>

      {formError && <p className="alert-error" role="alert">{formError}</p>}

      <form className="classified-form" onSubmit={handleSubmit} noValidate>
        <label className="form-field">
          <span>Título</span>
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Ej. Calculadora científica Casio fx-991"
            maxLength={150}
            required
          />
          {fieldErrors.title && <small className="field-error">{fieldErrors.title}</small>}
        </label>

        <div className="form-row">
          <label className="form-field">
            <span>Categoría</span>
            <select
              value={category}
              onChange={(e) => setCategory(e.target.value as ClassifiedCategory)}
            >
              {CATEGORY_OPTIONS.map((opt) => (
                <option key={opt} value={opt}>
                  {CATEGORY_LABELS[opt]}
                </option>
              ))}
            </select>
            {fieldErrors.category && <small className="field-error">{fieldErrors.category}</small>}
          </label>

          <label className="form-field">
            <span>Precio (USD)</span>
            <input
              type="number"
              min="0"
              step="0.01"
              value={price}
              onChange={(e) => setPrice(e.target.value)}
              placeholder="0.00"
              required
            />
            {fieldErrors.price && <small className="field-error">{fieldErrors.price}</small>}
          </label>

          {isEditing && (
            <label className="form-field">
              <span>Estado</span>
              <select
                value={status}
                onChange={(e) =>
                  setStatus(e.target.value as Exclude<ClassifiedStatus, 'DELETED'>)
                }
              >
                {EDITABLE_STATUSES.map((st) => (
                  <option key={st} value={st}>
                    {STATUS_LABELS[st]}
                  </option>
                ))}
              </select>
            </label>
          )}
        </div>

        <label className="form-field">
          <span>Descripción</span>
          <textarea
            rows={5}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Describe el estado del artículo, qué incluye y punto de entrega sugerido en el campus."
            maxLength={4000}
            required
          />
          {fieldErrors.description && (
            <small className="field-error">{fieldErrors.description}</small>
          )}
        </label>

        <div className="form-field">
          <span>
            Imágenes ({totalImages}/{MAX_IMAGES})
          </span>
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp"
            multiple
            onChange={handleFilesSelected}
            disabled={totalImages >= MAX_IMAGES || submitting}
          />
          <small className="field-hint">Formatos JPG, PNG o WebP. Máximo 5 MB por imagen.</small>

          {(existingImages.length > 0 || pendingFiles.length > 0) && (
            <div className="image-preview-grid">
              {existingImages.map((img) => (
                <div key={img.id} className="image-preview-item">
                  <img src={resolveImageUrl(img.url)} alt="Imagen de publicación" />
                  <button
                    type="button"
                    className="image-remove-button"
                    onClick={() => removeExistingImage(img.id)}
                    disabled={submitting}
                  >
                    Quitar
                  </button>
                </div>
              ))}
              {pendingFiles.map((item, idx) => (
                <div key={item.previewUrl} className="image-preview-item">
                  <img src={item.previewUrl} alt={item.file.name} />
                  <button
                    type="button"
                    className="image-remove-button"
                    onClick={() => removePendingFile(idx)}
                    disabled={submitting}
                  >
                    Quitar
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="form-actions">
          <button className="secondary-button" type="button" onClick={onCancel} disabled={submitting}>
            Cancelar
          </button>
          <button className="action-button" type="submit" disabled={submitting}>
            {submitting
              ? 'Guardando...'
              : isEditing
                ? 'Guardar cambios'
                : 'Publicar artículo'}
          </button>
        </div>
      </form>
    </section>
  );
}
