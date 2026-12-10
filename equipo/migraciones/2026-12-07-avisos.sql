-- 2.2.0 · Canal de avisos (ficha docs/versiones/2.2.0/ficha-tecnica.md §3, 07-12-2026).
-- CG publica avisos desde la Sala; la app los lee en /equipo/api/app/avisos con cache de 5 minutos.
-- No guarda datos personales. Idempotente. Se aplica antes de desplegar el Worker:
--   npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-07-avisos.sql
create table if not exists avisos (
  id           text primary key,
  titulo       text not null,                 -- hasta 60 letras
  texto        text not null,                 -- hasta 280
  tipo         text not null,                 -- novedad | evento | concurso | actualizacion
  enlace       text,                          -- https://lifemusic.app/... o pantalla:<nombre>
  desde        integer not null,              -- ms
  hasta        integer not null,              -- ms
  para         text not null default 'todos', -- todos | concurso | desde:<versionCode> (lo filtra la app)
  notificar    integer not null default 0,
  creado_en    integer not null,
  retirado_en  integer
);
create index if not exists avisos_por_hasta on avisos (hasta);

-- Textos de la app que CG cambia sin APK. Sin fila, la app usa su texto de fabrica.
create table if not exists textos_app (
  clave        text primary key,              -- p. ej. aguinaldo-tope-amigos
  texto        text not null,                 -- hasta 400
  cambiado_en  integer not null
);
