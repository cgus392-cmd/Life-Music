-- 11-12-2026 · Los premios del Aguinaldo (pedido de CG): el link privado de cada ganador y sus datos de entrega.
-- Una fila por puesto (1.º, 2.º y 3.º). El link no se guarda, solo su huella. Los datos van cifrados (llave de los
-- pagos de apoyo) y se borran solos: 30 días después de la entrega, o 60 días después de enviarlos (premios.js).
--
-- ORDEN: va ANTES de desplegar el Worker que la usa.
--   npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-11-premios.sql
-- Es segura de repetir (if not exists).

create table if not exists premios (
  id text primary key,
  puesto integer not null unique,   -- 1, 2 o 3
  participante_id text not null,    -- nav_participantes.id (base de la comunidad)
  apodo text not null,              -- como salió en el concurso
  luces integer not null,           -- las del cierre, al crear el link
  premio text not null,             -- lo que ve el ganador: «unos AirPods Pro 3»
  tipo text not null,               -- 'fisico' | 'tarjeta' | 'dinero'
  token_hash text not null unique,  -- huella del link (HMAC con la PIMIENTA)
  cifrado text,                     -- los datos de la entrega (JSON cifrado); null = todavía no llegan o ya se borraron
  finales text,                     -- los 4 últimos de la llave o la cuenta, para reconocerla sin descifrar
  estado text not null default 'esperando', -- 'esperando' | 'recibido' | 'corregir' | 'entregado'
  motivo text,                      -- lo que CG pide corregir
  creado_en integer not null,
  enviado_en integer,
  entregado_en integer,
  borrar_en integer
);
