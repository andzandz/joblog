create table tags (
    id bigint generated always as identity primary key,
    user_id bigint not null references users(id) on delete cascade,
    created_at timestamptz not null,
    name varchar,
    description varchar
);

create index idx_tags_user_id on tags (user_id);