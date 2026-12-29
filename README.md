# TranslationPractice

An Android app for practicing Chinese-to-English translation using your own sentence pairs.

Import sentence pairs in `中文|英文` format, practice them by date, and track your position with a draggable progress bar.

## Features

- **Manual import**: paste text or read from a file.
  - One sentence pair per line, format: `中文|英文`
  - Example: `你好|Hello`
  - Strict format validation before the import is saved.
- **Local storage**: imported entries are stored in SQLite with their import date (`yyyy-MM-dd`).
- **Global continuous numbering**:
  - IDs start at `1`.
  - New imports always continue after the last existing ID, across all dates and regardless of whether text input or file import is used.
  - Deleting an entry renumbers the remaining entries as `1..N` in both the database and the UI.
- **Import calendar**:
  - Dates with imported entries are circled in color.
  - Tap a date to see all sentences imported that day, each with its number.
  - Delete a sentence individually with a confirmation dialog (`确定要删除这条内容吗？`).
  - Start practicing that day's remaining sentences from the list screen.
- **Practice mode** (home or a specific date):
  - Show/hide the English answer.
  - Navigate with 上一条 / 下一条; press and hold to auto-repeat.
  - Drag the progress bar to jump directly to any entry.
  - Progress label shows `第 X / Y 条`.
- **Home guide**: when there is no content, the home screen displays usage instructions; the same guide is available anytime via the 使用说明 link in the header.

## Screens

| Screen | Purpose |
| --- | --- |
| `MainActivity` | Home and practice screen (all entries or filtered by date) |
| `ImportActivity` | Paste text or pick a file to import |
| `CalendarActivity` | Month calendar showing dates with imports |
| `DateTranslationsActivity` | List, delete, and practice entries for a selected date |

## Project Structure

```text
app/src/main/
├── java/com/example/translationpractice/
│   ├── MainActivity.kt              # Home / practice screen
│   ├── ImportActivity.kt            # Import text or file
│   ├── CalendarActivity.kt          # Import calendar
│   ├── DateTranslationsActivity.kt  # Date entry list and deletion
│   ├── TranslationDbHelper.kt       # SQLite schema, queries, import, delete/renumber
│   ├── TranslationParser.kt         # Translation model and line parser
│   ├── DateFormats.kt               # Date keys and formatting helpers
│   └── EdgeToEdgeUtils.kt           # Edge-to-edge inset handling
└── res/
    ├── layout/                      # Screen and list item layouts
    └── values/                      # Strings (Chinese UI) and colors
```

## Tech Stack

- Kotlin
- Android SDK `compileSdk` / `targetSdk` 37, `minSdk` 24
- SQLite via `SQLiteOpenHelper`
- AppCompat + Material Components
- ConstraintLayout
- JUnit for unit tests

## Database

Database name: `translations.db` (version 3)

Table `translations`:

| Column | Type | Notes |
| --- | --- | --- |
| `id` | INTEGER PRIMARY KEY | Continuous `1..N` numbering |
| `chinese` | TEXT NOT NULL | Chinese sentence |
| `english` | TEXT NOT NULL | English sentence |
| `import_date` | TEXT | `yyyy-MM-dd`; indexed |

Migrations:

- Version 2 removed the built-in seed entries and deletes legacy rows with a `NULL` import date.
- Version 3 recreates the table to renumber existing entries from `1`.

Deleting an entry runs in a transaction. When IDs are contiguous `1..N`, only the rows after the deleted ID are shifted down by one; otherwise the table is rebuilt and renumbered.

## Build and Run

Requirements: Android Studio (or Android SDK + JDK 11) and a connected device/emulator.

```powershell
# Windows
.\gradlew.bat testDebugUnitTest assembleDebug

# macOS / Linux
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected device:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Usage

1. Open the app and tap **导入文本**.
2. Paste lines in `中文|英文` format or tap **从文件读取** to select a text file.
3. Tap **导入** to save the entries with today's date.
4. Tap **导入日历** and select a circled date to view that day's sentences.
5. Delete unwanted sentences or tap **开始练习** to practice them.

## License

MIT — see [LICENSE](LICENSE).
