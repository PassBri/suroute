-- SuRoute · Contenido financiero editable (estrategias, compromisos y pruebas de resistencia del diagnóstico)
-- Lo lee todo el mundo; solo la moderación lo cambia (Ascenso financiero › Salud financiera › Estrategias y compromisos).
-- Ejecutar en Supabase › SQL Editor. Se puede ejecutar más de una vez.

create table if not exists public.fin_contenido (
  clave       text primary key check (clave in ('estrategias', 'compromisos', 'estres')),
  valor       jsonb not null,
  actualizado timestamptz not null default now(),
  por         uuid default public.yo()
);

alter table public.fin_contenido enable row level security;
drop policy if exists "todos leen el contenido financiero" on public.fin_contenido;
create policy "todos leen el contenido financiero" on public.fin_contenido for select using (true);
drop policy if exists "moderación crea contenido financiero" on public.fin_contenido;
create policy "moderación crea contenido financiero" on public.fin_contenido for insert with check (public.es_moderador());
drop policy if exists "moderación cambia contenido financiero" on public.fin_contenido;
create policy "moderación cambia contenido financiero" on public.fin_contenido for update using (public.es_moderador()) with check (public.es_moderador());
drop policy if exists "moderación borra contenido financiero" on public.fin_contenido;
create policy "moderación borra contenido financiero" on public.fin_contenido for delete using (public.es_moderador());
grant select on public.fin_contenido to anon, authenticated;
grant insert, update, delete on public.fin_contenido to authenticated;
