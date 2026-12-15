# GhastlyStore

Магазин приложений и игр на Kotlin + Jetpack Compose (Material 3 / Material You,
стиль Google Pixel): каталог как в Google Play, официальная карточка Ghastly Tok,
Dev-режим, бейджи, три темы и лента сообщества. Все данные — в Supabase.

## Патч 0.9.4 — модерация, ящик сообщений, редактор и пастельные карточки

- Модерация: обычные публикации уходят в `pending`, `!Ghastly` и модераторы
  публикуют сразу. Модераторы видят плашку «Ждёт проверки модерации»,
  кнопки «Одобрить и опубликовать» / «Отклонить» с причиной и уведомлением автору.
- Кнопка «Скачать APK в файлы» для модераторов: APK сохраняется в Downloads
  без запуска установки (удобно проверять на VirusTotal).
- Ящик сообщений: колокольчик в шапке с числом непрочитанных, шторка со
  списком уведомлений, «Прочитать все», переход к деталям приложения.
- Редактирование своей публикации: карандаш, новый APK, название, описание,
  версия, размер, иконка и цвет карточки.
- Цвета карточек: стандартный, кремово-фиолетовый, нежно-зелёный, нежно-голубой.
  На пастельных всегда тёмный текст `#1C1B1F` / `#49454F` — и в светлой, и в тёмной теме.
- Блок «От создателя» теперь и в «Приложениях», и в «Играх».
- Модераторы могут удалять чужие посты, новости и отзывы и отправлять
  предупреждение автору уведомлением.

## Патч 0.9.3 — аватарка не пропадает после загрузки

- Причина: после успешной загрузки в облако профиль переключался на
  облачную ссылку, а картинка с сервера на телефоне не показывалась —
  оставалась буква. (В базе ссылка правильная, файл открывается.)
- Теперь на телефоне всегда остаётся локальный файл: он рисуется мгновенно,
  а облачная ссылка записывается в `profiles.avatar_url` для остальных.
  Аватарка больше не «мигает и исчезает» после сообщения «Аватарка обновлена».
- Фоновая догрузка в облако тоже не подменяет локальную аватарку.

## Патч 0.9.2 — аватарки, которые действительно появляются

- **Локальная аватарка теперь рисуется напрямую**: файл `filesDir/avatar_…jpg`
  декодируется через `BitmapFactory` и рисуется в фигуре, без Coil и без
  сети. Раньше локальный путь сохранялся, но картинка не показывалась —
  оставалась буква.
- **Облако не блокирует аватарку**: если Storage ответил «нет доступа к
  интернету» (обрыв DNS сразу после галереи), аватарка всё равно ставится
  на телефоне. При следующем запуске или заходе в профиль она
  автоматически догружается в облако (3 попытки, паузы между ними).
- **Локальная копия важнее серверной**: серверный профиль без аватарки
  больше не затирает только что выбранную локальную.
- **В базу больше не попадает `file://`**: раньше смена формы/вращения
  могла отправить в `profiles.avatar_url` локальный путь, из-за чего
  аватарка «ломалась» у всех. Теперь такие значения не отправляются.
- «Готово» в кроппере при ошибке показывает сообщение, а не молчит.

## Патч 0.9.1 — стабильная подпись, аватарки без облака, вращение и контраст

- **Почему обновления не доходили**: GitHub Actions подписывал каждый
  debug-APK новым случайным ключом, поэтому Android отказывался ставить
  обновление поверх старой версии («Приложение не установлено»). Теперь в
  репозитории лежит `keystore/ghastly-debug.p12`, и все сборки подписаны
  одним ключом — обновления встают поверх друг друга. Старую версию
  (0.9.0 и раньше) нужно один раз удалить и поставить 0.9.1.
- **Аватарки работают всегда**: кадрированная картинка сначала сохраняется
  в `filesDir/avatar_<id>_<время>.jpg` и сразу показывается в UI, затем
  копия уходит в Storage. Если облако недоступно, аватарка остаётся
  локальной и не пропадает после перезапуска.
- **Кроппер аватарки**: квадратная рамка, затемнение, перетаскивание и
  щипковый зум (`detectTransformGestures`), «Отмена/Готово»;
  результат — 512×512 JPEG 90%.
- **Вращение формы**: при отключённых в системе анимациях
  `rememberInfiniteTransition` замирал. Теперь угол считается по кадрам
  (`withFrameNanos`), крутится фигура вместе с обводкой создателя, а фото
  и буква остаются ровными.
- **Тёмная тема**: корень приложения обёрнут в `Surface` с
  `contentColor = onBackground`. Текст в оверлеях, диалогах и на
  полноэкранных экранах больше не наследует системный чёрный цвет.
- Версия видна в настройках: «Версия 0.9.1 · сборка 13».

## Патч 0.9.0 — премиальный Material You, подписки и чужой профиль

- **Аватарки**: первая буква/символ ника по центру пустой фигуры
  (`fontSize = size * 0.42`, `FontWeight.Bold`), плавное вращение только
  фигурной маски (фото и буква неподвижны) по флагу `rotate_avatar_shape`.
  Тумблер «Вращение формы аватарки» в настройках профиля, по умолчанию выключен.
- **Обводка создателя** с привидениями теперь включается автоматически внутри
  `CookieAvatar` для ника `!Ghastly` (без учёта регистра) — в профиле, ленте,
  комментариях, отзывах, чатах и мини-карточке.
- **Загрузка аватарки**: чтение и сжатие в IO (`512`, `quality = 80`), путь
  `avatars/{id}_{время}.jpg`, `upsert = true`, обновление `profiles` по `id`
  (включая `dev-...`), мгновенное обновление UI и текст ошибки в Toast.
- **Подписки и друзья**: новая таблица `follows`; взаимная подписка = друзья.
  Мини-карточка со счётчиками «Друзья | Подписчики | Подписки», кнопками
  «Подписаться» / «Вы подписаны» / «Написать» + «В друзьях» и переходом
  в полноценный чужой профиль (без FAB «+ Пост»).
