create table users(
    id bigint generated always as identity primary key,
    username varchar(50) not null unique,
    password varchar(500) not null,
    enabled boolean not null
);

create table authorities (
    user_id   bigint      not null references users(id) on delete cascade,
    authority varchar(50) not null,
    primary key (user_id, authority)
);
create unique index ix_auth_username on authorities (user_id,authority);