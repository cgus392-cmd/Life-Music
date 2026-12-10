-- 2.2.0 · Registro en linea y estadisticas de uso (ficha docs/versiones/2.2.0/ficha-tecnica.md §5 y §6, 07-12-2026).
-- OJO: va en la base APARTE lifemusic-uso (binding USO), como las fallas. Solo llega de quien prendio
-- «Estadisticas de uso»; el nombre, solo de quien prendio «Aparecer con mi nombre» y no es menor de edad.
-- Idempotente. Se aplica despues de crear la base:
--   npx wrangler d1 execute lifemusic-uso --remote --file migraciones/2026-12-07-uso-registro.sql
create table if not exists instalaciones (
  instalacion      text primary key,          -- numero al azar del telefono (la persona lo puede borrar)
  creada           integer not null,
  visto            integer not null,          -- ultima señal guardada (ms)
  nombre           text,                      -- solo con su sí («Aparecer con mi nombre»)
  permiso_version  integer,                   -- version de la politica que acepto (prueba de la autorizacion)
  permiso_en       integer,                   -- cuando dio el sí
  version          text,
  codigo           integer,
  modelo           text,
  android          text,
  sdk              integer,
  idioma           text,
  pais             text,                      -- lo da Cloudflare (sin GPS)
  pantalla         text,                      -- que parte de la app estaba usando
  sonando          integer not null default 0,
  dia              text not null,             -- el dia (Colombia) de los totales de abajo
  minutos_app      integer not null default 0,
  minutos_escucha  integer not null default 0,
  funciones        text,                      -- JSON: veces que uso cada funcion ese dia
  compartido       text                       -- JSON: veces que compartio cancion/lista/... (nunca cual)
);
create index if not exists instalaciones_por_visto on instalaciones (visto);

create table if not exists uso_dia (
  instalacion      text not null,
  dia              text not null,
  minutos_app      integer not null,
  minutos_escucha  integer not null,
  funciones        text,
  compartido       text,
  version          text,
  primary key (instalacion, dia)
);
create index if not exists uso_dia_por_dia on uso_dia (dia);

-- Lo que se lleva gastado hoy de señales (para no pasarse del cupo gratis de D1).
create table if not exists senal_cupo (
  clave  text not null,
  dia    text not null,
  n      integer not null default 0,
  primary key (clave, dia)
);

-- Los totales que deja el Cron cada hora para la Sala.
create table if not exists uso_resumen (
  clave     text primary key,
  valor     text not null,
  hecho_en  integer not null
);
