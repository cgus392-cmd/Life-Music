-- Sala nueva (bloque 2, 04-12-2026): la serie diaria del Resumen.
-- Un Cron Trigger del Worker (cada hora, wrangler.toml) deja el número del día; el último de cada día es el que queda.
-- Claves: 'luces' (las que ve la gente en la app), 'descargas' (total de GitHub) y 'descargas:<tag>' (por versión).
-- No guarda datos personales. Idempotente. Se aplica en el cambio (ficha técnica §9, paso 1):
--   npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-04-serie.sql
create table if not exists serie (
  fecha      text not null,     -- AAAA-MM-DD en hora de Colombia
  clave      text not null,
  valor      integer not null,
  medida_en  integer not null,  -- ms de la última lectura de ese día
  primary key (fecha, clave)
);
