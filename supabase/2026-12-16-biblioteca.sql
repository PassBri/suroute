-- SuRoute · Biblioteca (libros, guías, bonos y planificadores) con muestra gratis y lectura privada
-- Ejecutar en Supabase › SQL Editor. Se puede ejecutar más de una vez.
--
-- 1. Depósito PRIVADO "biblioteca":
--      obras/<id>.json        la obra completa (solo la lee quien puede: ver public.puede_leer)
--      pdf/<id>.pdf           la versión para descargar o imprimir, la que Brian sube desde el panel (igual)
--      muestras/<id>.json     la muestra gratis (la primera sección): la lee cualquiera, con o sin cuenta
--    Solo la moderación sube, cambia o borra archivos: así Brian edita las obras desde la web (Biblioteca › Editar).
-- 2. public.obras: el catálogo (título, colección, descripción, precio…). Lo ve cualquiera; lo edita la moderación.
-- 3. public.tienda: mientras «abierta» sea true, cualquiera con cuenta lee todo (así se usa hasta activar el pago).
-- 4. public.obras_acceso: quién compró qué. Lo escribirá la pasarela de pago (con la llave de servicio, desde una
--    función del servidor) o la moderación (regalos y cortesías). Cada persona solo ve lo suyo.

-- ---------------------------------------------------------------------------- catálogo
create table if not exists public.obras (
  id           text primary key check (id ~ '^[a-z0-9_]{2,40}$'),
  titulo       text not null check (char_length(titulo) between 1 and 160),
  subtitulo    text not null default '' check (char_length(subtitulo) <= 240),
  coleccion    text not null check (coleccion in ('lecturas','finanzas','ruta','herramientas','facilitador','bonos','planificadores')),
  orden        int  not null default 100,
  tipo         text not null default 'obra' check (tipo in ('obra','imprimible')),
  descripcion  text not null default '' check (char_length(descripcion) <= 2000),
  precio_cop   int  check (precio_cop is null or precio_cop >= 0),   -- null = aún sin precio
  gratis       boolean not null default false,                       -- toda la obra gratis, no solo la muestra
  publicada    boolean not null default true,                        -- false = oculta para todos menos la moderación
  version      int  not null default 1,
  secciones    int  not null default 0,
  campos       int  not null default 0,
  mb           numeric,                                              -- tamaño del PDF para descargar
  pdf          boolean not null default false,                       -- ya tiene su PDF subido
  lectura      boolean not null default true,                        -- tiene versión para leer en la app
  actualizada  timestamptz not null default now()
);
alter table public.obras add column if not exists pdf boolean not null default false;
alter table public.obras add column if not exists lectura boolean not null default true;
alter table public.obras enable row level security;
drop policy if exists "ver el catalogo" on public.obras;
create policy "ver el catalogo" on public.obras for select using (publicada or public.es_moderador());
drop policy if exists "moderacion edita el catalogo" on public.obras;
create policy "moderacion edita el catalogo" on public.obras for all using (public.es_moderador()) with check (public.es_moderador());
grant select on public.obras to anon, authenticated;
grant insert, update, delete on public.obras to authenticated;

-- ---------------------------------------------------------------------------- tienda (abierta = todos leen todo)
create table if not exists public.tienda (
  id       int primary key default 1 check (id = 1),
  abierta  boolean not null default true,
  nota     text
);
insert into public.tienda (id, abierta, nota) values (1, true, 'Acceso abierto hasta activar la pasarela de pago') on conflict (id) do nothing;
alter table public.tienda enable row level security;
drop policy if exists "ver la tienda" on public.tienda;
create policy "ver la tienda" on public.tienda for select using (true);
drop policy if exists "moderacion cambia la tienda" on public.tienda;
create policy "moderacion cambia la tienda" on public.tienda for update using (public.es_moderador()) with check (public.es_moderador());
grant select on public.tienda to anon, authenticated;
grant update (abierta, nota) on public.tienda to authenticated;

-- ---------------------------------------------------------------------------- accesos (compras y cortesías)
create table if not exists public.obras_acceso (
  user_id  uuid not null references public.profiles(id) on delete cascade,
  obra_id  text not null references public.obras(id) on delete cascade,
  fuente   text not null default 'compra' check (fuente in ('compra','cortesia','paquete')),
  referencia text,                                                   -- el id del pago en la pasarela
  creado   timestamptz not null default now(),
  primary key (user_id, obra_id)
);
alter table public.obras_acceso enable row level security;
drop policy if exists "ver mis obras" on public.obras_acceso;
create policy "ver mis obras" on public.obras_acceso for select using (user_id = public.yo() or public.es_moderador());
drop policy if exists "moderacion da acceso" on public.obras_acceso;
create policy "moderacion da acceso" on public.obras_acceso for all using (public.es_moderador()) with check (public.es_moderador());
grant select, insert, delete on public.obras_acceso to authenticated;

-- ¿Esta persona puede leer la obra completa?
create or replace function public.puede_leer(obra text) returns boolean
language sql stable security definer set search_path = public as $$
  select public.es_moderador()
      or exists (select 1 from public.obras o where o.id = obra and o.gratis and o.publicada)
      or (public.yo() is not null and (
            (select abierta from public.tienda where id = 1)
         or exists (select 1 from public.obras_acceso a where a.user_id = public.yo() and a.obra_id = obra)))
$$;
grant execute on function public.puede_leer(text) to anon, authenticated;

-- Lo que puede leer completo la persona que pregunta (la app lo usa para poner o quitar los candados)
create or replace function public.mis_obras() returns setof text
language sql stable security definer set search_path = public as $$
  select o.id from public.obras o where o.publicada and public.puede_leer(o.id)
$$;
grant execute on function public.mis_obras() to anon, authenticated;

-- ---------------------------------------------------------------------------- depósito privado
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('biblioteca', 'biblioteca', false, 52428800, array['application/json','application/pdf'])
on conflict (id) do update set public = false, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "leer la biblioteca" on storage.objects;
create policy "leer la biblioteca" on storage.objects for select using (
  bucket_id = 'biblioteca' and (
       (storage.foldername(name))[1] = 'muestras'
    or ((storage.foldername(name))[1] in ('obras','pdf')
        and public.puede_leer(regexp_replace(storage.filename(name), '\.[^.]+$', '')))
  )
);
drop policy if exists "moderacion sube a la biblioteca" on storage.objects;
create policy "moderacion sube a la biblioteca" on storage.objects for insert with check (bucket_id = 'biblioteca' and public.es_moderador());
drop policy if exists "moderacion cambia la biblioteca" on storage.objects;
create policy "moderacion cambia la biblioteca" on storage.objects for update using (bucket_id = 'biblioteca' and public.es_moderador());
drop policy if exists "moderacion borra de la biblioteca" on storage.objects;
create policy "moderacion borra de la biblioteca" on storage.objects for delete using (bucket_id = 'biblioteca' and public.es_moderador());
