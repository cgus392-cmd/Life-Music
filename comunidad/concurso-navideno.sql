-- Concurso navideño (2.1.1) · tablas en la D1 de la comunidad. Bloque B2, 14-11-2026.
-- Plan y bases: docs/versiones/2.1.1/concurso-navideno.md
-- Idempotente. SIN APLICAR TODAVIA: se aplica con el «publica» de CG:
--   npx wrangler d1 execute lifemusic-comunidad --remote --file concurso-navideno.sql
--
-- Privacidad: en publico solo salen el apodo y los puntos. El nombre, el correo y las huellas
-- de los aparatos los ve CG desde la Sala de control.

-- Las etapas: inscripcion, ronda 1, semifinal y final. Las fechas las corrige CG sin tocar la app.
create table if not exists nav_etapas (
  id          text primary key,              -- 'inscripcion' | 'ronda1' | 'semifinal' | 'final'
  orden       integer not null,
  desde       text not null,                 -- fecha y hora de Colombia, ISO: '2026-11-26T00:00:00-05:00'
  hasta       text not null,
  pasan       integer                        -- cuantos clasifican al terminar (null = la mitad, maximo 8)
);

insert or ignore into nav_etapas (id, orden, desde, hasta, pasan) values
  ('inscripcion', 0, '2026-11-16T00:00:00-05:00', '2026-11-18T00:00:00-05:00', null),
  ('ronda1',      1, '2026-11-18T00:00:00-05:00', '2026-11-22T00:00:00-05:00', 8),
  ('semifinal',   2, '2026-11-22T00:00:00-05:00', '2026-11-26T00:00:00-05:00', 4),
  ('final',       3, '2026-11-26T00:00:00-05:00', '2026-11-30T00:00:00-05:00', 3);

-- Participantes. El telefono guarda id + secreto (como el reto de septiembre): solo ese telefono suma.
create table if not exists nav_participantes (
  id              text primary key,          -- numero al azar del telefono
  secreto_hash    text not null,             -- sha256 del secreto
  codigo          text not null unique,      -- el de su link: lifemusic.app/i/CODIGO (6 caracteres, sin 0/O/1/I)
  apodo           text not null,             -- lo unico que sale en la tabla publica
  nombre          text not null,
  correo          text not null collate nocase,
  mayor_de_edad   integer not null,
  aparato_hash    text not null,             -- huella del aparato: un participante por telefono
  etapa           text not null default 'ronda1',  -- hasta donde llego: 'ronda1' | 'semifinal' | 'final' | 'fuera'
  descalificado   integer not null default 0,
  motivo          text,                      -- por que lo descalifico CG (solo la Sala)
  inscrito_en     text not null default (datetime('now')),
  padrino         integer not null default 0  -- 01-12: padrino de luces (iPhone, desde la web): prende luces, no compite
);
create unique index if not exists nav_participantes_aparato on nav_participantes (aparato_hash);

-- Invitaciones: el telefono nuevo confirma el codigo de quien lo invito.
-- Cuenta (50 puntos) solo cuando queda «activa»: 30 min escuchados en 2 dias distintos.
create table if not exists nav_invitaciones (
  aparato_hash    text primary key,          -- un telefono invitado cuenta una sola vez, para siempre
  codigo          text not null,             -- de quien invito
  confirmada_en   text not null default (datetime('now')),
  minutos         integer not null default 0,
  dias            text not null default '',  -- dias con escucha, 'AAAA-MM-DD,AAAA-MM-DD'
  activa_en       text,                      -- cuando cumplio 30 min en 2 dias (null = todavia no)
  anulada         integer not null default 0 -- CG la anula desde la Sala (aparato repetido, emulador...)
);
create index if not exists nav_invitaciones_codigo on nav_invitaciones (codigo);

-- Puntos por evento. Cada fila es un evento con su etapa, para que cada ronda cuente de cero.
create table if not exists nav_puntos (
  id              integer primary key autoincrement,
  participante    text not null,
  etapa           text not null,
  tipo            text not null,             -- 'escucha' | 'invitado' | 'mezcla' | 'banda' | 'letra' | 'navidena' | 'reporte' | 'calificar'
  puntos          integer not null,
  detalle         text,                      -- p. ej. el aparato del invitado o el dia de la escucha
  creado_en       text not null default (datetime('now'))
);
create index if not exists nav_puntos_participante on nav_puntos (participante, etapa);
-- Topes: una mision por ronda (y calificar una vez en todo el concurso) los hace cumplir el Worker,
-- con este indice como red de seguridad.
create unique index if not exists nav_puntos_mision_unica on nav_puntos (participante, etapa, tipo)
  where tipo in ('mezcla', 'banda', 'letra', 'navidena');

-- Escucha diaria (tope de 30 puntos = 300 min al dia), como el reto de septiembre.
create table if not exists nav_escucha (
  participante    text not null,
  dia             text not null,             -- AAAA-MM-DD en Colombia
  minutos         integer not null default 0,
  primary key (participante, dia)
);
