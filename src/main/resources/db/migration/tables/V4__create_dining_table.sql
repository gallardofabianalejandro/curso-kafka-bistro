create schema if not exists tables;

create table tables.dining_table
(
    id           bigint generated always as identity primary key,
    table_number varchar(10) not null unique,
    capacity     integer     not null check (capacity >= 1)
);
