-- 10-12-2026 · Recorrido guiado de la Sala (propuesta B · El foco, elegida por CG).
-- Qué paradas del recorrido ya vio cada persona, para no mostrárselas otra vez. También dónde iba si cerró a la
-- mitad (fila «pausa») y si ya retomó una vez (fila «retomado»). Es «tu actividad en la Sala» (política, punto 2):
-- sale en «Descargar mis datos». No guarda nada en el navegador (política, punto 9).
--
-- ORDEN: va ANTES de desplegar el Worker que la usa. Sin ella la Sala sigue andando, pero el recorrido no recuerda.
--   npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-10-recorrido.sql
-- Es segura de repetir (if not exists).

create table if not exists recorrido (
  persona_id text not null,
  parada text not null,   -- la parada vista («hoja», «cuenta», «hoja:marcar»), o «pausa» / «retomado»
  donde text,             -- solo en «pausa»: la parada donde iba
  vista_en integer not null,
  primary key (persona_id, parada)
);
