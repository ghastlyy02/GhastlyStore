# GhastlyStore

Магазин приложений и модов на Kotlin + Jetpack Compose (Material 3 / Material You):
каталог, лайки, отзывы, официальные новости, лента сообщества, посты и профили
с фигурными аватарками. Все данные — в Supabase.

## Что нового в 0.5.0

- **Четыре вкладки**: «Магазин», «Новости», «Лента», «Профиль».
- **Новости отделены от сообщества**. Официальную ленту пишет только владелец
  `!Ghastly` (зелёная галочка). Посты пользователей живут во вкладке «Лента».
- **Поиск и интересы в новостях**: лупа открывает поиск по заголовку и тексту,
  иконка меню — `ModalBottomSheet` с категориями (все включены по умолчанию).
- **Посты**: создание из профиля (`+`), текст + фото/видео из галереи,
  редактирование и удаление через меню из трёх точек. В чужом профиле —
  просмотр его постов.
- **Репосты как в TikTok**: отзывы и посты, ровно один раз на объект,
  подпись-заметка («о это я ахахах»), удаление и изменение подписи
  по повторному нажатию на свой репост.
- **Редизайн профиля**: без серых плиток и внешней волнистой обводки;
  выбор из 5 фигур (Печенька, Клевер, Круг, Сквиркл, Цветок). Вращается только
  маска, фото остаётся ровным. Зелёная галочка `!Ghastly` кликабельна —
  открывается пружинное окно «Владелец и создатель GhastlyStore».
- **Честные счётчики**: лайки начинаются с 0, демо-накрутка в БД сбрасывается.

## Экраны и возможности

- **Магазин**: каталог из `apps`, поиск, фильтр «Приложения / Моды», рейтинг,
  лайки, отзывы, скачивание и установка APK.
- **Новости**: `news` + `category`; поиск, фильтр интересов, фото и видео.
  Публикация доступна только `!Ghastly` (или в Dev-режиме по паролю).
- **Лента**: `posts` всех пользователей, поиск, репост постов, свои посты
  можно изменить/удалить.
- **Профиль**: никнейм, описание, аватарка 512×512 JPEG, форма маски,
  вкладки «Посты» и «Репосты», пружинное окно владельца.
- **Dev-режим**: долгое нажатие на шапку «GhastlyStore» или 5 быстрых тапов,
  пароль `Brbr2013201326`. В Dev-режиме доступна публикация приложений и новостей.

Сеть — `HttpURLConnection` + `org.json` на корутинах (`Dispatchers.IO`),
без Retrofit, OkHttp и Supabase SDK. Клиент терпим к старой схеме: если SQL ниже
ещё не выполнен, чтение откатывается на старые колонки, а создание постов
показывает подсказку про миграцию.

## Сборка

1. Открыть папку `GhastlyStore` в Android Studio (JDK 17).
2. Дождаться Gradle Sync (Gradle 8.10.2, AGP 8.7.2, Kotlin 2.0.21).
3. `Build` → `Build App Bundle(s) / APK(s)` → `Build APK(s)`.

APK: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions собирает его автоматически (`.github/workflows/build.yml`,
артефакт **GhastlyStore-debug**) и публикует в Releases.

## Ключи Supabase

Уже прописаны в `gradle.properties`:

```properties
SUPABASE_URL=https://uurgvlcwhhirqfpbmkrh.supabase.co
SUPABASE_ANON_KEY=sb_publishable_...
```

`local.properties` имеет приоритет и позволяет подменить ключи локально.
Publishable-ключ предназначен для клиента; доступ ограничивают RLS и GRANT.
DDL (создание таблиц/колонок) с этим ключом выполнить нельзя — нужен SQL Editor.

## Схема данных

| Таблица | Колонки |
|---|---|
| `apps` | `id uuid`, `name`, `category`, `version`, `description`, `icon_url`, `apk_url`, `discord_url`, `likes int`, `created_at` |
| `reviews` | `id uuid`, `app_id uuid`, `author`, `rating smallint`, `comment`, `created_at` |
| `news` | `id uuid`, `title`, `content`, `media_url`, `media_type`, `category`, `created_at` |
| `posts` | `id uuid`, `user_id text`, `username`, `content`, `media_url`, `media_type`, `created_at` |
| `profiles` | `id text` (device id), `username`, `bio`, `avatar_url`, `avatar_shape`, `updated_at` |
| `reposts` | `id uuid`, `user_id text`, `review_id uuid null`, `post_id uuid null`, `note`, `created_at` |

`profiles.id` — постоянный идентификатор установки (`dev-<uuid>`).