- **Дизайн**: анимированные узоры Material You (`primary/tertiary` alpha 0.08)
  на шапке профиля, пустых состояниях и крупных карточках; карточки
  `surfaceContainerLow` со скруглением 24–28 dp, обводкой
  `outlineVariant.copy(alpha = 0.35f)` и пружинным нажатием
  `spring(dampingRatio = 0.75f, stiffness = 400f)`.
- **Вкладки**: Прил., Игры, Лента, Новости, Чаты, Профиль; активная — пилюля
  `secondaryContainer` с пружинной анимацией.
- **SQL**: колонка `profiles.rotate_avatar_shape` и таблица `follows` —
  блок 11c в миграции ниже.

## Патч 0.8.0 — чаты, друзья и единая аватарка

- **Аватарка больше не виснет на 100%**: сжатие, загрузка в `apks` и запись
  `avatar_url` в `profiles` обёрнуты в `withTimeout(25_000L)`, а индикатор
  сбрасывается в `finally` при любом исходе. В `avatar_url` добавляется
  `?t=…`, чтобы картинка обновилась сразу.
- **Вкладка «Чаты»** в нижней навигации вместо кнопки «Диалоги» в профиле.
  Подписи вкладок короткие, в одну строку, без наездов.
- **Кликабельные ники и аватарки** в ленте, постах, репостах, комментариях и
  отзывах: открывается профиль пользователя. Свой профиль — переход на
  вкладку «Профиль».
- **Друзья** (`friendships`): в чужом профиле одна кнопка «Добавить в друзья»;
  после добавления — две кнопки равной высоты «Написать» и «Удалить».
- **Чат в стиле Material You**: `Scaffold` с `statusBarsPadding` в шапке,
  шапка с формой аватарки собеседника и кликабельным ником, группировка по
  дням, бабблы с мини-аватаркой у последнего сообщения серии, капсула ввода
  с быстрыми реакциями, отправкой фото и `navigationBarsPadding().imePadding()`.
- **`UserAvatar`** — единый компонент аватарки: форма из настроек профиля
  применяется в шапке, ленте, отзывах, списке чатов и внутри чата.
- **SQL**: таблица `friendships` и колонка `direct_messages.media_url` —
  блок 11b в миграции ниже.

## Патч 0.7.3

- **«Software caused connection abort» при загрузке аватарки**: на сервер
  уходил почти сырой файл из галереи. Теперь `ImageUtils.compressToJpeg`
  читает фото с `inSampleSize`, поворачивает по EXIF, уменьшает длинную
  сторону (512 — аватарка, 1280 — посты, новости, скриншоты) и отдаёт JPEG
  на 40–100 КБ. Память освобождается, потоки закрываются.
- **Загрузка из памяти**: `uploadImageBytes` отправляет `ByteArray` в
  `apks` (`avatars/${userId}_$ts.jpg`, `upsert = true`, `image/jpeg`),
  делает 2 попытки с паузой 500 мс — вторая идёт на свежем сокете.
- **Сеть**: `connectTimeout = 30 c`, `readTimeout = 60 c`, заголовок
  `Connection: close` (не берём «мёртвый» keep-alive сокет после галереи),
  понятный текст ошибки вместо `SocketException`.
- **Мгновенное обновление**: после загрузки `avatar_url` пишется в
  `profiles` и сразу в локальный стейт — аватарка видна без перезапуска.

## Патч 0.7.2

- **Краш при входе в аккаунт** (`IllegalStateException: Size is unspecified`):
  у async-картинки Coil `Painter.intrinsicSize` до загрузки равен
  `Size.Unspecified`, и чтение `.width` роняло отрисовку аватарки. Теперь
  размер проверяется через `isSpecified`, картинка грузится одной ветвью
  композиции, а отрисовка обёрнута в страховочный try-catch.
- **«Отрезанная» печенька у иконки**: число лепестков интерполировалось
  дробно (например 4.96), из-за чего контур не сходился в точке старта и
  `Path.close()` рисовал разрез. Теперь интерполируются радиусы двух
  периодических форм — шов всегда совпадает, контур гладкий.

## Патч 0.7.1

- **Встроенный CrashLog**: глобальный `Thread.setDefaultUncaughtExceptionHandler`
  сохраняет полный стектрейс в `files/last_crash.txt` и открывает отдельный
  экран (процесс `:crash`) с логом, кнопками «Скопировать лог» и
  «Перезапустить приложение».
- **Аватарка из галереи**: выбор URI, `openInputStream`, `decodeStream` и
  `Bitmap.compress` обёрнуты в строгий try-catch на `Dispatchers.IO`;
  проверяются `uri`, поток и `Bitmap`, используется `inSampleSize` (защита от
  `OutOfMemoryError`), а `takePersistableUriPermission` вызывается только с
  перехватом `SecurityException`.
- **Лента**: ключи `key = { index, post -> "feed_${post.id}_$index" }`, без
  вложенных `verticalScroll`, безопасная обработка пустых полей и дублей.
- **Экран входа**: заголовки, поля и подписи на тёмной карточке — белые
  (`Color.White`), читаемость больше не зависит от темы.
- **Морфинг иконки**: одна фигура (круг → сквиркл → 12-лучевая печенька →
  клевер) перетекает через полярную cos-гармонику с пружинным «толчком»,
  без наложения двух иконок через Crossfade.
- **Тумблер «Вертящаяся форма»**: `rememberInfiniteTransition` создаётся
  всегда и привязан к `spinShape` (плавное включение через spring), состояние
  сохраняется в профиле и локальных настройках.

## Что нового в 0.7.0

- **Экран приветствия и аккаунты**: анимированный фон Material You, иконка
  морфится между кругом, квадратом, печенькой и клевером, подпись
  «by !ghastly». Кнопки «Логин» и «Регистрация»: уникальный ник + пароль,
  профиль хранится в `profiles`, сессия — локально. После регистрации сверху
  выезжает тост «Регистрация успешна! Теперь залогиньтесь, пожалуйста».
- **Личные сообщения**: кнопка «Написать» в чужом профиле, экран диалога в
  стиле Pixel с автообновлением каждые 4 секунды, ник и бейджи собеседника
  сверху, список своих диалогов в профиле. Таблица `direct_messages`.
