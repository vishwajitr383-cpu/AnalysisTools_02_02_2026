CREATE TABLE resume_analyses (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    resume_id UUID NOT NULL REFERENCES resumes(id) ON DELETE CASCADE,
    job_id UUID REFERENCES jobs(id) ON DELETE SET NULL,
    overall_ats_score DOUBLE PRECISION NOT NULL,
    technical_skills_score DOUBLE PRECISION NOT NULL,
    experience_match_score DOUBLE PRECISION NOT NULL,
    formatting_score DOUBLE PRECISION NOT NULL,
    keyword_density_score DOUBLE PRECISION NOT NULL,
    provider VARCHAR(40) NOT NULL,
    analyzed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE analysis_strengths (
    analysis_id UUID NOT NULL REFERENCES resume_analyses(id) ON DELETE CASCADE,
    item VARCHAR(500) NOT NULL
);

CREATE TABLE analysis_skill_gaps (
    analysis_id UUID NOT NULL REFERENCES resume_analyses(id) ON DELETE CASCADE,
    item VARCHAR(500) NOT NULL
);

CREATE TABLE analysis_suggestions (
    analysis_id UUID NOT NULL REFERENCES resume_analyses(id) ON DELETE CASCADE,
    item VARCHAR(1000) NOT NULL
);

CREATE INDEX ix_analysis_user_analyzed_at ON resume_analyses(user_id, analyzed_at DESC);
CREATE INDEX ix_analysis_resume_id ON resume_analyses(resume_id);
