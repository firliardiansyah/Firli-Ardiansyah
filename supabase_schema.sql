-- ============================================================================
-- ModulKu – Smart Academic Document Manager
-- Supabase PostgreSQL Schema, Row Level Security (RLS), and Storage Policies
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. profiles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null,
  university text default '',
  major text default '',
  current_semester int default 1 check (current_semester between 1 and 8),
  avatar_url text default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. semesters
create table if not exists public.semesters (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  semester_number int not null check (semester_number between 1 and 8),
  academic_year text not null default '',
  created_at timestamptz not null default now(),
  unique(user_id, semester_number)
);

-- 3. courses
create table if not exists public.courses (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  semester_number int not null check (semester_number between 1 and 8),
  course_code text not null,
  course_name text not null,
  lecturer_name text not null default '',
  academic_year text not null default '',
  folder_color text not null default '#0F294A',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. modules
create table if not exists public.modules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  course_id uuid not null references public.courses(id) on delete cascade,
  title text not null,
  description text not null default '',
  keywords text not null default '',
  file_name text not null,
  file_format text not null check (file_format in ('PDF','DOC','DOCX','PPT','PPTX','JPG','PNG')),
  file_size_bytes bigint not null check (file_size_bytes > 0 and file_size_bytes <= 20971520),
  storage_path text not null default '',
  page_count int not null default 1,
  is_offline_saved boolean not null default false,
  last_opened_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 5. notes
create table if not exists public.notes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  course_id uuid references public.courses(id) on delete set null,
  module_id uuid references public.modules(id) on delete set null,
  title text not null,
  content text not null,
  image_url text default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 6. assignments
create table if not exists public.assignments (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  course_id uuid references public.courses(id) on delete set null,
  course_name text not null default '',
  title text not null,
  description text not null default '',
  deadline_millis bigint not null,
  status text not null default 'TODO' check (status in ('TODO','IN_PROGRESS','DONE')),
  reminder_enabled boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 7. bookmarks
create table if not exists public.bookmarks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  module_id uuid not null references public.modules(id) on delete cascade,
  created_at timestamptz not null default now(),
  unique(user_id, module_id)
);

-- 8. study_history
create table if not exists public.study_history (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  module_id uuid references public.modules(id) on delete set null,
  activity_type text not null,
  activity_title text not null,
  detail text not null default '',
  created_at timestamptz not null default now()
);

-- ============================================================================
-- Enable Row Level Security (RLS) on all 8 tables
-- ============================================================================
alter table public.profiles enable row level security;
alter table public.semesters enable row level security;
alter table public.courses enable row level security;
alter table public.modules enable row level security;
alter table public.notes enable row level security;
alter table public.assignments enable row level security;
alter table public.bookmarks enable row level security;
alter table public.study_history enable row level security;

-- Profiles policies
create policy "profiles_own_all" on public.profiles
  for all using (auth.uid() = id) with check (auth.uid() = id);

-- User-owned table policies
create policy "semesters_own_all" on public.semesters
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "courses_own_all" on public.courses
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "modules_own_all" on public.modules
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "notes_own_all" on public.notes
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "assignments_own_all" on public.assignments
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "bookmarks_own_all" on public.bookmarks
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "study_history_own_all" on public.study_history
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- ============================================================================
-- Supabase Private Storage Bucket ("modulku-docs") & Signed URL Policies
-- ============================================================================
insert into storage.buckets (id, name, public)
values ('modulku-docs', 'modulku-docs', false)
on conflict (id) do nothing;

create policy "Users can upload own docs" on storage.objects
  for insert to authenticated
  with check (bucket_id = 'modulku-docs' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "Users can read own docs" on storage.objects
  for select to authenticated
  using (bucket_id = 'modulku-docs' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "Users can update own docs" on storage.objects
  for update to authenticated
  using (bucket_id = 'modulku-docs' and (storage.foldername(name))[1] = auth.uid()::text);

create policy "Users can delete own docs" on storage.objects
  for delete to authenticated
  using (bucket_id = 'modulku-docs' and (storage.foldername(name))[1] = auth.uid()::text);