- **Бейджи везде**: профиль, посты, репосты, новости, комментарии-отзывы,
  шапка диалога. Нажатие на любой бейдж размывает фон (`Modifier.blur(16.dp)`)
  и пружинно увеличивает его в центр с названием, описанием и кнопкой ✕.
- **Ручной выбор 0–3 бейджей**: новый бейдж не надевается сам, на вкладке
  «Бейджи» появляется восклицательный знак «!», который гаснет после просмотра.
- **Top Toast о наградах**: «Поздравляем! Вы получили …» для бейджей, фонов
  панельки и секретных кодов.
- **Настройки разделены**: в профиле — только профиль (аватарка, форма,
  вращение, бейджи, панелька); темы, промокоды, выход и тизер iOS 26 — в
  квадратной кнопке `RoundedCornerShape(14.dp)` правее логотипа.
- **Исправлены баги**: аватарка больше не «висит вечно» (чтение через
  `ContentResolver.openInputStream`, JPEG 512×512, `Dispatchers.IO`, try-catch),
  публикация постов сверяет поля с колонками `posts` и показывает понятный
  текст ошибки.

## Что было в 0.6.0

- **Каталог как в Google Play**: пять вкладок — «Приложения», «Игры», «Лента»,
  «Новости», «Профиль». Строки с иконкой 56 dp (`RoundedCornerShape(14.dp)`),
  названием, разработчиком, рейтингом, размером и статусом.
- **Официальная карточка Ghastly Tok**: мод TikTok в стиле Material You / Google
  Pixel, статус «В разработке», плашка «Скоро выйдет», серая неактивная кнопка
  «В разработке (скачивание пока недоступно)». Описание, теги, скриншоты и
  отзывы открываются, скачать пока нельзя.
- **Экран приложения 1-в-1 как в Google Play**: шапка с кликабельным автором,
  полоса статистики из трёх колонок, широкая овальная кнопка (`CircleShape`),
  галерея скриншотов с полноэкранным просмотром, блок «Описание» со стрелкой и
  `AssistChip`-тегами, блок «Оцените приложение» с пятью контурными звёздами и
  spring-анимацией, список отзывов.
- **Dev-режим по 7 тапам** на логотип: после четвёртого появляется подсказка
  «Осталось 3 нажатия до Dev-режима...», после седьмого выдаётся бейдж Developer
  и кнопка «Опубликовать приложение / игру» (тип, название, описание, категория,
  `.apk`, до 8 скриншотов, размер, возрастной рейтинг).
- **Публикации привязаны к аккаунту**: в профиле появилась вкладка
  «Игры и приложения», чужие профили тоже показывают, что человек создал.
- **Эксклюзивная обводка создателя** — переливающаяся сине-зелёная
  (`Brush.sweepGradient` + анимация) и 2–3 парящих привидения. Только `!Ghastly`,
  активируется промокодом с `creator_only = true` из Supabase.
- **Настройки → Интерфейс**: три темы Material You (Pixel Ocean, Pixel Lavender,
  Pixel Matcha) применяются сразу; неактивная серая карточка
  «iOS 26 Liquid Glass · В разработке».
- **Настройки аватарки**: тумблер «Вертящаяся форма» (крутится только маска,
  фото стоит неподвижно), цвет панельки и 4 эксклюзивных узорных фона.
- **Система бейджей вместо титулов**: до 3 бейджей рядом с ником, клик открывает
  описание. Создатель, Developer (`</>`), Tester (колба), BRO (единственный
  скруглённый квадрат) и фирменный G с вращающейся печенькой.

## Экраны и возможности

- **Приложения / Игры**: официальная карточка создателя, публикации реальных
  разработчиков (у кого заполнен `developer_id`), поиск, рейтинг, размер,
  скачивания, установка APK.
- **Карточка приложения**: статистика, скриншоты, описание с тегами, оценка
  звёздами, отзывы, переход в профиль автора.
- **Новости**: `news` + `category`; поиск, фильтр интересов, фото и видео.
  Публикация доступна `!Ghastly` (или в Dev-режиме).
- **Лента**: `posts` всех пользователей, поиск, репост постов, свои посты можно
  изменить и удалить.
- **Профиль**: никнейм, описание, аватарка 512×512 JPEG, 5 фигур, вращение маски,
  баннер-панелька, бейджи, вкладки «Посты», «Репосты», «Игры и приложения».
- **Настройки профиля**: Интерфейс, Аватарка, Промокоды, Бейджи, Профиль.

Сеть — `HttpURLConnection` + `org.json` на корутинах (`Dispatchers.IO`),
без Retrofit, OkHttp и Supabase SDK. Клиент терпим к старой схеме: если SQL ниже
ещё не выполнен, чтение откатывается на старые колонки, а запись — на безопасный
набор полей.

## Промокоды

Промокоды больше не хранятся в приложении: APK не содержит ни одного кода или
пароля. При активации клиент отправляет введённый код (в верхнем регистре)
в таблицу `promo_codes` Supabase и смотрит строку с `is_active = true`.

| Колонка | Тип | Назначение |
|---|---|---|
| `code` | `text` (PK) | сам код, всегда в верхнем регистре |
| `reward_type` | `text` | `badge` или `banner` |
| `reward_value` | `text` | id бейджа (`creator`, `moderator`, `developer`, `tester`, `bro`) или фона (`aurora`, `grid`, `waves`, `confetti`) |
| `is_active` | `boolean` | `false` — код не принимается |
| `creator_only` | `boolean` | `true` — код работает только для `!Ghastly` |
| `created_at` | `timestamptz` | дата создания |

