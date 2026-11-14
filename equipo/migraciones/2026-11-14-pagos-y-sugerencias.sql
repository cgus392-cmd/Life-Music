-- 14-11-2026 · Pagos de apoyo y sugerencias en la Sala (pedido de CG).
-- Los datos de pago son temporales: se guardan cifrados (AES-GCM, llave derivada de PIMIENTA) y se borran solos
-- 30 dias despues de marcar el pago como enviado (o a los 60 dias de enviarlos, lo que llegue primero).
-- Se aplica con: npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-11-14-pagos-y-sugerencias.sql

create table if not exists sugerencias (
  id text primary key,
  persona_id text not null,
  texto text not null,
  creada_en integer not null,
  leida_en integer
);
create index if not exists idx_sugerencias on sugerencias (creada_en);

-- Los datos para el pago de cada persona (uno por persona). Lo sensible va cifrado en «cifrado».
create table if not exists datos_pago (
  persona_id text primary key,
  mayor integer not null,
  metodo text not null check (metodo in ('llave', 'cuenta')),
  cifrado text not null,                  -- base64(iv + AES-GCM) de {tipoId, numeroId, llaveTipo, llave, banco, tipoCuenta, cuenta, titular}
  finales text,                           -- los ultimos 4 de la llave o la cuenta, para mostrarle a la persona
  certificado integer not null default 0, -- 1 si subio el certificado bancario (vive cifrado en KV: cert:<persona_id>)
  estado text not null default 'revision' check (estado in ('revision', 'aprobado', 'corregir')),
  motivo text,
  enviado_en integer not null,
  revisado_en integer,
  borrar_en integer not null
);

-- Los pagos que programa CG. La Sala no mueve plata: solo lo registra y se lo muestra a la persona.
create table if not exists pagos (
  id text primary key,
  persona_id text not null,
  centavos integer not null,
  moneda text not null check (moneda in ('USD', 'COP')),
  concepto text,
  a_nombre text,
  programado_en integer not null,
  estado text not null default 'aprobado' check (estado in ('aprobado', 'pagado', 'anulado')),
  creado_en integer not null,
  pagado_en integer
);
create index if not exists idx_pagos_persona on pagos (persona_id);
