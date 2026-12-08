-- SuRoute · Álbum impreso: precios visibles y enlace de pago
-- Ejecutar en Supabase › SQL Editor, DESPUÉS de 2026-12-08-album.sql. Se puede ejecutar más de una vez.
--
-- 1. precios_album: la moderación pone el precio de cada edición y formato (en pesos, IVA incluido) cuando tenga
--    la cotización de la imprenta. Mientras una fila no tenga precio, la app dice «Precio por confirmar».
--    Precio = base (hasta paginas_base páginas) + cada página extra; con descuento por copias (2: 10 %, 3 o más: 15 %).
-- 2. pedidos_album: la moderación anota el precio final y pega el enlace de pago que crea en Wompi o Mercado Pago
--    (los dos permiten crear «links de pago» desde su panel, sin programar). La persona ve el botón «Pagar».

create table if not exists public.precios_album (
  edicion        text not null check (edicion in ('ESENCIAL','CUMBRE','LEGADO')),
  formato        text not null check (formato in ('CUADRADO','VERTICAL')),
  paginas_base   int  not null default 24 check (paginas_base between 2 and 400),
  precio_base    int  check (precio_base is null or precio_base > 0),          -- pesos colombianos, IVA incluido
  precio_pagina  int  not null default 0 check (precio_pagina >= 0),           -- por cada página después de paginas_base
  envio          int  not null default 0 check (envio >= 0),
  actualizado    timestamptz not null default now(),
  primary key (edicion, formato)
);
insert into public.precios_album (edicion, formato) values
  ('ESENCIAL','CUADRADO'), ('ESENCIAL','VERTICAL'), ('CUMBRE','CUADRADO'), ('CUMBRE','VERTICAL'), ('LEGADO','CUADRADO'), ('LEGADO','VERTICAL')
on conflict do nothing;
alter table public.precios_album enable row level security;
drop policy if exists "todos ven precios de album" on public.precios_album;
create policy "todos ven precios de album" on public.precios_album for select using (true);
drop policy if exists "moderacion cambia precios de album" on public.precios_album;
create policy "moderacion cambia precios de album" on public.precios_album for update using (public.es_moderador());
grant select on public.precios_album to anon, authenticated;
grant update (paginas_base, precio_base, precio_pagina, envio, actualizado) on public.precios_album to authenticated;

alter table public.pedidos_album add column if not exists precio int check (precio is null or precio > 0);
alter table public.pedidos_album add column if not exists pago_url text check (pago_url is null or (pago_url ~ '^https://' and char_length(pago_url) <= 400));
grant update (estado, precio, pago_url) on public.pedidos_album to authenticated;

-- Diseños de temporada (Navidad, Grado, Bebé, Santander)
alter table public.pedidos_album drop constraint if exists pedidos_album_diseno_check;
alter table public.pedidos_album add constraint pedidos_album_diseno_check
  check (diseno in ('ANTIGUO','BLANCO','PASTEL','EXPEDICION','NAVIDAD','GRADO','BEBE','SANTANDER'));