Если код найден и активен, показывается «Поздравляем! Вы получили …» и награда
применяется сразу. Иначе — «Промокод не найден или неактивен». Dev-режим
открывается только семью быстрыми тапами по заголовку GhastlyStore.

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
| `apps` | `id uuid`, `name`, `category`, `kind`, `status`, `version`, `description`, `icon_url`, `apk_url`, `discord_url`, `likes int`, `likes_count int`, `whats_new text`, `screenshots text[]`, `tags text[]`, `size_mb numeric`, `age_rating`, `downloads int`, `developer_id`, `developer_name`, `author_id`, `is_creator_app bool`, `card_color`, `moderation_status`, `created_at` |
| `notifications` | `id uuid`, `user_id text`, `title`, `body`, `app_id`, `app_name`, `kind`, `is_read bool`, `created_at` |
| `reviews` | `id uuid`, `app_id uuid`, `author`, `rating smallint`, `comment`, `likes int`, `likes_count int`, `liked_by_author bool`, `created_at` |
| `news` | `id uuid`, `title`, `content`, `media_url`, `media_type`, `category`, `created_at` |
| `posts` | `id uuid`, `user_id text`, `username`, `content`, `media_url`, `media_type`, `likes int`, `likes_count int`, `created_at` |
| `comments` | `id uuid`, `target_type text`, `target_id text`, `user_id text`, `username text`, `body text`, `reply_to_id text`, `reply_to_name text`, `reply_to_text text`, `likes int`, `likes_count int`, `liked_by_author bool`, `created_at` |
| `likes` | `id uuid`, `user_id text`, `target_type text`, `target_id text`, `created_at` |
| `profiles` | `id text` (device id), `username`, `bio`, `avatar_url`, `avatar_shape`, `spin_shape bool`, `ghost_frame bool`, `banner`, `banner_color bigint`, `badges text[]`, `selected_badges text[]`, `updated_at` |
| `reposts` | `id uuid`, `user_id text`, `review_id uuid null`, `post_id uuid null`, `note`, `created_at` |

`profiles.id` — постоянный идентификатор установки (`dev-<uuid>`).
`reviews.app_id` — uuid, поэтому у официального Ghastly Tok фиксированный
`a1a1a1a1-0000-4000-8000-000000000001`.

## SQL-миграция 0.7.0 (обязательно, SQL Editor → Run)

Выполните один раз. Скрипт идемпотентный: можно запускать повторно.

