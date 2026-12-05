import { useState, type FormEvent } from 'react';
import type { ApiError, ContentReportResponse, ReportContentType } from '@conectauce/contracts';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';

interface ReportContentModalProps {
  contentId: string;
  contentType: ReportContentType;
  targetAuthorId?: string | null;
  accessToken: string | null;
  onClose: () => void;
  onReported?: (report: ContentReportResponse) => void;
}

export function ReportContentModal({
  contentId,
  contentType,
  targetAuthorId = null,
  accessToken,
  onClose,
  onReported,
}: ReportContentModalProps) {
  const [reason, setReason] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!accessToken) {
      setFeedback({ type: 'err', text: 'Debes iniciar sesión con tu correo @uce.edu.ec para reportar.' });
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      const response = await fetch(`${API_BASE_URL}/api/v1/moderacion/reportes`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${accessToken}`,
        },
        body: JSON.stringify({ contentId, contentType, targetAuthorId, reason }),
      });
      if (!response.ok) {
        const err = (await response.json()) as ApiError;
        throw new Error(err.message || `Error ${response.status}`);
      }
      const created = (await response.json()) as ContentReportResponse;
      setFeedback({ type: 'ok', text: 'Reporte enviado a moderación.' });
      onReported?.(created);
    } catch (cause) {
      setFeedback({
        type: 'err',
        text: cause instanceof Error ? cause.message : 'No se pudo enviar el reporte',
      });
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-label="Reportar contenido">
      <div className="modal-card">
        <div className="modal-header">
          <h3>Reportar contenido ({contentType})</h3>
          <button type="button" className="ghost-button" onClick={onClose}>Cerrar</button>
        </div>
        <form onSubmit={handleSubmit} className="moderation-form">
          <label htmlFor="report-reason">Motivo del reporte (mínimo 5 caracteres)</label>
          <textarea
            id="report-reason"
            required
            minLength={5}
            maxLength={500}
            rows={3}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="Describe por qué este contenido incumple las normas de ConectaUCE..."
          />
          {feedback && (
            <p className={feedback.type === 'ok' ? 'status-ok' : 'error-message'}>{feedback.text}</p>
          )}
          <div className="modal-actions">
            <button type="button" className="secondary-button" onClick={onClose}>Cancelar</button>
            <button type="submit" className="danger-button" disabled={submitting}>
              {submitting ? 'Enviando…' : 'Enviar reporte'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
