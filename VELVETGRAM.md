# VelvetGram (v1 — Base + Native Design Module)

**VelvetGram** — быстрый, нативный Android-клиент на базе официального `TelegramMessenger/Telegram-Android` (13.4.6), созданный без тяжёлого плагинного движка, с плавным 120 Гц дизайном и автоматической синхронизацией с обновлениями Telegram.

## Что уже реализовано (v1)

- **Нативный модуль дизайна `VelvetGram Design` (Настройки → Дизайн VelvetGram)** — встроен прямо в рендерер, работает с `O(1)` таблицей цветов (без аллокаций и лагов при скролле).
- **Живая интерактивная превью-карточка** в настройках — сразу показывает радиусы, цвета, AMOLED, эффект стекла и пружинную анимацию по нажатию.
- **6 готовых профилей в 1 клик**: *Velvet Noir*, *Аметист Стекло*, *AMOLED Неон*, *Material You*, *Мягкий стиль*, *Стандарт*.
- **Цвета и поверхности**:
  - 10 дизайнерских акцентов + произвольный HEX-цвет (`#RRGGBB`) с авто-подбором контраста по WCAG 2.1.
  - **Material You** (Android 12+ динамические цвета из обоев).
  - **Чистый AMOLED чёрный** (`#000000` фоны, `#0C0C12` карточки, `#050508` панели).
  - **Размытие и эффект стекла** с настройкой интенсивности.
- **Гибкие радиусы скругления**:
  - Аватары (`0dp` квадрат → `16dp` сквиркл → `28dp` круг, пропорционально для всех размеров).
  - Пузыри сообщений (`2dp – 24dp`).
  - Поле ввода / остров чата (`4dp – 28dp`).
  - Карточки и поверхности (`0dp – 28dp`).
  - Плавающая кнопка нового чата FAB (`6dp – 24dp`).
- **Аппаратные 120 Гц пружинные анимации (`SpringAnimation`)**:
  - Плавный микро-импульс поля ввода и кнопки отправки при печати (с rate-limit 90мс против фризов).
  - Упругий отскок при отправке сообщения.
  - 4 стиля физики: *Выкл / Деликатная / Velvet Пружина / Упругая*.
- **Локальные фишки (Local Premium Perks)**:
  - Локальное скрытие спонсорских сообщений в каналах и ботах.
  - Разблокировка всех иконок приложения без подписки + фирменный градиент VelvetGram.
  - Опциональное скрытие баннеров Telegram Premium в настройках.
- **Автосборка APK и авто-синхронизация с Telegram**:
  - `.github/workflows/build.yml` — запускает JUnit-тесты, собирает `VelvetGram.apk` и публикует в **GitHub Releases** (можно скачать прямо с телефона!).
  - `.github/workflows/upstream-sync.yml` — ежедневно проверяет обновления `TelegramMessenger/Telegram-Android` и автоматически создаёт PR.
  - Отдельный `applicationId` (`org.velvetgram.messenger`, для standalone-APK — `org.velvetgram.messenger.web`) — ставится **рядом** с официальным Telegram и exteraGram.

## Настройка личного `API_ID` и `API_HASH`

При первой настройке `my.telegram.org` выдал временный лимит (`Too many attempts. Please try again later.`), что часто бывает при активном VPN/прокси.

Когда отключишь VPN:
1. Открой `https://my.telegram.org/apps` → создай приложение **VelvetGram** (Android).
2. Добавь полученные значения в **GitHub → Settings → Secrets and variables → Actions**:
   - `VELVET_APP_ID`
   - `VELVET_APP_HASH`
3. Для локальных сборок можно также прописать их в `local.properties` (файл в `.gitignore`):
   ```properties
   VELVET_APP_ID=12345678
   VELVET_APP_HASH=your_api_hash_here
   ```

## Локальный запуск тестов и сборки

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Быстрые JUnit-тесты модуля дизайна
java -cp gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :TMessagesProj:testDebugUnitTest

# Сборка APK для arm64-v8a
java -cp gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :TMessagesProj_AppStandalone:assembleAfatStandalone -PvelvetAbi=arm64-v8a
```

## Планы на v2 (после стабилизации v1)
- Нативный модуль **Velvet Ghost & History** (режим призрака, сохранение удалённых и отредактированных сообщений в локальной SQLite БД без лагов).