```sql
-- 1. Таблица приложений и игр ---------------------------------------------
create table if not exists public.apps (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    category text not null default 'Приложения',
    kind text not null default 'app',
    status text not null default 'released',
    version text not null default '1.0.0',
    description text not null default '',
    icon_url text not null default '',
    apk_url text not null default '',
    discord_url text not null default '',
    likes integer not null default 0,
    screenshots text[] not null default '{}',
    tags text[] not null default '{}',
    size_mb numeric not null default 0,
    age_rating text not null default '12+',
    downloads integer not null default 0,
    developer_id text not null default '',
    developer_name text not null default '',
    created_at timestamptz not null default now()
);

alter table public.apps add column if not exists kind text not null default 'app';
alter table public.apps add column if not exists status text not null default 'released';
alter table public.apps add column if not exists screenshots text[] not null default '{}';
alter table public.apps add column if not exists tags text[] not null default '{}';
alter table public.apps add column if not exists size_mb numeric not null default 0;
alter table public.apps add column if not exists age_rating text not null default '12+';
alter table public.apps add column if not exists downloads integer not null default 0;
alter table public.apps add column if not exists developer_id text not null default '';
alter table public.apps add column if not exists developer_name text not null default '';
alter table public.apps add column if not exists created_at timestamptz not null default now();

create index if not exists apps_kind_idx on public.apps (kind, created_at desc);
create index if not exists apps_developer_idx on public.apps (developer_id);

-- 2. Убираем старые заглушки (Void Launcher и тестовые записи) ------------
delete from public.apps
where id <> 'a1a1a1a1-0000-4000-8000-000000000001'
  and (
      lower(name) like '%void%'
      or lower(name) like '%тест%'
      or lower(name) like '%test app%'
      or lower(name) like '%placeholder%'
      or coalesce(developer_id, '') = ''
  );

-- 2b. Совместимость со старой схемой: card_color = 'default' ломал
--     check-ограничение apps_card_color_check при повторном запуске.
do $$
begin
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public' and table_name = 'apps' and column_name = 'card_color'
    ) then
        execute 'alter table public.apps alter column card_color set default ''standard''';
        execute 'update public.apps set card_color = ''standard'' where card_color is null or lower(trim(card_color)) not in (''standard'', ''cream'', ''green'', ''blue'')';
    end if;
    if exists (
        select 1 from information_schema.columns
        where table_schema = 'public' and table_name = 'apps' and column_name = 'moderation_status'
    ) then
        execute 'alter table public.apps alter column moderation_status set default ''approved''';
        execute 'update public.apps set moderation_status = ''approved'' where moderation_status is null or lower(trim(moderation_status)) not in (''pending'', ''approved'', ''rejected'')';
    end if;
end $$;

-- 3. Официальная карточка Ghastly Tok (в разработке) -----------------------
insert into public.apps (
    id, name, category, kind, status, version, description,
    icon_url, apk_url, discord_url, likes, screenshots, tags,
    size_mb, age_rating, downloads, developer_id, developer_name
) values (
    'a1a1a1a1-0000-4000-8000-000000000001',
    'Ghastly Tok',
    'Моды',
    'app',
    'in_development',
    '0.9.0-beta',
    'Ghastly Tok — мод TikTok в стиле Google Pixel и Material You. Чистый минималистичный интерфейс, пастельные акценты, плавные spring-анимации и полная поддержка тёмной темы. Внутри: лента без лишнего шума, умные жесты, быстрый поиск, скачивание видео и аккуратные настройки приватности. Приложение ещё в разработке: скоро здесь появятся скриншоты и кнопка установки.',
    '',
    '',
    '',
    0,
    '{}',
    array['Material You', 'TikTok Mod', 'Google Pixel'],
    48.6,
    '12+',
    0,
    'owner',
    '!Ghastly'
)
on conflict (id) do update set
    name = excluded.name,
    category = excluded.category,
    kind = excluded.kind,
    status = 'in_development',
    version = excluded.version,
    description = excluded.description,
    tags = excluded.tags,
    size_mb = excluded.size_mb,
    age_rating = excluded.age_rating,
    downloads = 0,
    developer_id = excluded.developer_id,
    developer_name = excluded.developer_name;

-- 4. Профили: бейджи, баннеры, вращение, обводка --------------------------
alter table public.profiles
    add column if not exists spin_shape boolean not null default true;
alter table public.profiles
    add column if not exists ghost_frame boolean not null default false;
alter table public.profiles
    add column if not exists banner text not null default 'plain';
alter table public.profiles
    add column if not exists banner_color bigint not null default 0;
alter table public.profiles
    add column if not exists badges text[] not null default '{}';
alter table public.profiles
    add column if not exists selected_badges text[] not null default '{}';
alter table public.profiles
    add column if not exists avatar_shape text not null default 'cookie';
alter table public.profiles
    add column if not exists updated_at timestamptz not null default now();

-- 5. Категория официальных новостей ---------------------------------------
alter table public.news
    add column if not exists category text not null
    default 'Обновления магазина';

-- 6. Репосты: посты и подписи ---------------------------------------------
alter table public.reposts
    add column if not exists post_id uuid;
alter table public.reposts
    add column if not exists note text not null default '';
alter table public.reposts
    alter column review_id drop not null;

delete from public.reposts a
using public.reposts b
where a.ctid > b.ctid
  and a.user_id = b.user_id
  and coalesce(a.review_id::text, a.post_id::text)
      = coalesce(b.review_id::text, b.post_id::text);

create unique index if not exists reposts_unique_target
    on public.reposts (user_id, (coalesce(review_id, post_id)))
    where coalesce(review_id, post_id) is not null;

-- 7. Честные счётчики ------------------------------------------------------
update public.apps set likes = 0 where id <> 'a1a1a1a1-0000-4000-8000-000000000001';

-- 8. Права и RLS ----------------------------------------------------------
grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on public.apps to anon, authenticated;
grant select, insert, update, delete on public.reviews to anon, authenticated;
grant select, insert, update, delete on public.posts to anon, authenticated;
grant select, insert, update, delete on public.news to anon, authenticated;
grant select, insert, update, delete on public.reposts to anon, authenticated;
grant select, insert, update, delete on public.profiles to anon, authenticated;

alter table public.apps enable row level security;
alter table public.reviews enable row level security;
alter table public.posts enable row level security;
alter table public.reposts enable row level security;
alter table public.profiles enable row level security;

drop policy if exists "apps readable" on public.apps;
drop policy if exists "apps insertable" on public.apps;
drop policy if exists "apps updatable" on public.apps;
create policy "apps readable" on public.apps for select using (true);
create policy "apps insertable" on public.apps for insert with check (true);
create policy "apps updatable" on public.apps for update using (true) with check (true);

drop policy if exists "reviews readable" on public.reviews;
drop policy if exists "reviews insertable" on public.reviews;
drop policy if exists "reviews updatable" on public.reviews;
drop policy if exists "reviews deletable" on public.reviews;
create policy "reviews readable" on public.reviews for select using (true);
create policy "reviews insertable" on public.reviews for insert with check (true);
create policy "reviews updatable" on public.reviews for update using (true) with check (true);
create policy "reviews deletable" on public.reviews for delete using (true);

drop policy if exists "profiles readable" on public.profiles;
drop policy if exists "profiles insertable" on public.profiles;
drop policy if exists "profiles updatable" on public.profiles;
create policy "profiles readable" on public.profiles for select using (true);
create policy "profiles insertable" on public.profiles for insert with check (true);
create policy "profiles updatable" on public.profiles for update using (true) with check (true);

drop policy if exists "posts readable" on public.posts;
drop policy if exists "posts insertable" on public.posts;
drop policy if exists "posts updatable" on public.posts;
drop policy if exists "posts deletable" on public.posts;
create policy "posts readable" on public.posts for select using (true);
create policy "posts insertable" on public.posts for insert with check (true);
create policy "posts updatable" on public.posts for update using (true) with check (true);
create policy "posts deletable" on public.posts for delete using (true);

-- 9. Чистка тестового отзыва (если он был) --------------------------------
delete from public.reviews where author = 'SelfTest';

-- 10. Аккаунты 0.7.0: пароль (SHA-256) и уникальный ник ---------------------
alter table public.profiles
    add column if not exists password_hash text not null default '';
alter table public.profiles
    alter column password_hash set default '';

-- Если в таблице уже есть дубли ников, оставляем самый свежий аккаунт.
delete from public.profiles a
using public.profiles b
where a.ctid < b.ctid
  and lower(a.username) = lower(b.username);

create unique index if not exists profiles_username_key
    on public.profiles (lower(username));

-- 11. Личные сообщения (direct_messages) -----------------------------------
create table if not exists public.direct_messages (
    id uuid primary key default gen_random_uuid(),
    sender_id text not null,
    sender_name text not null default '',
    recipient_id text not null,
    recipient_name text not null default '',
    body text not null default '',
    created_at timestamptz not null default now()
);

create index if not exists direct_messages_sender_idx
    on public.direct_messages (sender_id, created_at desc);
create index if not exists direct_messages_recipient_idx
    on public.direct_messages (recipient_id, created_at desc);

grant select, insert, update, delete on public.direct_messages
    to anon, authenticated;
alter table public.direct_messages enable row level security;

drop policy if exists "messages readable" on public.direct_messages;
drop policy if exists "messages insertable" on public.direct_messages;
drop policy if exists "messages deletable" on public.direct_messages;
create policy "messages readable" on public.direct_messages
    for select using (true);
create policy "messages insertable" on public.direct_messages
    for insert with check (true);
create policy "messages deletable" on public.direct_messages
    for delete using (true);

-- Автообновление диалогов (в панели это Realtime → direct_messages).
do $$
begin
    alter publication supabase_realtime add table public.direct_messages;
exception
    when duplicate_object then null;
    when undefined_object then null;
end $$;

-- 11b. Друзья (friendships) и фото в сообщениях ------------------------------
-- media_url добавляется к уже существующей direct_messages.
alter table public.direct_messages
    add column if not exists media_url text not null default '';

create table if not exists public.friendships (
    id bigint generated by default as identity primary key,
    user_id text not null,
    friend_id text not null,
    created_at timestamptz not null default now(),
    unique (user_id, friend_id)
);

create index if not exists friendships_user_idx
    on public.friendships (user_id);
create index if not exists friendships_friend_idx
    on public.friendships (friend_id);

grant select, insert, update, delete on public.friendships
    to anon, authenticated;
alter table public.friendships enable row level security;

drop policy if exists "friendships readable" on public.friendships;
drop policy if exists "friendships insertable" on public.friendships;
drop policy if exists "friendships deletable" on public.friendships;
create policy "friendships readable" on public.friendships
    for select using (true);
create policy "friendships insertable" on public.friendships
    for insert with check (true);
create policy "friendships deletable" on public.friendships
    for delete using (true);

-- 11c. Подписки и вращение формы аватарки (0.9.0) --------------------------
alter table public.profiles
    add column if not exists rotate_avatar_shape boolean not null default false;

create table if not exists public.follows (
    id bigint generated by default as identity primary key,
    follower_id text not null,
    following_id text not null,
    created_at timestamptz not null default now(),
    unique (follower_id, following_id)
);

create index if not exists follows_follower_idx
    on public.follows (follower_id);
create index if not exists follows_following_idx
    on public.follows (following_id);

grant select, insert, update, delete on public.follows to anon, authenticated;
alter table public.follows enable row level security;

drop policy if exists "follows readable" on public.follows;
drop policy if exists "follows insertable" on public.follows;
drop policy if exists "follows deletable" on public.follows;
create policy "follows readable" on public.follows
    for select using (true);
create policy "follows insertable" on public.follows
    for insert with check (true);
create policy "follows deletable" on public.follows
    for delete using (true);

-- 12. Storage: bucket apks и политики на файлы -----------------------------
insert into storage.buckets (id, name, public)
values ('apks', 'apks', true)
on conflict (id) do update set public = true;

drop policy if exists "apks read" on storage.objects;
drop policy if exists "apks insert" on storage.objects;
drop policy if exists "apks update" on storage.objects;
drop policy if exists "apks delete" on storage.objects;
create policy "apks read" on storage.objects
    for select using (bucket_id = 'apks');
create policy "apks insert" on storage.objects
    for insert with check (bucket_id = 'apks');
create policy "apks update" on storage.objects
    for update using (bucket_id = 'apks') with check (bucket_id = 'apks');
create policy "apks delete" on storage.objects
    for delete using (bucket_id = 'apks');

-- 12b. Storage: публичный bucket avatars и политики на аватарки ---------------
insert into storage.buckets (id, name, public)
values ('avatars', 'avatars', true)
on conflict (id) do update set public = true;

drop policy if exists "avatars read" on storage.objects;
drop policy if exists "avatars insert" on storage.objects;
drop policy if exists "avatars update" on storage.objects;
drop policy if exists "avatars delete" on storage.objects;
create policy "avatars read" on storage.objects
    for select using (bucket_id = 'avatars');
create policy "avatars insert" on storage.objects
    for insert with check (bucket_id = 'avatars');
create policy "avatars update" on storage.objects
    for update using (bucket_id = 'avatars') with check (bucket_id = 'avatars');
create policy "avatars delete" on storage.objects
    for delete using (bucket_id = 'avatars');

-- 13. Финальные права ------------------------------------------------------
grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on public.direct_messages to anon, authenticated;
grant select, insert, update, delete on public.friendships to anon, authenticated;
```

