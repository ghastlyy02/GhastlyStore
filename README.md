# GhastlyStore

Магазин приложений и модов на Kotlin + Jetpack Compose (Material 3 / Material You):
каталог, лайки, отзывы, лента новостей, профили с аватарками-«печеньками» и репостами.
Все данные — в Supabase.

## Что умеет

- **Три вкладки** с spring-анимациями: «Магазин», «Новости», «Профиль».
- **Магазин**: каталог из `GET /rest/v1/apps?select=*&order=created_at.desc`,
  поиск, фильтр «Приложения / Моды», средний рейтинг, лайки, отзывы,
  скачивание и установка APK.
- **Новости**: лента из `GET /rest/v1/news?order=created_at.desc` —
  заголовок, текст, фото или видео, дата.
- **Профиль**: никнейм, описание, аватарка из галереи (сжимается до
  **512×512 JPEG**) и сохраняется в `profiles` по постоянному `device_id`.
  Переключатель **«Форма печеньки»** — волнистая аватарка в стиле Material You
  с бесконечно вращающейся градиентной рамкой (`rememberInfiniteTransition`).
- **Репосты**: кнопка «Репостнуть» у каждого отзыва складывает его в `reposts`;
  в профиле появляется секция «Репосты». По нажатию на автора отзыва
  открывается его профиль.
- **Dev-режим**: долгое нажатие на шапку «GhastlyStore» **или 5 быстрых тапов**,
  затем пароль `Brbr2013201326` (поле принимает любой текст). В Dev-режиме
  доступны публикация приложений (`apps` + bucket `apks`) и новостей (`news`).
- **Скачивание APK**: файл кладётся в `cache/apk`, проверяется ZIP-заголовок,
  затем открывается системный установщик (`FileProvider` + `ACTION_VIEW`,
  `application/vnd.android.package-archive`). Если установка запрещена —
  открываются настройки, после возврата установка повторяется.

Сеть — `HttpURLConnection` + `org.json` на корутинах (`Dispatchers.IO`),
без Retrofit, OkHttp и Supabase SDK.

## Сборка

1. Открыть папку `GhastlyStore` в Android Studio (JDK 17).
2. Дождаться Gradle Sync (Gradle 8.10.2, AGP 8.7.2, Kotlin 2.0.21).
3. `Build` → `Build App Bundle(s) / APK(s)` → `Build APK(s)`.

APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает его автоматически (`.github/workflows/build.yml`,
артефакт **GhastlyStore-debug**).

## Ключи Supabase

Уже прописаны в `gradle.properties` (файл коммитится):

```properties
SUPABASE_URL=https://uurgvlcwhhirqfpbmkrh.supabase.co
SUPABASE_ANON_KEY=sb_publishable_...
```

`gradle.properties` → `BuildConfig.SUPABASE_URL` / `SUPABASE_ANON_KEY`.
`local.properties` (если создать `local.properties.example` → `local.properties`)
имеет приоритет и позволяет подменить ключи локально.

Publishable-ключ предназначен для клиента; реальный доступ ограничивают
RLS-политики и GRANT ниже.

## Схема данных

Приложение ожидает такие таблицы (все уже созданы в проекте):

| Таблица | Колонки |
|---|---|
| `apps` | `id uuid`, `name`, `category`, `version`, `description`, `icon_url`, `apk_url`, `discord_url`, `likes int`, `created_at` |
| `reviews` | `id uuid`, `app_id uuid`, `author`, `rating smallint`, `comment`, `created_at` |
| `news` | `id uuid`, `title`, `content`, `media_url`, `media_type` (`image`/`video`), `created_at` |
| `profiles` | `id text` (device id), `username`, `bio`, `avatar_url`, `cookie_shape bool`, `updated_at` |
| `reposts` | `id uuid`, `user_id text`, `review_id uuid`, `created_at` |

`profiles.id` — это постоянный идентификатор установки (`dev-<uuid>`),
он генерируется один раз и хранится в SharedPreferences. Отзывы подписываются
никнеймом из профиля, поэтому профиль автора находится по `username`.

## SQL для Supabase (SQL Editor → Run)

