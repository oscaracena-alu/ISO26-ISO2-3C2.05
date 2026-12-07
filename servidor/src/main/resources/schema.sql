-- =============================================================================
-- Esquema explícito de H2 (D-021)
-- CU-MED-07 · Trazabilidad de accesos a informes e imágenes DICOM (RNF-06)
--
-- Se declara la tabla de auditoría de forma idempotente para que exista aunque
-- Hibernate se ejecute con ddl-auto=update. El resto del modelo sigue siendo
-- gestionado por Hibernate.
-- =============================================================================

CREATE TABLE IF NOT EXISTS imaging_access_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    study_uid VARCHAR(128),
    doctor_username VARCHAR(100) NOT NULL,
    action_type VARCHAR(30) NOT NULL,
    accessed_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_imaging_access_action
        CHECK (action_type IN ('LIST_STUDIES', 'VIEW_DICOM'))
);

CREATE INDEX IF NOT EXISTS idx_imaging_access_patient_date
    ON imaging_access_logs (patient_id, accessed_at);

CREATE INDEX IF NOT EXISTS idx_imaging_access_study
    ON imaging_access_logs (study_uid);