## SQL-миграция (обязательно, SQL Editor → Run)

Выполните один раз. Скрипт идемпотентный: можно запускать повторно.

```sql
-- 1. Посты пользователей ---------------------------------------------------
create table if not exists public.posts (
    id uuid primary key default gen_random_uuid(),
    user_id text not null,
    username text not null default '',
    content text not null default '',
    media_url text not null default '',
    media_type text not null default '',
    created_at timestamptz not null default now()
);

create index if not exists posts_created_idx
    on public.posts (created_at desc);
create index if not exists posts_user_idx
    on public.posts (user_id, created_at desc);

grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on public.posts to anon, authenticated;

alter table public.posts enable row level security;

drop policy if exists "posts readable" on public.posts;
drop policy if exists "posts insertable" on public.posts;
drop policy if exists "posts updatable" on public.posts;
drop policy if exists "posts deletable" on public.posts;

create policy "posts readable" on public.posts for select using (true);
create policy "posts insertable" on public.posts for insert with check (true);
create policy "posts updatable" on public.posts for update using (true) with check (true);
create policy "posts deletable" on public.posts for delete using (true);

-- 2. Категория официальных новостей --------------------------------------
alter table public.news
    add column if not exists category text not null
    default 'Обновления магазина';

-- 3. Форма аватарки --------------------------------------------------------
alter table public.profiles
    add column if not exists avatar_shape text not null default 'cookie';

-- 4. Репосты: посты и подписи ---------------------------------------------
alter table public.reposts
    add column if not exists post_id uuid;
alter table public.reposts
    add column if not exists note text not null default '';
alter table public.reposts
    alter column review_id drop not null;

-- Убираем возможные дубли перед уникальным индексом.
delete from public.reposts a
using public.reposts b
where a.ctid > b.ctid
  and a.user_id = b.user_id
  and coalesce(a.review_id::text, a.post_id::text)
      = coalesce(b.review_id::text, b.post_id::text);

-- Один пользователь — один репост конкретного объекта.
create unique index if not exists reposts_unique_target
    on public.reposts (user_id, (coalesce(review_id, post_id)))
    where coalesce(review_id, post_id) is not null;

-- 5. Честные счётчики: убираем накрутку --------------------------------
update public.apps set likes = 0;

grant select, insert, delete on public.reposts to anon, authenticated;
grant select, insert, update on public.profiles to anon, authenticated;
```

## Storage

Публичный bucket **`apks`** должен существовать:
`Storage → New bucket → имя apks → Public → Save`.

Папки:

```
apk/<время>-app.apk        — APK приложений
avatars/<время>-img.jpg    — аватарки 512×512 JPEG
news/<время>-photo.jpg     — фото новостей (до 1280 px)
news/<время>-video.mp4     — видео новостей (как есть)
posts/<время>-photo.jpg    — фото постов
posts/<время>-video.mp4    — видео постов
```

Публичные ссылки: `https://<project>.supabase.co/storage/v1/object/public/apks/<путь>`.

## Структура кода

```
app/src/main/java/com/ghastlystore/app/
├── MainActivity.kt   — 4 вкладки, шапка, FAB, Dev-вход, загрузка APK
├── State.kt          — состояние, посты, репосты, новости, сетевые операции
├── StoreScreen.kt    — каталог, поиск, карточки, лайки
├── NewsScreen.kt     — официальная лента, поиск, фильтр интересов
├── FeedScreen.kt     — лента сообщества, PostCard, RepostTile, ReviewTile
├── ProfileScreen.kt  — профиль, фигуры, вкладки «Посты»/«Репосты»
├── Sheets.kt         — PIN, публикации, отзывы, посты, репост, владелец
├── CookieAvatar.kt   — 5 фигур, clip и вращающаяся только маска
├── CommonUi.kt       — звёзды, чипы, поля, springClick, VerifiedBadge
├── Theme.kt          — Material You-палитра и градиенты
├── Models.kt         — модели, категории, OWNER_USERNAME, даты
├── MediaTools.kt     — сжатие картинок и имена файлов
├── LocalPrefs.kt     — device id и кэш профиля
├── SupabaseClient.kt — REST: apps, reviews, news, posts, profiles, reposts
└── ApkInstaller.kt   — скачивание в cache/apk + FileProvider + установщик
```

## Ограничения

- Лайк хранит только число (`likes`), без списка «кто лайкнул».
- Чужой профиль ищется по `username`: одинаковые ники дадут первый найденный.
- Без bucket `apks` работают только публикации по ссылке: загрузка файлов
  вернёт ошибку «Bucket apks не создан».
- Удаление поста не удаляет файл из Storage.
