import type { ClassifiedListing } from '@conectauce/contracts';
import { resolveImageUrl } from '../../api/classifieds';
import { CATEGORY_LABELS, STATUS_LABELS, formatPrice } from './labels';

interface MyClassifiedsViewProps {
  listings: ClassifiedListing[];
  loading: boolean;
  error: string | null;
  onCreateNew: () => void;
  onViewDetail: (listing: ClassifiedListing) => void;
  onEdit: (listing: ClassifiedListing) => void;
  onDelete: (listing: ClassifiedListing) => void;
  onReload: () => void;
}

export function MyClassifiedsView({
  listings,
  loading,
  error,
  onCreateNew,
  onViewDetail,
  onEdit,
  onDelete,
  onReload,
}: MyClassifiedsViewProps) {
  return (
    <section className="classifieds-panel">
      <div className="classifieds-header">
        <div>
          <p className="eyebrow">MINIMARKETPLACE UCE</p>
          <h2>Mis publicaciones</h2>
        </div>
        <div className="header-actions">
          <button className="secondary-button" type="button" onClick={onReload} disabled={loading}>
            Actualizar
          </button>
          <button className="action-button" type="button" onClick={onCreateNew}>
            + Nueva publicación
          </button>
        </div>
      </div>

      {error && <p className="alert-error" role="alert">{error}</p>}

      {loading ? (
        <p className="empty-state">Cargando tus publicaciones...</p>
      ) : listings.length === 0 ? (
        <div className="empty-state">
          <p>Todavía no has publicado ningún artículo en Clasificados.</p>
          <button className="action-button" type="button" onClick={onCreateNew}>
            Crear mi primera publicación
          </button>
        </div>
      ) : (
        <div className="listings-grid">
          {listings.map((item) => {
            const cover = item.images[0];
            return (
              <article key={item.id} className="listing-card">
                <div className="listing-cover" onClick={() => onViewDetail(item)}>
                  {cover ? (
                    <img src={resolveImageUrl(cover.url)} alt={item.title} />
                  ) : (
                    <span>Sin imagen</span>
                  )}
                </div>

                <div className="listing-body">
                  <div className="listing-meta-row">
                    <span className="listing-category">{CATEGORY_LABELS[item.category]}</span>
                    <span className={`status-badge status-${item.status.toLowerCase()}`}>
                      {STATUS_LABELS[item.status]}
                    </span>
                  </div>

                  <h3>{item.title}</h3>
                  <p className="listing-price">{formatPrice(item.price)}</p>
                  <p className="listing-excerpt">{item.description}</p>

                  <div className="listing-actions">
                    <button
                      className="secondary-button"
                      type="button"
                      onClick={() => onViewDetail(item)}
                    >
                      Ver detalle
                    </button>
                    <button
                      className="secondary-button"
                      type="button"
                      onClick={() => onEdit(item)}
                    >
                      Editar
                    </button>
                    <button
                      className="danger-button"
                      type="button"
                      onClick={() => onDelete(item)}
                    >
                      Eliminar
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}
