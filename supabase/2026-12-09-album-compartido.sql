-- SuRoute · Álbum compartido (la familia aporta fotos con un enlace privado)
-- Ejecutar en Supabase › SQL Editor, DESPUÉS de 2026-12-08-album.sql. Se puede ejecutar más de una vez.
--
-- 1. La dueña o el dueño de un álbum crea un enlace privado (un código largo al azar). Quien lo abre, con su
--    cuenta de SuRoute, queda como «aportante» de ese álbum. El enlace se puede apagar en cualquier momento.
-- 2. Cada aportante sube sus recuerdos (fecha, título, nota, lugar y fotos). Los ven solo quien aportó y la
--    dueña o el dueño del álbum, que decide qué entra. Nada de esto es público ni pasa a la comunidad.
-- 3. Las fotos van al depósito privado "album", en compartido/<álbum>/<cuenta de quien aporta>/…
--    Las ven la dueña o el dueño del álbum y quien las subió; las borra quien las subió o la dueña o el dueño.

create table if not exists public.albumes_compartidos (
  id      uuid primary key default gen_random_uuid(),
  dueno   uuid not null references public.profiles(id) on delete cascade,
  alcance text not null check (char_length(alcance) <= 140),          -- "2026", "v:Viaje a México" o "t:<id>"
  nombre  text not null check (char_length(nombre) between 1 and 120),
  token   text not null unique default replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', ''),
  activo  boolean not null default true,
  creado  timestamptz not null default now(),
  unique (dueno, alcance)
);
create table if not exists public.album_aportantes (
  album_id uuid not null references public.albumes_compartidos(id) on delete cascade,
  user_id  uuid not null references public.profiles(id) on delete cascade,
  unido    timestamptz not null default now(),
  primary key (album_id, user_id)
);
create table if not exists public.album_aportes (
  id        uuid primary key default gen_random_uuid(),
  album_id  uuid not null references public.albumes_compartidos(id) on delete cascade,
  autor     uuid not null references public.profiles(id) on delete cascade,
  fecha     date not null,
  titulo    text check (char_length(titulo) <= 120),
  nota      text check (char_length(nota) <= 600),
  lugar     text check (char_length(lugar) <= 60),
  fotos     jsonb not null default '[]'::jsonb check (jsonb_typeof(fotos) = 'array' and jsonb_array_length(fotos) <= 20),
  creado    timestamptz not null default now()
);
create index if not exists album_aportes_album on public.album_aportes (album_id, fecha);

-- ¿Es la dueña o el dueño del álbum? ¿Aporta en él (con el enlace aún encendido)?
create or replace function public.album_es_dueno(p uuid) returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from albumes_compartidos where id = p and dueno = public.yo())
$$;
create or replace function public.album_aporta(p uuid) returns boolean language sql stable security definer set search_path = public as $$
  select exists (select 1 from album_aportantes x join albumes_compartidos a on a.id = x.album_id
                 where x.album_id = p and x.user_id = public.yo() and a.activo)
$$;

alter table public.albumes_compartidos enable row level security;
drop policy if exists "ver album compartido" on public.albumes_compartidos;
create policy "ver album compartido" on public.albumes_compartidos for select
  using (dueno = public.yo() or exists (select 1 from public.album_aportantes x where x.album_id = id and x.user_id = public.yo()));
drop policy if exists "crear album compartido" on public.albumes_compartidos;
create policy "crear album compartido" on public.albumes_compartidos for insert with check (dueno = public.yo());
drop policy if exists "cambiar album compartido" on public.albumes_compartidos;
create policy "cambiar album compartido" on public.albumes_compartidos for update using (dueno = public.yo()) with check (dueno = public.yo());
drop policy if exists "borrar album compartido" on public.albumes_compartidos;
create policy "borrar album compartido" on public.albumes_compartidos for delete using (dueno = public.yo());
grant select, insert, delete on public.albumes_compartidos to authenticated;
grant update (nombre, activo) on public.albumes_compartidos to authenticated;

alter table public.album_aportantes enable row level security;
drop policy if exists "ver aportantes" on public.album_aportantes;
create policy "ver aportantes" on public.album_aportantes for select using (user_id = public.yo() or public.album_es_dueno(album_id));
drop policy if exists "quitar aportante" on public.album_aportantes;
create policy "quitar aportante" on public.album_aportantes for delete using (user_id = public.yo() or public.album_es_dueno(album_id));
grant select, delete on public.album_aportantes to authenticated;

alter table public.album_aportes enable row level security;
drop policy if exists "ver aportes" on public.album_aportes;
create policy "ver aportes" on public.album_aportes for select using (autor = public.yo() or public.album_es_dueno(album_id));
drop policy if exists "aportar" on public.album_aportes;
create policy "aportar" on public.album_aportes for insert with check (autor = public.yo() and (public.album_aporta(album_id) or public.album_es_dueno(album_id)));
drop policy if exists "cambiar mi aporte" on public.album_aportes;
create policy "cambiar mi aporte" on public.album_aportes for update using (autor = public.yo()) with check (autor = public.yo());
drop policy if exists "borrar aporte" on public.album_aportes;
create policy "borrar aporte" on public.album_aportes for delete using (autor = public.yo() or public.album_es_dueno(album_id));
grant select, insert, delete on public.album_aportes to authenticated;
grant update (fecha, titulo, nota, lugar, fotos) on public.album_aportes to authenticated;

