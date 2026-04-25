create table users (
    id bigserial primary key,
    email varchar(255) not null unique,
    full_name varchar(255) not null,
    password_hash varchar(255) not null,
    role varchar(32) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table rooms (
    id bigserial primary key,
    name varchar(255) not null unique,
    location varchar(255) not null,
    capacity integer not null,
    resources varchar(500),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table meetings (
    id bigserial primary key,
    title varchar(255) not null,
    description text,
    organizer_id bigint not null references users(id),
    room_id bigint not null references rooms(id),
    start_time timestamptz not null,
    end_time timestamptz not null,
    status varchar(32) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    check (end_time > start_time)
);

create table meeting_participants (
    id bigserial primary key,
    meeting_id bigint not null references meetings(id) on delete cascade,
    user_id bigint not null references users(id),
    attendance_status varchar(32) not null,
    unique (meeting_id, user_id)
);

create table auth_tokens (
    id bigserial primary key,
    user_id bigint not null references users(id) on delete cascade,
    token_hash varchar(64) not null unique,
    expires_at timestamptz not null,
    revoked boolean not null default false,
    created_at timestamptz not null default now(),
    last_used_at timestamptz
);

create table idempotency_records (
    id bigserial primary key,
    actor varchar(255) not null,
    idempotency_key varchar(255) not null,
    http_method varchar(16) not null,
    request_path varchar(255) not null,
    request_hash varchar(64) not null,
    response_status integer not null,
    response_body text,
    content_type varchar(255),
    created_at timestamptz not null default now(),
    unique (actor, idempotency_key, http_method, request_path)
);

create index idx_meetings_room_window on meetings (room_id, start_time, end_time);
create index idx_meetings_organizer_window on meetings (organizer_id, start_time, end_time);
create index idx_participants_user on meeting_participants (user_id);
