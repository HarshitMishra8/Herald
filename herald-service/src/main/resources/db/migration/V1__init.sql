create table rules (
    id                    bigserial primary key,
    name                  text        not null unique,
    event_type            text        not null,
    category              text        not null,
    priority              text        not null,
    channels              text[]      not null,
    template_key          text        not null,
    digest_window_seconds int,
    enabled               boolean     not null default true,
    created_at            timestamptz not null default now(),
    updated_at            timestamptz not null default now()
);

create index rules_event_type_idx on rules (event_type) where enabled;

create table templates (
    id           bigserial primary key,
    template_key text        not null,
    channel      text        not null,
    version      int         not null,
    subject      text,
    body         text        not null,
    active       boolean     not null default false,
    created_by   text,
    created_at   timestamptz not null default now(),
    unique (template_key, channel, version)
);

-- at most one active version per (key, channel)
create unique index templates_one_active on templates (template_key, channel) where active;

create table user_preferences (
    user_id          text primary key,
    time_zone        text        not null default 'UTC',
    quiet_start      time,
    quiet_end        time,
    email            text,
    phone            text,
    push_tokens      text[]      not null default '{}',
    muted_channels   text[]      not null default '{}',
    muted_categories text[]      not null default '{}',
    updated_at       timestamptz not null default now()
);