## SQL-миграция 0.9.4 (модерация, уведомления, цвета)

Выполните в SQL Editor → Run. Скрипт идемпотентный.

```sql
-- 1. Новые колонки приложений ------------------------------------------------
alter table public.apps add column if not exists author_id text not null default '';
alter table public.apps add column if not exists is_creator_app boolean not null default false;
alter table public.apps add column if not exists card_color text not null default 'standard';
alter table public.apps add column if not exists moderation_status text not null default 'approved';
alter table public.apps alter column card_color set default 'standard';
alter table public.apps alter column moderation_status set default 'approved';

update public.apps set moderation_status = 'approved'
where moderation_status is null or moderation_status = '';

-- Старые значения card_color могут быть другими — приводим к standard.
update public.apps
set card_color = 'standard'
where card_color is null
   or lower(trim(card_color)) not in ('standard', 'cream', 'green', 'blue');

update public.apps
set moderation_status = 'approved'
where moderation_status is null
   or lower(trim(moderation_status)) not in ('pending', 'approved', 'rejected');

alter table public.apps drop constraint if exists apps_moderation_status_check;
alter table public.apps add constraint apps_moderation_status_check
    check (moderation_status in ('pending', 'approved', 'rejected'));
alter table public.apps drop constraint if exists apps_card_color_check;
alter table public.apps add constraint apps_card_color_check
    check (card_color in ('standard', 'cream', 'green', 'blue'));

create index if not exists apps_moderation_idx
    on public.apps (moderation_status, created_at desc);
create index if not exists apps_author_idx on public.apps (author_id);

-- 2. Старые публикации: автор и официальные приложения !Ghastly --------------
update public.apps
set author_id = coalesce(nullif(author_id, ''), nullif(developer_id, ''), '')
where coalesce(author_id, '') = '';

update public.apps
set author_id = coalesce(
        (select id from public.profiles where lower(username) = lower('!Ghastly') limit 1),
        nullif(author_id, ''),
        nullif(developer_id, ''),
        ''
    ),
    is_creator_app = true,
    moderation_status = 'approved',
    developer_id = 'owner',
    developer_name = '!Ghastly'
where id = 'a1a1a1a1-0000-4000-8000-000000000001'
   or lower(developer_name) = lower('!Ghastly');

update public.apps
set is_creator_app = true,
    moderation_status = 'approved'
where lower(developer_name) = lower('!Ghastly');

-- 3. Бейджи создателя и модератора профилю !Ghastly --------------------------
update public.profiles
set badges = (
        select array_agg(distinct b)
        from unnest(coalesce(badges, '{}') || array['creator', 'moderator']) as b
    ),
    selected_badges = (
        select array_agg(distinct b)
        from unnest(coalesce(selected_badges, '{}') || array['creator', 'moderator']) as b
    ),
    updated_at = now()
where lower(username) = lower('!Ghastly');

-- 4. Уведомления (ящик сообщений) -------------------------------------------
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id text not null,
    title text not null default '',
    body text not null default '',
    app_id text not null default '',
    app_name text not null default '',
    kind text not null default 'info',
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

alter table public.notifications add column if not exists user_id text not null default '';
alter table public.notifications add column if not exists title text not null default '';
alter table public.notifications add column if not exists body text not null default '';
alter table public.notifications add column if not exists app_id text not null default '';
alter table public.notifications add column if not exists app_name text not null default '';
alter table public.notifications add column if not exists kind text not null default 'info';
alter table public.notifications add column if not exists is_read boolean not null default false;
alter table public.notifications add column if not exists created_at timestamptz not null default now();

create index if not exists notifications_user_idx
    on public.notifications (user_id, created_at desc);
create index if not exists notifications_unread_idx
    on public.notifications (user_id, is_read);

alter table public.notifications enable row level security;

drop policy if exists "notifications read" on public.notifications;
drop policy if exists "notifications insert" on public.notifications;
drop policy if exists "notifications update" on public.notifications;
drop policy if exists "notifications delete" on public.notifications;

create policy "notifications read" on public.notifications
    for select using (true);
create policy "notifications insert" on public.notifications
    for insert with check (true);
create policy "notifications update" on public.notifications
    for update using (true) with check (true);
create policy "notifications delete" on public.notifications
    for delete using (true);

-- 5. Права -------------------------------------------------------------------
grant usage on schema public to anon, authenticated;
grant select, insert, update, delete on public.notifications to anon, authenticated;
```

