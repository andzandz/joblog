create table job_applications (
    id bigint generated always as identity primary key,
    user_id bigint not null references users(id) on delete cascade,
    created_at timestamptz not null default now(),
    company_name varchar,
    recruiter_name varchar,
    role varchar not null,
    location varchar,
    workplace_type varchar,
    employment_type varchar,
    listing_url varchar,
    status varchar not null,
    closed_by varchar,
    interview_stage int,
    interview_stage_count int,
    applied_at timestamptz,
    next_interview_at timestamptz,
    closed_at timestamptz,
    notes varchar
);

create index idx_job_applications_user_id on job_applications (user_id);