import { useCallback, useEffect, useState } from 'react';
import type {
  ApiError,
  ContentReportResponse,
  ModerationAction,
  ModerationActionResultResponse,
  ModerationAuditLogResponse,
} from '@conectauce/contracts';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';

interface ModerationPanelProps {
  accessToken: string | null;
}

export function ModerationPanel({ accessToken }: ModerationPanelProps) {
  const [reports, setReports] = useState<ContentReportResponse[]>([]);
  const [auditLogs, setAuditLogs] = useState<ModerationAuditLogResponse[]>([]);
  const [reasonByReport, setReasonByReport] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadQueue = useCallback(async () => {
    if (!accessToken) return;
    setLoading(true);
    setError(null);
    try {
      const headers = { Authorization: `Bearer ${accessToken}` };
      const [repRes, audRes] = await Promise.all([
        fetch(`${API_BASE_URL}/api/v1/moderacion/reportes`, { headers }),
        fetch(`${API_BASE_URL}/api/v1/moderacion/auditoria`, { headers }),
      ]);
      if (!repRes.ok) {
        const err = (await repRes.json()) as ApiError;
        throw new Error(err.message || `Error ${repRes.status}`);
      }
      setReports((await repRes.json()) as ContentReportResponse[]);
      if (audRes.ok) {
        setAuditLogs((await audRes.json()) as ModerationAuditLogResponse[]);
      }
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'No se pudo cargar la cola de moderación');
    } finally {
      setLoading(false);
    }
  }, [accessToken]);

  useEffect(() => {
    void loadQueue();
  }, [loadQueue]);

  async function handleAction(reportId: string, action: ModerationAction) {
    if (!accessToken) return;
    const reason = (reasonByReport[reportId] ?? '').trim() || `Acción ${action} ejecutada por moderación`;
    setError(null);
    try {
      const response = await fetch(`${API_BASE_URL}/api/v1/moderacion/reportes/${reportId}/acciones`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${accessToken}`,
        },
        body: JSON.stringify({ action, reason }),
      });
      if (!response.ok) {
        const err = (await response.json()) as ApiError;
        throw new Error(err.message || `Error ${response.status}`);
      }
      const result = (await response.json()) as ModerationActionResultResponse;
      setReports((prev) => prev.filter((item) => item.id !== result.report.id));
      setAuditLogs((prev) => [result.auditLog, ...prev]);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'No se pudo aplicar la acción');
    }
  }

  return (
    <section className="moderation-panel" aria-label="Panel de Moderación">
      <div className="moderation-header">
        <div>
          <span className="feature-number">BC-05 / MODERACIÓN (RN-04)</span>
          <h2>Cola de revisión y auditoría</h2>
        </div>
        <button type="button" className="secondary-button" onClick={() => void loadQueue()} disabled={loading || !accessToken}>
          {loading ? 'Actualizando…' : 'Actualizar cola'}
        </button>
      </div>

      {!accessToken && (
        <p className="muted-note">Inicia sesión con rol MODERATOR o ADMIN para gestionar reportes pendientes.</p>
      )}
      {error && <p className="error-message">{error}</p>}

      {accessToken && reports.length === 0 && !loading && !error && (
        <p className="muted-note">No hay reportes pendientes de revisión.</p>
      )}

      <div className="moderation-list">
        {reports.map((report) => (
          <article key={report.id} className="moderation-card">
            <div className="moderation-meta">
              <strong>{report.contentType}</strong>
              <span>ID contenido: {report.contentId}</span>
            </div>
            <p>Motivo: {report.reason}</p>
            <input
              type="text"
              placeholder="Justificación de la acción (mín. 5 caracteres)"
              value={reasonByReport[report.id] ?? ''}
              onChange={(e) =>
                setReasonByReport((prev) => ({ ...prev, [report.id]: e.target.value }))
              }
            />
            <div className="moderation-actions">
              <button type="button" className="secondary-button" onClick={() => void handleAction(report.id, 'DISMISS_REPORT')}>
                Descartar
              </button>
              <button type="button" className="secondary-button" onClick={() => void handleAction(report.id, 'HIDE_CONTENT')}>
                Ocultar
              </button>
              <button type="button" className="danger-button" onClick={() => void handleAction(report.id, 'DELETE_CONTENT')}>
                Eliminar
              </button>
              {report.targetAuthorId && (
                <button type="button" className="danger-button" onClick={() => void handleAction(report.id, 'SUSPEND_USER')}>
                  Suspender usuario
                </button>
              )}
            </div>
          </article>
        ))}
      </div>

      {auditLogs.length > 0 && (
        <div className="audit-section">
          <h3>Registro de auditoría reciente</h3>
          <ul className="audit-list">
            {auditLogs.map((log) => (
              <li key={log.id}>
                <strong>{log.action}</strong> · {log.contentType} · {log.reason}
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}
