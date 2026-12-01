create table job_application_tag (
    job_application_id bigint not null references job_applications (id) on delete cascade,
    tag_id bigint not null references tags (id) on delete cascade,
    primary key (job_application_id, tag_id)
);

create index idx_job_application_tag_tag_id on job_application_tag (tag_id);