```sql
-- 1. Таблицы ---------------------------------------------------------------
create table if not exists public.apps (
    id uuid primary key default gen_random_uuid(),
    name text not null default '',
    category text not null default 'APPS' check (category in ('APPS', 'MODS')),
    version text not null default '1.0.0',
    description text not null default '',
    icon_url text not null default '',
    apk_url text not null default '',
    discord_url text not null default '',
    likes integer not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists public.reviews (
    id uuid primary key default gen_random_uuid(),
    app_id uuid not null references public.apps(id) on delete cascade,
    author text not null default 'Аноним',
    rating smallint not null default 5 check (rating between 1 and 5),
    comment text not null default '',
    created_at timestamptz not null default now()
);

-- миграция, если таблица создавалась со старыми колонками stars / text
alter table public.reviews add column if not exists rating smallint not null default 5;
alter table public.reviews add column if not exists comment text not null default '';

create index if not exists reviews_app_created_idx
    on public.reviews (app_id, created_at desc);

create table if not exists public.news (
    id uuid primary key default gen_random_uuid(),
    title text not null default '',
    content text not null default '',
    media_url text not null default '',
    media_type text not null default 'image',
    created_at timestamptz not null default now()
);

create table if not exists public.profiles (
    id text primary key,
    username text not null default '',
    bio text not null default '',
    avatar_url text not null default '',
    cookie_shape boolean not null default false,
    updated_at timestamptz not null default now()
);

create table if not exists public.reposts (
    id uuid primary key default gen_random_uuid(),
    user_id text not null,
    review_id uuid not null,
    created_at timestamptz not null default now()
);

create index if not exists reposts_user_idx on public.reposts (user_id, created_at desc);

-- 2. Права для anon (без них будет permission denied) ----------------------
grant usage on schema public to anon, authenticated;
grant select, insert, update on public.apps to anon, authenticated;
grant select, insert, update on public.reviews to anon, authenticated;
grant select, insert, update on public.news to anon, authenticated;
grant select, insert, update on public.profiles to anon, authenticated;
grant select, insert, delete on public.reposts to anon, authenticated;
grant usage, select on all sequences in schema public to anon, authenticated;

-- 3. RLS -------------------------------------------------------------------
alter table public.apps enable row level security;
alter table public.reviews enable row level security;
alter table public.news enable row level security;
alter table public.profiles enable row level security;
alter table public.reposts enable row level security;

drop policy if exists "apps readable" on public.apps;
drop policy if exists "apps insertable" on public.apps;
drop policy if exists "apps updatable" on public.apps;
drop policy if exists "reviews readable" on public.reviews;
drop policy if exists "reviews insertable" on public.reviews;
drop policy if exists "news readable" on public.news;
drop policy if exists "news insertable" on public.news;
drop policy if exists "profiles readable" on public.profiles;
drop policy if exists "profiles writable" on public.profiles;
drop policy if exists "reposts readable" on public.reposts;
drop policy if exists "reposts insertable" on public.reposts;
drop policy if exists "reposts deletable" on public.reposts;

create policy "apps readable" on public.apps for select using (true);
create policy "apps insertable" on public.apps for insert with check (true);
create policy "apps updatable" on public.apps for update using (true) with check (true);

create policy "reviews readable" on public.reviews for select using (true);
create policy "reviews insertable" on public.reviews for insert with check (true);

create policy "news readable" on public.news for select using (true);
create policy "news insertable" on public.news for insert with check (true);

create policy "profiles readable" on public.profiles for select using (true);
create policy "profiles writable" on public.profiles for all using (true) with check (true);

create policy "reposts readable" on public.reposts for select using (true);
create policy "reposts insertable" on public.reposts for insert with check (true);
create policy "reposts deletable" on public.reposts for delete using (true);

-- 4. Storage: публичный bucket apks ---------------------------------------
-- Важно: bucket создаётся отдельно, ключ anon этого сделать не может.
insert into storage.buckets (id, name, public)
values ('apks', 'apks', true)
on conflict (id) do update set public = true;

drop policy if exists "apks read" on storage.objects;
drop policy if exists "apks insert" on storage.objects;
drop policy if exists "apks update" on storage.objects;

create policy "apks read" on storage.objects
    for select using (bucket_id = 'apks');

create policy "apks insert" on storage.objects
    for insert with check (bucket_id = 'apks');

create policy "apks update" on storage.objects
    for update using (bucket_id = 'apks') with check (bucket_id = 'apks');

-- Если bucket не создался (в проекте он отсутствует), создайте вручную:
-- Storage → New bucket → имя apks → Public bucket → Save.
```

Структура папок в bucket `apks`:

```
apk/<время>-app.apk        — APK приложений
avatars/<время>-img.jpg    — аватарки 512×512 JPEG
news/<время>-photo.jpg     — фото новостей (до 1280 px)
news/<время>-video.mp4     — видео новостей (как есть)
```

Публичные ссылки: `https://<project>.supabase.co/storage/v1/object/public/apks/<путь>`.

## Структура кода

```
app/src/main/java/com/ghastlystore/app/
├── MainActivity.kt   — шапка, нижняя навигация, Dev-вход, загрузка APK
├── State.kt          — состояние приложения и все сетевые операции
├── StoreScreen.kt    — каталог, поиск, карточки, лайки
├── NewsScreen.kt     — лента новостей
├── ProfileScreen.kt  — профиль, аватарка, репосты
├── Sheets.kt         — PIN, публикация приложения/новости, отзывы, чужой профиль
├── CookieAvatar.kt   — «печенька»: Shape, clip и вращающаяся рамка
├── CommonUi.kt       — звёзды, чипы, поля, springClick
├── Theme.kt          — Material You-палитра и градиенты
├── Models.kt         — модели и форматирование дат
├── MediaTools.kt     — сжатие картинок 512×512 / 1280 px
├── LocalPrefs.kt     — device id и кэш профиля
├── SupabaseClient.kt — REST: apps, reviews, news, profiles, reposts, Storage
└── ApkInstaller.kt   — скачивание в cache/apk + FileProvider + установщик
```

## Ограничения

- Лайк хранит только итоговое число (`likes`), без учёта «кто лайкнул»:
  при одновременных нажатиях побеждает последний `PATCH`.
- Чужой профиль ищется по `username`: если два устройства выберут одинаковый
  никнейм, откроется первый найденный.
- Файлы в Storage не удаляются при удалении записи из `apps`/`news`.
- Без bucket `apks` работают только публикации по ссылке: загрузка файлов
  вернёт ошибку «Bucket apks не создан».
