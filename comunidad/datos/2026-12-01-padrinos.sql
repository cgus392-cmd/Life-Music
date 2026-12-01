-- 01-12-2026 · Padrinos de luces (iPhone): se inscriben desde la web, prenden luces con su codigo y no compiten.
-- Se aplica SOLO con la orden de CG:
--   npx wrangler d1 execute lifemusic-comunidad --remote --file datos/2026-12-01-padrinos.sql
alter table nav_participantes add column padrino integer not null default 0;
