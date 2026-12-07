-- 04-12-2026 · Política de datos v2 con la Sala de control nueva (pedido de CG).
-- Cada versión de la política que acepta cada persona queda guardada: es la prueba de la autorización (Ley 1581,
-- art. 9; Decreto 1377 de 2013, arts. 5 y 7). La tabla «aceptaciones» guarda solo la última; esta, todas.
--
-- ORDEN: esta migración va ANTES de desplegar el Worker que la usa (lo hace el día del cambio de Sala, bloque 9):
--   npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-04-politica-v2.sql
-- Es segura de repetir (if not exists / or ignore).

create table if not exists aceptaciones_historial (
  persona_id text not null,
  politica_version integer not null,
  mayor_edad integer not null,
  aparato text,
  aceptada_en integer not null,
  primary key (persona_id, politica_version)
);

-- Lo que ya estaba: las aceptaciones de la versión 1 y las actas firmadas (que llevan la autorización adentro).
insert or ignore into aceptaciones_historial (persona_id, politica_version, mayor_edad, aparato, aceptada_en)
  select persona_id, politica_version, mayor_edad, aparato, aceptada_en from aceptaciones;
insert or ignore into aceptaciones_historial (persona_id, politica_version, mayor_edad, aparato, aceptada_en)
  select persona_id, politica_version, mayor_edad, aparato, firmada_en from actas;

-- La versión 2 NO se enciende aquí: va en el mismo paso que publica la Sala nueva, para que el texto que se lee y el
-- número de versión cambien juntos (la Sala vieja muestra el texto de la versión 1):
--   insert or replace into config (clave, valor) values ('politica_version', '2'), ('acta_version', '2'),
--     ('politica_desde', '<fecha del cambio, AAAA-MM-DD>');
