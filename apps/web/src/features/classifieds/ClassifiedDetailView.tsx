import { useState } from 'react';
import type { ClassifiedListing } from '@conectauce/contracts';
import { resolveImageUrl } from '../../api/classifieds';
import { CATEGORY_LABELS, STATUS_LABELS, formatDate, formatPrice } from './labels';

interface ClassifiedDetailViewProps {
  listing: ClassifiedListing;
  onBack: () => void;
  onEdit: (listing: ClassifiedListing) => void;
  onDelete: (listing: ClassifiedListing) => void;
}

export function ClassifiedDetailView({
  listing,
  onBack,
  onEdit,
  onDelete,
}: ClassifiedDetailViewProps) {
  const [selectedIndex, setSelectedIndex] = useState(0);
  const images = listing.images;
  const activeImage = images[selectedIndex] ?? images[0];

  return (
    <section className="classifieds-panel">
      <div className="classifieds-header">
        <div>
          <p className="eyebrow">{CATEGORY_LABELS[listing.category]}</p>
          <h2>{listing.title}</h2>
        </div>
        <div className="header-actions">
          <button className="secondary-button" type="button" onClick={onBack}>
            Mis publicaciones
          </button>
          <button className="action-button" type="button" onClick={() => onEdit(listing)}>
            Editar
          </button>
          <button className="danger-button" type="button" onClick={() => onDelete(listing)}>
            Eliminar
          </button>
        </div>
      </div>

      <div className="detail-layout">
        <div className="detail-gallery">
          {activeImage ? (
            <>
              <div className="detail-main-image">
                <img src={resolveImageUrl(activeImage.url)} alt={listing.title} />
              </div>
              {images.length > 1 && (
                <div className="detail-thumbs">
                  {images.map((img, idx) => (
                    <button
                      key={img.id}
                      type="button"
                      className={`thumb-button ${idx === selectedIndex ? 'is-selected' : ''}`}
                      onClick={() => setSelectedIndex(idx)}
                    >
                      <img src={resolveImageUrl(img.url)} alt={`Vista ${idx + 1}`} />
                    </button>
                  ))}
                </div>
              )}
            </>
          ) : (
            <div className="detail-placeholder">Sin imágenes adjuntas</div>
          )}
        </div>

        <div className="detail-info">
          <div className="detail-price-row">
            <span className="detail-price">{formatPrice(listing.price)}</span>
            <span className={`status-badge status-${listing.status.toLowerCase()}`}>
              {STATUS_LABELS[listing.status]}
            </span>
          </div>

          <h3>Descripción</h3>
          <p className="detail-description">{listing.description}</p>

          <div className="seller-card">
            <p className="eyebrow">VENDEDOR</p>
            <strong>{listing.seller.fullName}</strong>
            {(listing.seller.faculty || listing.seller.career) && (
              <p className="seller-meta">
                {[listing.seller.faculty, listing.seller.career].filter(Boolean).join(' · ')}
              </p>
            )}
          </div>

          <p className="detail-dates">
            Publicado: {formatDate(listing.createdAt)} · Actualizado: {formatDate(listing.updatedAt)}
          </p>
        </div>
      </div>
    </section>
  );
}
