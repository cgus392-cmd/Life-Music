-- 2.2.0 · Reporte de fallas (ficha docs/versiones/2.2.0/ficha-tecnica.md §4, 07-12-2026).
-- OJO: va en la base APARTE lifemusic-uso (binding USO del Worker de la Sala), no en lifemusic-equipo.
-- Guarda el numero al azar de la instalacion (no el nombre ni la cuenta). Se borra a los 90 dias (Cron).
-- Idempotente. Se aplica despues de crear la base:
--   npx wrangler d1 create lifemusic-uso
--   npx wrangler d1 execute lifemusic-uso --remote --file migraciones/2026-12-07-uso-fallas.sql
create table if not exists fallas_grupos (
  firma            text primary key,      -- 24 hex: version + tipo de error + primeros marcos
  error            text not null,         -- la primera linea, limpia
  donde            text,                  -- el primer marco («at …»)
  codigo           integer not null,      -- codigo de version (37 = 2.1.2)
  version          text not null,
  veces            integer not null default 0,
  primera          integer not null,      -- ms
  ultima           integer not null,      -- ms
  resuelta_en      text,                  -- version en que CG la marco resuelta (p. ej. 2.2.1)
  resuelta_cuando  integer,
  reabierta        integer not null default 0  -- volvio despues de marcarla resuelta
);
create index if not exists fallas_grupos_por_ultima on fallas_grupos (ultima);

create table if not exists fallas (
  id           integer primary key autoincrement,
  firma        text not null,
  instalacion  text not null,             -- numero al azar del telefono (lo puede borrar la persona)
  recibida     integer not null,
  ocurrio      integer,
  version      text not null,
  codigo       integer not null,
  modelo       text,
  android      text,
  sdk          integer,
  pantalla     text,
  memoria      integer,                   -- MB libres
  automatico   integer not null default 0,
  pila         text not null
);
create index if not exists fallas_por_firma on fallas (firma, recibida);
create index if not exists fallas_por_instalacion on fallas (instalacion);
create index if not exists fallas_por_recibida on fallas (recibida);

-- Cupos del dia: por telefono, por conexion (huella con la PIMIENTA, nunca la IP) y el total ('*').
create table if not exists fallas_cupo (
  clave  text not null,
  dia    text not null,                   -- AAAA-MM-DD en Colombia
  n      integer not null default 0,
  primary key (clave, dia)
);