-- Abrir el enlace: quien tiene cuenta queda como aportante. Devuelve el álbum y el nombre de quien lo creó.
create or replace function public.unirse_album(p_token text) returns json
language plpgsql security definer set search_path = public as $$
declare
  yo uuid := public.yo();
  a  albumes_compartidos;
begin
  if yo is null then raise exception 'Inicia sesión para aportar al álbum'; end if;
  select * into a from albumes_compartidos where token = p_token and activo;
  if not found then raise exception 'Este enlace ya no está activo'; end if;
  if a.dueno <> yo then insert into album_aportantes (album_id, user_id) values (a.id, yo) on conflict do nothing; end if;
  return json_build_object('id', a.id, 'nombre', a.nombre, 'dueno', (select coalesce(nullif(p.nombre, ''), 'Alguien') from profiles p where p.id = a.dueno), 'mio', a.dueno = yo);
end $$;
revoke all on function public.unirse_album(text) from public, anon;
grant execute on function public.unirse_album(text) to authenticated;

-- Los álbumes en los que aporto (con el nombre de quien los creó)
create or replace function public.mis_albumes_compartidos() returns table (id uuid, nombre text, dueno text, activo boolean)
language sql stable security definer set search_path = public as $$
  select a.id, a.nombre, coalesce(nullif(p.nombre, ''), 'Alguien'), a.activo
  from album_aportantes x join albumes_compartidos a on a.id = x.album_id left join profiles p on p.id = a.dueno
  where x.user_id = public.yo() order by x.unido desc
$$;
revoke all on function public.mis_albumes_compartidos() from public, anon;
grant execute on function public.mis_albumes_compartidos() to authenticated;

-- Quién aportó (para que la dueña o el dueño vea los nombres)
create or replace function public.aportantes_album(p uuid) returns table (user_id uuid, nombre text, unido timestamptz)
language sql stable security definer set search_path = public as $$
  select x.user_id, coalesce(nullif(pr.nombre, ''), 'Alguien'), x.unido
  from album_aportantes x left join profiles pr on pr.id = x.user_id
  where x.album_id = p and public.album_es_dueno(p) order by x.unido
$$;
revoke all on function public.aportantes_album(uuid) from public, anon;
grant execute on function public.aportantes_album(uuid) to authenticated;

-- Fotos de los aportes: compartido/<álbum>/<cuenta de quien aporta>/<archivo>
drop policy if exists "ver fotos compartidas" on storage.objects;
create policy "ver fotos compartidas" on storage.objects for select
  using (bucket_id = 'album' and (storage.foldername(name))[1] = 'compartido'
         and ((storage.foldername(name))[3] = public.yo()::text or public.album_es_dueno(((storage.foldername(name))[2])::uuid)));
drop policy if exists "subir fotos compartidas" on storage.objects;
create policy "subir fotos compartidas" on storage.objects for insert
  with check (bucket_id = 'album' and (storage.foldername(name))[1] = 'compartido' and (storage.foldername(name))[3] = public.yo()::text
              and (public.album_aporta(((storage.foldername(name))[2])::uuid) or public.album_es_dueno(((storage.foldername(name))[2])::uuid)));
drop policy if exists "borrar fotos compartidas" on storage.objects;
create policy "borrar fotos compartidas" on storage.objects for delete
  using (bucket_id = 'album' and (storage.foldername(name))[1] = 'compartido'
         and ((storage.foldername(name))[3] = public.yo()::text or public.album_es_dueno(((storage.foldername(name))[2])::uuid)));

-- Eliminar la cuenta: también las fotos que aportó a álbumes de otras personas
create or replace function public.eliminar_mi_cuenta() returns void
language plpgsql security definer set search_path = public as $$
declare
  yo uuid := public.yo();
begin
  if yo is null then raise exception 'Inicia sesión para eliminar tu cuenta'; end if;
  delete from storage.objects where bucket_id in ('media', 'album', 'recibos') and (storage.foldername(name))[1] = yo::text;
  delete from storage.objects where bucket_id = 'album' and (storage.foldername(name))[1] = 'compartido'
    and ((storage.foldername(name))[3] = yo::text or (storage.foldername(name))[2] in (select id::text from albumes_compartidos where dueno = yo));
  delete from auth.users where id in (select web_uid from public.dispositivos where user_id = yo);
  delete from auth.users where id = yo;
end $$;
revoke all on function public.eliminar_mi_cuenta() from public, anon;
grant execute on function public.eliminar_mi_cuenta() to authenticated;
