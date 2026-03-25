# LocalLlmChat

Android-приложение для чата с локальной LLM через Google MediaPipe LLM Inference API.

## Сборка

Из-за особенностей Windows-окружения (проект на H:, Gradle-кэш по умолчанию на C:), для сборки нужно:

```bash
GRADLE_USER_HOME=H:/gradle_home JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=C:/tmp_gradle" ./gradlew.bat assembleDebug --no-daemon
```

- `GRADLE_USER_HOME=H:/gradle_home` — обязательно, иначе KSP (Dagger) падает из-за cross-drive paths
- `JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=C:/tmp_gradle"` — fix для Java 21 Unix domain socket на Windows
- `--no-daemon` — опционально, но стабильнее в текущем окружении

## Стек технологий

- **Язык**: Kotlin 2.2.10
- **UI**: Jetpack Compose + Material 3 (BOM 2026.03.00)
- **Архитектура**: Clean Architecture (data/domain/presentation)
- **Presentation**: MVI (State, Intent, Effect)
- **DI**: Dagger 2 (KSP) — AppComponent, модули, ViewModelFactory с multibinding
- **Навигация**: Jetpack Navigation Compose
- **Сеть**: Retrofit 2.11 + OkHttp 4.12
- **Сериализация**: Kotlinx Serialization
- **LLM**: Google MediaPipe tasks-genai 0.10.33
- **AGP**: 9.1.0, minSdk 29, targetSdk 36

## Структура пакетов

```
ru.haraev.localllmchat/
├── app/                          # Application class (LocalLlmChatApp)
├── di/                           # Dagger: AppComponent, AppModule, NetworkModule, ViewModelFactory, ViewModelKey
├── feature/
│   ├── model_selection/          # Фича выбора модели
│   │   ├── data/api/             # HuggingFaceApi (Retrofit)
│   │   ├── data/model/           # HuggingFaceModelDto (kotlinx.serialization)
│   │   ├── data/repository/      # ModelRepositoryImpl
│   │   ├── data/worker/          # ModelDownloadWorker (WorkManager CoroutineWorker)
│   │   ├── domain/model/         # LlmModel
│   │   ├── domain/repository/    # ModelRepository, DownloadProgress
│   │   ├── domain/usecase/       # GetModels, GetDownloaded, Download, CancelDownload, Delete
│   │   ├── presentation/mvi/     # State, Intent, Effect
│   │   ├── presentation/viewmodel/
│   │   ├── presentation/compose/ # ModelSelectionScreen
│   │   └── di/                   # ModelSelectionModule
│   └── chat/                     # Фича чата
│       ├── data/inference/       # MediaPipeLlmInference (обёртка над LlmInference + LlmInferenceSession)
│       ├── data/repository/      # ChatRepositoryImpl
│       ├── domain/model/         # ChatMessage, Sender
│       ├── domain/repository/    # ChatRepository
│       ├── domain/usecase/       # SendMessage, StopGeneration
│       ├── presentation/mvi/     # State, Intent, Effect
│       ├── presentation/viewmodel/ # ChatViewModel (@AssistedInject)
│       ├── presentation/compose/ # ChatScreen
│       └── di/                   # ChatModule
├── navigation/                   # Screen routes, NavGraph
└── ui/theme/                     # Muted Cyberpunk тема: Color, Theme, Type
```

## Ключевые решения

### DI (Dagger 2)
- `ModelSelectionViewModel` — через `@Inject` + multibinding в `ViewModelFactory`
- `ChatViewModel` — через `@AssistedInject` + `@AssistedFactory` (принимает modelPath и modelName)
- KSP вместо kapt (kapt несовместим с built-in Kotlin в AGP 9.x)

### MediaPipe LLM Inference API (v0.10.33)
- `LlmInference` создаётся с `LlmInferenceOptions` (modelPath, maxTokens, maxTopK)
- Для генерации создаётся `LlmInferenceSession` с `LlmInferenceSessionOptions` (temperature, topK, randomSeed)
- Streaming: `session.addQueryChunk(prompt)` → `session.generateResponseAsync(ProgressListener)` — listener передаётся прямо в метод
- Остановка генерации: `session.cancelGenerateResponseAsync()`
- Multi-turn: конкатенация истории в формате "User: ...\nAssistant: ...\n"
- `LlmInferenceSession` помечен deprecated в 0.10.33 — возможно Google готовит новый API

### HuggingFace API
- Два параллельных запроса: `filter=litert-lm` и `filter=mediapipe`, оба с `pipeline_tag=text-generation`
- `litert-lm` — новый тег Google для моделей LiteRT/MediaPipe (Gemma3 и новее)
- `mediapipe` — legacy тег (старые модели)
- Результаты мержатся и дедуплицируются по `id`, сортируются по downloads
- Детали модели: `GET api/models/{modelId}` — для получения файлов, если в list endpoint их нет
- Скачивание: `GET {modelId}/resolve/main/{filename}`
- Расширения файлов моделей: `.bin`, `.task`, `.tflite`, `.litertlm`
- Модели сохраняются в `context.filesDir/models/{modelId_safe}/`
- В карточках: author, pipeline_tag, tags, downloads, размер файла

### Загрузка моделей в фоне
- **WorkManager** с `CoroutineWorker` + `setForeground(ForegroundInfo(...))` — запускается как foreground service
- `ModelDownloadWorker` — самодостаточный, создаёт свой OkHttpClient (не зависит от Dagger)
- Прогресс через `setProgress(Data)`, наблюдение через `getWorkInfosForUniqueWorkFlow()`
- Отмена через `WorkManager.cancelUniqueWork()`
- Notification channel: `model_download`, importance LOW (без звука)
- Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`

### Тема
- Основная: Muted Cyberpunk Dark — фон #0C0C14, primary cyan #00BCD4, единый акцентный цвет
- Монохромная cyan-схема с вариациями opacity, без второго акцентного цвета
- Fallback: светлая тема с LightCyan #00838F

## gradle.properties

- `android.disallowKotlinSourceSets=false` — необходимо для KSP с AGP 9.x built-in Kotlin
