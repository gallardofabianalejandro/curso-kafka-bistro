create schema if not exists reservations;

create table reservations.reservation
(
    id                uuid         primary key,
    reservation_code  varchar(8)   not null unique,
    customer_name     varchar(100) not null check (btrim(customer_name) <> ''),
    customer_email    varchar(254) not null check (position('@' in customer_email) > 1),
    reservation_time  timestamp(0) not null,
    party_size        integer      not null check (party_size >= 1),
    status            varchar(10)  not null check (status in ('PENDING', 'CONFIRMED', 'REJECTED')),
    assigned_table_id bigint,
    constraint reservation_table_matches_status
        check ((status = 'CONFIRMED') = (assigned_table_id is not null))
);

-- Respaldo del bloqueo: una mesa no puede tener dos reservas confirmadas. Habrá que cambiarlo con franjas horarias.
create unique index reservation_confirmed_table_idx
    on reservations.reservation (assigned_table_id) where status = 'CONFIRMED';
