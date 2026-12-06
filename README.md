# Прогноз погоды

Android-приложение на Kotlin/XML с Material 3. Архитектура разделена на UI (`ui` и `MainActivity`), Domain (`domain/model`, `domain/repository`) и Data (`data/remote`, `data/local`, `data/repository`). Состояние экрана ведёт `WeatherViewModel` через `StateFlow`; сетевые операции выполняются Retrofit и Coroutines.

## Настройка API Ninjas

В корневом `local.properties` добавьте `API_NINJAS_KEY=ваш_ключ`. Gradle передаёт значение в `BuildConfig`; файл `local.properties` исключён из Git. Без ключа приложение собирается, а при поиске города показывает сообщение о настройке. Значение, включённое в APK, можно извлечь: такое хранение не является защитой секрета. Для публичного релиза нужен серверный посредник.

Координаты городов запрашиваются через API Ninjas City API, прогноз — через Open-Meteo Forecast API. Прогноз запрашивается с `timezone=auto`; время последнего успешного обновления отображается в часовом поясе города.

## Проверки

Из корня проекта:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat compileDebugAndroidTestKotlin
.\gradlew.bat connectedDebugAndroidTest
```

Русская и английская локализации выбираются системным языком Android. Переключатель в приложении сохраняет светлую или тёмную тему.