Заявки в разработчики живут в этой же таблице `notifications`: `kind =
dev_apply`, `app_id` — id заявителя, `app_name` — его ник. Модераторы
разворачивают письмо в ящике и одобряют его (бейдж `dev`) или отклоняют с
причиной. Отдельная таблица и дополнительные SQL-политики не нужны.

Если аккаунт `!Ghastly` ещё не создан в `profiles`, сначала войдите в него
в приложении: тогда скрипт привяжет приложения к правильному id автоматически.

## SQL-миграция 0.9.5 (обязательно: лайки, комментарии, «Что нового»)

Выполните в SQL Editor → Run. Скрипт идемпотентный: можно запускать повторно.
Без него лайки откатываются, комментарии не отправляются, а поле «Что нового»
не сохраняется — в таблице `likes`/`comments` или колонках `likes_count`,
`liked_by_author`, `whats_new` возникает ошибка схемы.

Если раньше не выполняли миграции 0.7.0 и 0.9.4 — выполните и их тоже (они
тоже идемпотентны). Блок уведомлений ниже создаёт `notifications` на случай,
если миграция 0.9.4 ещё не применялась.

```sql
-- 1. Приложения: лайки и «Что нового» ----------------------------------------
alter table public.apps add column if not exists likes integer not null default 0;
alter table public.apps add column if not exists likes_count integer not null default 0;
alter table public.apps add column if not exists whats_new text not null default '';

update public.apps
set likes_count = likes
where coalesce(likes_count, 0) = 0
  and coalesce(likes, 0) > 0;

-- 2. Отзывы и посты: счётчики лайков и отметка «Понравилось автору» -----------
alter table public.reviews add column if not exists likes integer not null default 0;
alter table public.reviews add column if not exists likes_count integer not null default 0;
alter table public.reviews add column if not exists liked_by_author boolean not null default false;

alter table public.posts add column if not exists likes integer not null default 0;
alter table public.posts add column if not exists likes_count integer not null default 0;

update public.reviews
set likes_count = likes
where coalesce(likes_count, 0) = 0
  and coalesce(likes, 0) > 0;

update public.posts
set likes_count = likes
where coalesce(likes_count, 0) = 0
  and coalesce(likes, 0) > 0;

-- 3. Универсальные лайки: кто поставил сердечко -------------------------------
create table if not exists public.likes (
    id uuid primary key default gen_random_uuid(),
    user_id text not null,
    target_type text not null,
    target_id text not null,
    created_at timestamptz not null default now(),
    unique (user_id, target_type, target_id)
);

alter table public.likes add column if not exists user_id text not null default '';
alter table public.likes add column if not exists target_type text not null default '';
alter table public.likes add column if not exists target_id text not null default '';
alter table public.likes add column if not exists created_at timestamptz not null default now();

create index if not exists likes_user_idx on public.likes (user_id);
create index if not exists likes_target_idx on public.likes (target_type, target_id);

grant select, insert, update, delete on public.likes to anon, authenticated;
alter table public.likes enable row level security;

drop policy if exists "likes readable" on public.likes;
drop policy if exists "likes insertable" on public.likes;
drop policy if exists "likes updatable" on public.likes;
drop policy if exists "likes deletable" on public.likes;
create policy "likes readable" on public.likes for select using (true);
create policy "likes insertable" on public.likes for insert with check (true);
create policy "likes updatable" on public.likes for update using (true) with check (true);
create policy "likes deletable" on public.likes for delete using (true);

-- 4. Комментарии и ответы -----------------------------------------------------
create table if not exists public.comments (
    id uuid primary key default gen_random_uuid(),
    target_type text not null,
    target_id text not null,
    user_id text not null,
    username text not null default 'Пользователь',
    body text not null default '',
    reply_to_id text not null default '',
    reply_to_name text not null default '',
    reply_to_text text not null default '',
    likes integer not null default 0,
    likes_count integer not null default 0,
    liked_by_author boolean not null default false,
    created_at timestamptz not null default now()
);

alter table public.comments add column if not exists target_type text not null default '';
alter table public.comments add column if not exists target_id text not null default '';
alter table public.comments add column if not exists user_id text not null default '';
alter table public.comments add column if not exists username text not null default 'Пользователь';
alter table public.comments add column if not exists body text not null default '';
alter table public.comments add column if not exists reply_to_id text not null default '';
alter table public.comments add column if not exists reply_to_name text not null default '';
alter table public.comments add column if not exists reply_to_text text not null default '';
alter table public.comments add column if not exists likes integer not null default 0;
alter table public.comments add column if not exists likes_count integer not null default 0;
alter table public.comments add column if not exists liked_by_author boolean not null default false;
alter table public.comments add column if not exists created_at timestamptz not null default now();

create index if not exists comments_target_idx
    on public.comments (target_type, target_id, created_at);
create index if not exists comments_user_idx on public.comments (user_id);

grant select, insert, update, delete on public.comments to anon, authenticated;
alter table public.comments enable row level security;

drop policy if exists "comments readable" on public.comments;
drop policy if exists "comments insertable" on public.comments;
drop policy if exists "comments updatable" on public.comments;
drop policy if exists "comments deletable" on public.comments;
create policy "comments readable" on public.comments for select using (true);
create policy "comments insertable" on public.comments for insert with check (true);
create policy "comments updatable" on public.comments for update using (true) with check (true);
create policy "comments deletable" on public.comments for delete using (true);

-- 5. Уведомления об ответах (если миграция 0.9.4 ещё не выполнялась) ----------
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id text not null,
    title text not null default '',
    body text not null default '',
    app_id text not null default '',
    app_name text not null default '',
    kind text not null default 'info',
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

alter table public.notifications enable row level security;

drop policy if exists "notifications read" on public.notifications;
drop policy if exists "notifications insert" on public.notifications;
drop policy if exists "notifications update" on public.notifications;
drop policy if exists "notifications delete" on public.notifications;
create policy "notifications read" on public.notifications for select using (true);
create policy "notifications insert" on public.notifications for insert with check (true);
create policy "notifications update" on public.notifications for update using (true) with check (true);
create policy "notifications delete" on public.notifications for delete using (true);

grant select, insert, update, delete on public.notifications to anon, authenticated;

-- 6. Принудительно обновляем кэш схемы PostgREST ------------------------------
notify pgrst, 'reload schema';
```

