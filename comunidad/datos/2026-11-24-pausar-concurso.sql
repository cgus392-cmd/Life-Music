-- 24-11-2026 · CG pausa El Aguinaldo: nunca se hizo publico (la 2.1.1 no se publico) y solo hay 5 participantes de prueba.
-- No borra nada: manda las etapas a 2099, asi el servidor queda en «antes» (sin inscripcion, sin puntos, sin ganadores).
-- Dejarlo terminar el 30-11 habria publicado «ganadores» con los probadores.
-- Ojo: el bombillo de la app sale por fechas fijas (Aguinaldo.visible(), hasta el 06-12); se quita en la proxima prueba.
-- Se aplica con: npx wrangler d1 execute lifemusic-comunidad --remote --file datos/2026-11-24-pausar-concurso.sql
--
-- Fechas que tenia: inscripcion 2026-11-14 a 11-18 · ronda1 11-18 a 11-22 · semifinal 11-22 a 11-26 · final 11-26 a 11-30.
-- Para reanudarlo, poner fechas nuevas en las cuatro etapas. Para volver a las de antes:
--   update nav_etapas set desde = replace(desde, '2099-', '2026-'), hasta = replace(hasta, '2099-', '2026-');

update nav_etapas set desde = replace(desde, '2026-', '2099-'), hasta = replace(hasta, '2026-', '2099-');
