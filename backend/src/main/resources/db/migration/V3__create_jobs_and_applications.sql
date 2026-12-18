CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    recruiter_id UUID NOT NULL REFERENCES users(id),
    title VARCHAR(180) NOT NULL,
    company_name VARCHAR(200) NOT NULL,
    industry VARCHAR(120),
    headquarters VARCHAR(160),
    location VARCHAR(160) NOT NULL,
    work_mode VARCHAR(20) NOT NULL,
    employment_type VARCHAR(40) NOT NULL,
    experience_level VARCHAR(60),
    salary_min_lpa NUMERIC(10, 2),
    salary_max_lpa NUMERIC(10, 2),
    description TEXT NOT NULL,
    qualifications TEXT,
    posting_date TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at DATE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_job_work_mode CHECK (work_mode IN ('ONSITE', 'HYBRID', 'REMOTE')),
    CONSTRAINT ck_job_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'PAUSED', 'CLOSED')),
    CONSTRAINT ck_job_salary_range CHECK (
        salary_min_lpa IS NULL OR salary_max_lpa IS NULL OR salary_min_lpa <= salary_max_lpa
    )
);

CREATE TABLE job_required_skills (
    job_id UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    skill_name VARCHAR(100) NOT NULL,
    PRIMARY KEY (job_id, skill_name)
);

CREATE TABLE saved_jobs (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    job_id UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    saved_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_saved_job_user_job UNIQUE (user_id, job_id)
);

CREATE TABLE resumes (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    storage_key VARCHAR(1000) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    version_number INTEGER NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    uploaded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_resume_user_version UNIQUE (user_id, version_number)
);

CREATE TABLE job_applications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    job_id UUID NOT NULL REFERENCES jobs(id),
    resume_id UUID REFERENCES resumes(id) ON DELETE SET NULL,
    status VARCHAR(24) NOT NULL,
    applied_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    withdrawn_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_job_application_user_job UNIQUE (user_id, job_id),
    CONSTRAINT ck_application_status CHECK (
        status IN ('APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'REJECTED', 'HIRED', 'WITHDRAWN')
    )
);

CREATE TABLE application_status_history (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES job_applications(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    previous_status VARCHAR(24),
    new_status VARCHAR(24) NOT NULL,
    note VARCHAR(1000),
    changed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX ix_jobs_status_posting_date ON jobs(status, posting_date DESC);
CREATE INDEX ix_jobs_recruiter_id ON jobs(recruiter_id);
CREATE INDEX ix_saved_jobs_user_saved_at ON saved_jobs(user_id, saved_at DESC);
CREATE INDEX ix_resumes_user_uploaded_at ON resumes(user_id, uploaded_at DESC);
CREATE INDEX ix_applications_user_applied_at ON job_applications(user_id, applied_at DESC);
CREATE INDEX ix_applications_job_id ON job_applications(job_id);
CREATE INDEX ix_application_history_application_changed ON application_status_history(application_id, changed_at);