## Storage

Публичный bucket **`apks`** создаётся SQL-скриптом выше (или вручную:
`Storage → New bucket → имя apks → Public → Save`). Политики `storage.objects`
на чтение/запись/удаление для `bucket_id = 'apks'` тоже создаёт скрипт —
именно из-за их отсутствия раньше появлялись ошибки «Bucket not found» и
запрет загрузки аватарок и скриншотов.

Если создаёте вручную: `Storage → Policies → apks → New policy → For full
customization` и разрешите `SELECT`, `INSERT`, `UPDATE`, `DELETE` для роли
`anon` (условие `bucket_id = 'apks'`).

## Realtime

Для мгновенных сообщений включите `Database → Replication → supabase_realtime
→ direct_messages` (в SQL это делает `alter publication supabase_realtime add
table public.direct_messages`). Приложение дополнительно опрашивает диалог
каждые 4 секунды, поэтому чат работает даже без Realtime.

Папки:

```
apk/<время>-app.apk        — APK приложений и игр
avatars/<время>-img.jpg    — аватарки 512×512 JPEG
shots/<время>-shot.jpg     — скриншоты приложений
news/<время>-photo.jpg     — фото новостей (до 1280 px)
news/<время>-video.mp4     — видео новостей (как есть)
posts/<время>-photo.jpg    — фото постов
posts/<время>-video.mp4    — видео постов
```

Публичные ссылки: `https://<project>.supabase.co/storage/v1/object/public/apks/<путь>`.

## Структура кода

```
app/src/main/java/com/ghastlystore/app/
├── MainActivity.kt     — вход/приветствие, 5 вкладок, шапка, FAB, загрузка APK
├── AuthScreen.kt       — анимированный splash, морф-иконка, логин и регистрация
├── ChatScreen.kt       — личный диалог, пузыри сообщений, список диалогов
├── SettingsSheet.kt    — настройки приложения: темы, промокоды, выход
├── State.kt            — состояние, аккаунт, тема, бейджи, чаты, публикации
├── StoreScreen.kt      — каталог Google Play-стиля, StoreRow, иконка
├── AppDetailScreen.kt  — карточка приложения, статистика, скриншоты, отзывы
├── NewsScreen.kt       — официальная лента, поиск, фильтр интересов
├── FeedScreen.kt       — лента сообщества, PostCard, RepostTile, ReviewTile
├── ProfileScreen.kt    — профиль, баннер, бейджи, настройки профиля
├── Sheets.kt           — PIN, публикация, новости, посты, репост, автор
├── Badges.kt           — 5 бейджей, крупный просмотр, узорные баннеры
├── CookieAvatar.kt     — 5 фигур, вращение маски, обводка с привидениями
├── CommonUi.kt         — звёзды, чипы, поля, springClick, VerifiedBadge
├── Theme.kt            — 3 темы Material You и градиенты
├── Models.kt           — модели, бейджи, статусы, официальная карточка
├── MediaTools.kt       — сжатие картинок, prepareAvatar 512×512
├── ImageUtils.kt       — JPEG из галереи: EXIF-поворот, 512/1280, ByteArray
├── Auth.kt             — SHA-256 хеш пароля аккаунта
├── LocalPrefs.kt       — device id, сессия, тема, бейджи, баннеры, кэш профиля
├── SupabaseClient.kt   — REST: apps, reviews, news, posts, profiles, чаты
├── CrashLog.kt         — глобальный перехватчик вылетов и экран CrashLog
└── ApkInstaller.kt     — скачивание в cache/apk + FileProvider + установщик
```

## Ограничения

- Лайки хранятся в `likes` (`user_id`, `target_type`, `target_id`), а счётчики — в `likes_count` (у приложений также в старом поле `likes`).
- Чужой профиль ищется по `username`: одинаковые ники дадут первый найденный.
- Без bucket `apks` работают только публикации по ссылке: загрузка файлов
  вернёт ошибку «Bucket apks не создан».
- Удаление поста не удаляет файл из Storage.
