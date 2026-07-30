# CloudWave for Android

Нативный Android-клиент для CloudWave — Kotlin + Jetpack Compose + Media3.

Отдельный проект от сайта, но работает с **тем же** backend (Spring Boot). Backend
не модифицируется: приложение пользуется существующим API.

## Сборка

Требуется Android Studio (ради bundled JBR 21 — AGP 9 не соберётся на системном JDK 17).

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug
```

Стек: AGP 9 (встроенный Kotlin — плагина `kotlin-android` тут нет), Gradle 9.6,
compileSdk 37, minSdk 26.

## Адрес backend

Задаётся в `app/build.gradle.kts` как `BuildConfig.BASE_URL`:

| Сборка | URL |
|---|---|
| debug | `http://10.0.2.2:8080/` — хост-машина с точки зрения **эмулятора** |
| release | `https://cloudwave.example.com/` — заменить на реальный домен |

`10.0.2.2` работает только в эмуляторе. Для физического телефона нужно:
1. добавить LAN-IP Mac в `app/src/main/res/xml/network_security_config.xml`,
2. заставить Spring Boot слушать `0.0.0.0`, а не localhost,
3. поменять `BASE_URL` на этот IP.

Слэш в конце `BASE_URL` обязателен — иначе Retrofit отрезает последний сегмент пути.

## Гостевой вход — временный костыль

Кнопка «Войти как гость» логинится обычным `POST /api/auth/login` под заранее
зарегистрированным аккаунтом, чьи email и пароль зашиты в `BuildConfig`.

```bash
cp secrets.properties.example secrets.properties
# вписать email/пароль обычного (не админского) аккаунта
```

`secrets.properties` в `.gitignore`. Если поля пустые — кнопка **вообще не
композится**, так что убрать костыль = очистить два свойства, без правок кода.

⚠️ Строки из `buildConfigField` достаются из APK через `strings`/jadx даже с R8.
Гостевой аккаунт должен быть таким, чей пароль не жалко считать публичным.

**TODO:** заменить на серверный `POST /api/auth/guest`, выдающий короткоживущий
токен с ограниченными правами.

## Известные компромиссы

**Мусор в истории прослушиваний.** Backend пишет запись в аналитику на *каждый*
Range-запрос к `/api/stream/{id}`. Перемотки назад в уже скачанные байты гасит
`SimpleCache` (256 МБ, `playback/StreamCache.kt`), но при включённом shuffle
ExoPlayer предзагружает «следующий» трек, а на самом переходе может взять другой —
в `/api/history` попадают треки, которых пользователь не слышал. Принято как есть:
история отдаёт distinct-список, дубли схлопываются. Если станет заметно — отключать
предзагрузку через `setPreloadConfiguration`, ценой бесшовных переходов.

**Токен живёт 24 часа, refresh-эндпоинта нет.** 401 ловится в трёх местах:
`AuthInterceptor`, `Player.Listener.onPlayerError` и корневая композиция, слушающая
`SessionManager`. 403 при этом **не** разлогинивает — в веб-версии это баг.

**Пагинация.** Сервер считает страницу как `offset / limit` (целочисленное деление),
поэтому `offset` обязан быть кратен `limit`. `TrackRepository` принимает номер
страницы и считает offset сам — ошибиться нельзя.

**DTO трека в плейлисте урезан:** нет `album`/`releaseType`, `coverUrl` всегда null.
`Mappers.kt` дозаполняет его из каталога либо синтезирует `/api/covers/{id}`.
