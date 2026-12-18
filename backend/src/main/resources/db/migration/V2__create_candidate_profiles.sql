CREATE TABLE candidate_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    headline VARCHAR(180),
    summary TEXT,
    city VARCHAR(120),
    avatar_url VARCHAR(1000),
    available_for_work BOOLEAN NOT NULL DEFAULT TRUE,
    phone_visible BOOLEAN NOT NULL DEFAULT FALSE,
    email_visible BOOLEAN NOT NULL DEFAULT FALSE,
    work_mode VARCHAR(20) NOT NULL DEFAULT 'ANY',
    expected_min_lpa NUMERIC(10, 2),
    expected_max_lpa NUMERIC(10, 2),
    notice_period_days INTEGER,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_profile_work_mode CHECK (work_mode IN ('ANY', 'ONSITE', 'HYBRID', 'REMOTE')),
    CONSTRAINT ck_profile_salary_range CHECK (
        expected_min_lpa IS NULL OR expected_max_lpa IS NULL OR expected_min_lpa <= expected_max_lpa
    )
);

CREATE TABLE profile_target_roles (
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    role_name VARCHAR(160) NOT NULL,
    PRIMARY KEY (profile_id, role_name)
);

CREATE TABLE profile_preferred_cities (
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    city_name VARCHAR(120) NOT NULL,
    PRIMARY KEY (profile_id, city_name)
);

CREATE TABLE profile_job_types (
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    job_type VARCHAR(40) NOT NULL,
    PRIMARY KEY (profile_id, job_type)
);

CREATE TABLE profile_skills (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    proficiency VARCHAR(24) NOT NULL,
    primary_skill BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_profile_skill UNIQUE (profile_id, name),
    CONSTRAINT ck_profile_skill_proficiency CHECK (
        proficiency IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'EXPERT')
    )
);

CREATE TABLE education_records (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    degree VARCHAR(160) NOT NULL,
    university VARCHAR(200) NOT NULL,
    field_of_study VARCHAR(160),
    start_year INTEGER,
    graduation_year INTEGER,
    score VARCHAR(40),
    achievement TEXT
);

CREATE TABLE work_experiences (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES candidate_profiles(id) ON DELETE CASCADE,
    title VARCHAR(160) NOT NULL,
    company VARCHAR(200) NOT NULL,
    employment_type VARCHAR(40) NOT NULL,
    start_date DATE,
    end_date DATE,
    is_current_role BOOLEAN NOT NULL DEFAULT FALSE,
    responsibilities TEXT,
    deliverables TEXT,
    CONSTRAINT ck_work_experience_dates CHECK (
        end_date IS NULL OR start_date IS NULL OR end_date >= start_date
    )
);

CREATE INDEX ix_profile_skills_profile_id ON profile_skills(profile_id);
CREATE INDEX ix_education_profile_id ON education_records(profile_id);
CREATE INDEX ix_experience_profile_id ON work_experiences(profile_id);
