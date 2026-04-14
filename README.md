# KittyChat

Kotlin Telegram bot backed by the OpenAI Responses API. It stores bot data in SQLite and supports English, Ukrainian, and Russian replies.

## Setup

Requires JDK 25.

Create a local `app.properties` in the project root:

```properties
open-ai-token=<your OpenAI API key>
telegram-token=<your Telegram bot token>
data-path=<absolute path to a writable data directory>
```

`app.properties` is already ignored by `.gitignore`.

## Run

Use `.\gradlew.bat run`.

If you run the app outside Gradle, pass `-Dprop=<absolute path to app.properties>`.

To start the bot for the first time - send `/start admin`

## Customize

- AI instruction: [src/main/resources/ai.md](src/main/resources/ai.md)
- Translations: [src/main/resources/lang](src/main/resources/lang)
- Regenerate language classes after translation changes: `.\gradlew.bat generateJsonLan`
