-- Esquema del contexto delimitado de Moderación (BC-05: HU08, HU09, RN-04).

CREATE TABLE content_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id UUID NOT NULL REFERENCES app_user(id),
    content_id UUID NOT NULL,
    content_type VARCHAR(20) NOT NULL,
    target_author_id UUID REFERENCES app_user(id),
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by_id UUID REFERENCES app_user(id),
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_content_report_type CHECK (content_type IN ('PUBLICACION', 'PREGUNTA', 'RESPUESTA', 'ARTICULO')),
    CONSTRAINT ck_content_report_status CHECK (status IN ('PENDING', 'DISMISSED', 'RESOLVED')),
    CONSTRAINT ck_content_report_reason CHECK (char_length(reason) BETWEEN 5 AND 500),
    CONSTRAINT uq_content_report_unique UNIQUE (reporter_id, content_id, content_type)
);

CREATE INDEX idx_content_report_status_created ON content_report (status, created_at ASC);

CREATE TABLE moderation_audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_id UUID NOT NULL REFERENCES content_report(id) ON DELETE CASCADE,
    moderator_id UUID NOT NULL REFERENCES app_user(id),
    action VARCHAR(30) NOT NULL,
    content_id UUID NOT NULL,
    content_type VARCHAR(20) NOT NULL,
    target_user_id UUID REFERENCES app_user(id),
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_moderation_audit_action CHECK (action IN ('DISMISS_REPORT', 'HIDE_CONTENT', 'DELETE_CONTENT', 'SUSPEND_USER')),
    CONSTRAINT ck_moderation_audit_type CHECK (content_type IN ('PUBLICACION', 'PREGUNTA', 'RESPUESTA', 'ARTICULO'))
);

CREATE INDEX idx_moderation_audit_created ON moderation_audit_log (created_at DESC);
