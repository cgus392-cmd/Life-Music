-- 01-12-2026 · CG reanuda El Aguinaldo (30-11): va del 2 al 10 de diciembre, hora de Colombia.
-- Etapas: inscripcion el 2 · ronda 1 del 3 al 5 · semifinal del 6 al 8 · final el 9 y el 10. Ganadores desde el 11.
-- Se aplica SOLO con la orden de CG:
--   npx wrangler d1 execute lifemusic-comunidad --remote --file datos/2026-12-01-reanudar-concurso.sql
-- Para volver a pausarlo: datos/2026-11-24-pausar-concurso.sql (o fechas en 2099 a mano).

update nav_etapas set desde = '2026-12-02T00:00:00-05:00', hasta = '2026-12-03T00:00:00-05:00', pasan = null where id = 'inscripcion';
update nav_etapas set desde = '2026-12-03T00:00:00-05:00', hasta = '2026-12-06T00:00:00-05:00', pasan = null where id = 'ronda1';  -- null = la mitad de arriba, hasta 8
update nav_etapas set desde = '2026-12-06T00:00:00-05:00', hasta = '2026-12-09T00:00:00-05:00', pasan = 4    where id = 'semifinal';
update nav_etapas set desde = '2026-12-09T00:00:00-05:00', hasta = '2026-12-11T00:00:00-05:00', pasan = 3    where id = 'final';

-- La actividad del ensayo de los probadores (14 al 24-11) contaria en la ronda 1 nueva. Borrarla SOLO con el si de CG
-- (los inscritos se quedan con su codigo; lo que se borra son puntos, minutos e invitaciones del ensayo):
--   delete from nav_puntos;
--   delete from nav_escucha;
--   delete from nav_invitaciones;
