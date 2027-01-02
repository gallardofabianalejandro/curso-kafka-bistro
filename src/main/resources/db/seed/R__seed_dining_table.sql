-- Mesas de ejemplo: solo en el perfil local. Se puede volver a ejecutar sin duplicar.
insert into tables.dining_table (table_number, capacity)
values ('M1', 2),
       ('M2', 2),
       ('M3', 4),
       ('M4', 4),
       ('M5', 6)
on conflict (table_number) do nothing;
