-- SuRoute · Álbum (recuerdos por año, expediciones de viaje y álbum impreso)
-- Ejecutar en Supabase › SQL Editor. Se puede ejecutar más de una vez.
--
-- 1. Depósito PRIVADO "album": las fotos de los recuerdos (muchas son de niños). Cada persona solo ve, sube y
--    borra lo de su carpeta (<id de la cuenta>/…); la web y las apps las abren con enlaces firmados que vencen.
--    Nunca es público: compartir un recuerdo en la comunidad es una publicación aparte, que la persona decide.
-- 2. Pedidos del álbum impreso: la persona elige edición, papel, copias y ciudad; la moderación los ve en el
--    panel (Moderación › Planes) para cotizar, cobrar y mandar a la imprenta. Aún no se cobra nada en línea.
-- 3. Eliminar la cuenta también borra las fotos del álbum y los recibos (antes solo borraba el depósito público).

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('album', 'album', false, 20971520, array['image/jpeg','image/png','image/webp','image/heic'])
on conflict (id) do update set public = false, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;
drop policy if exists "ver mi album" on storage.objects;
create policy "ver mi album" on storage.objects for select
  using (bucket_id = 'album' and (storage.foldername(name))[1] = public.yo()::text);
drop policy if exists "subir a mi album" on storage.objects;
create policy "subir a mi album" on storage.objects for insert
  with check (bucket_id = 'album' and (storage.foldername(name))[1] = public.yo()::text);
drop policy if exists "borrar de mi album" on storage.objects;
create policy "borrar de mi album" on storage.objects for delete
  using (bucket_id = 'album' and (storage.foldername(name))[1] = public.yo()::text);

create table if not exists public.pedidos_album (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  titulo     text not null check (char_length(titulo) <= 140),
  alcance    text not null check (char_length(alcance) <= 140),        -- "2026" o el nombre de un viaje
  diseno     text not null check (diseno in ('ANTIGUO','BLANCO','PASTEL','EXPEDICION')),
  formato    text not null default 'CUADRADO' check (formato in ('CUADRADO','VERTICAL')),   -- 21×21 o 21×28 cm
  edicion    text not null check (edicion in ('ESENCIAL','CUMBRE','LEGADO')),
  papel      text not null check (papel in ('MATE','BRILLANTE','FOTOGRAFICO','ALGODON')),
  paginas    int  not null check (paginas between 2 and 400),
  copias     int  not null default 1 check (copias between 1 and 20),
  nombre     text not null check (char_length(nombre) between 2 and 120),
  telefono   text not null check (char_length(telefono) between 7 and 30),
  ciudad     text not null check (char_length(ciudad) between 2 and 80),
  notas      text check (char_length(notas) <= 600),
  estado     text not null default 'NUEVO' check (estado in ('NUEVO','COTIZADO','PAGADO','EN_IMPRENTA','ENVIADO','ENTREGADO','CANCELADO')),
  creado     timestamptz not null default now()
);
alter table public.pedidos_album add column if not exists formato text not null default 'CUADRADO';
create index if not exists pedidos_album_usuario on public.pedidos_album (user_id, creado desc);
alter table public.pedidos_album enable row level security;
drop policy if exists "ver mis pedidos de album" on public.pedidos_album;
create policy "ver mis pedidos de album" on public.pedidos_album for select using (user_id = public.yo() or public.es_moderador());
drop policy if exists "pedir mi album" on public.pedidos_album;
create policy "pedir mi album" on public.pedidos_album for insert with check (user_id = public.yo() and estado = 'NUEVO');
drop policy if exists "moderacion actualiza pedidos de album" on public.pedidos_album;
create policy "moderacion actualiza pedidos de album" on public.pedidos_album for update using (public.es_moderador());
grant select, insert on public.pedidos_album to authenticated;
grant update (estado) on public.pedidos_album to authenticated;

-- Eliminar la cuenta: además de lo de siempre, sus fotos del álbum y sus recibos
create or replace function public.eliminar_mi_cuenta() returns void
language plpgsql security definer set search_path = public as $$
declare
  yo uuid := public.yo();
begin
  if yo is null then raise exception 'Inicia sesión para eliminar tu cuenta'; end if;
  delete from storage.objects where bucket_id in ('media', 'album', 'recibos') and (storage.foldername(name))[1] = yo::text;
  delete from auth.users where id in (select web_uid from public.dispositivos where user_id = yo);
  delete from auth.users where id = yo;
end $$;
revoke all on function public.eliminar_mi_cuenta() from public, anon;
grant execute on function public.eliminar_mi_cuenta() to authenticated;
