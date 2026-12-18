ALTER TABLE job_applications
    ADD COLUMN analysis_id UUID REFERENCES resume_analyses(id) ON DELETE SET NULL;

CREATE INDEX ix_applications_analysis_id ON job_applications(analysis_id);
