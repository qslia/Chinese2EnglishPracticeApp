# TranslationPractice

<img src="screenshots/icon-rounded-512.png" width="128" alt="TranslationPractice app icon">

English | [简体中文](README.zh-CN.md)

An Android app for practicing Chinese-to-English translation using your own sentence pairs.

Import sentence pairs in `中文|英文` format (in the app or from a browser on your computer over Wi-Fi), practice them by date, and track your position with a draggable progress bar.

## UI Sketches

**Phone UI — Home**

![Hand-drawn sketch of the home screen](screenshots/home-sketch.svg)

**Webpage UI — Web admin**

![Hand-drawn sketch of the web admin page](screenshots/webpage-admin-sketch.svg)

## Download and Install

- Download the latest signed APK from [GitHub Releases](https://github.com/qslia/Chinese2EnglishPracticeApp/releases/latest) (for example `TranslationPractice-v1.2.6.apk`).
- Copy the APK to an Android 7.0+ phone, allow installation from unknown sources when prompted, and install it — no build tools are needed.
- Or install over USB with adb:

  ```powershell
  adb install -r TranslationPractice-v1.2.6.apk
  ```

## Features

- **Manual import**: paste text or read from a `.txt` file (UTF-8).
  - One sentence pair per line, format: `中文|英文`
  - Example: `你好|Hello`
  - Strict format validation before the import is saved.
- **Export / backup**: in 导入文本 tap **导出为 TXT** to save all sentences as `中文|英文` lines to a `.txt` file of your choice. Uninstalling clears local data; reinstall and use 从文件读取 + 导入 on the saved file to restore everything.
- **Donate**: tap **⋮** in the top-right corner and choose **赞赏** to show the author's WeChat 赞赏码.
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
  - The sentence fills most of the screen: a slim top bar shows the progress in its title plus a ⋮ overflow menu, a thin progress bar sits right under it, and the bottom row has three icon buttons.
  - Show/hide the English answer with the eye icon.
  - Navigate with the left/right arrow buttons; press and hold to auto-repeat.
  - Drag the thin progress bar to jump directly to any entry.
  - The title shows `第 X / Y 条` using the sentence's global number and the cumulative count up to the practiced date; date practice also shows the date in front.
  - Revealing the English answer marks the sentence as viewed today; viewed sentences are skipped in practice until the next local day, and a completion message appears when all are done.
  - When sentences have been viewed today, **复习今日已看** appears in the ⋮ menu and lets you practice them again without clearing the viewed state; choose **返回今日练习** to go back.
  - Reopening the app resumes the last visited sentence (the home list and each date's practice list keep separate positions).
- **Web admin over Wi-Fi**:
  - Tap the Wi-Fi icon at the top right to open **网页管理**, then tap **启动服务** to start an embedded HTTP server (NanoHTTPD) and show the URL with an access token.
  - Open the URL in a browser on a computer connected to the same Wi-Fi/hotspot to add, edit, and delete sentences directly in the phone's SQLite database.
  - Adding uses the same `中文|英文` format as in-app import (one `|` separator per line). Paste multiple lines to add them as a batch; blank lines are ignored and all lines are validated before saving.
  - The add box is a multi-line text area with fixed height and scrolling; pasted lines are validated with line-numbered errors and inserted in one transaction.
  - Existing rows can be edited inline (中文/英文) or deleted after a browser confirmation dialog; editing keeps the original date.
  - The list can be sorted by 编号 in ascending or descending order using the 编号：升序 / 编号：降序 toggle; TXT export stays in ascending ID order.
  - The list is paginated (50 / 100 / 200 rows per page) with 首页 / 上一页 / 下一页 / 末页 controls and a `第 x–y 条，共 N 条` summary, so large collections stay fast.
  - **Import / export `.txt`**: the add box has a 从 .txt 文件读取 button (UTF-8 text file loaded into the box, then 添加 imports it), and 导出为 .txt downloads all sentences as `中文|英文` lines (`TranslationPractice-YYYY-MM-DD-HH-mm-ss.txt`).
  - All requests require the token from the URL; requests without a valid token receive `401`.
  - Runs in a foreground service with a notification, so it keeps working when the app is in the background. Tap the notification to open the control screen and stop it there.
  - Changes use the same rules as the app: new entries append after the last ID, deletes renumber remaining entries `1..N`, and open app screens refresh from SQLite immediately after web admin changes (returning to a screen also reloads it).
- **Font size**: tap **⋮ → 字体大小** to choose the sentence text size (24 / 28 / 32 / 40 / 48sp, default 32sp) for both Chinese and English; the choice is saved across launches.
- **Themes**: tap **⋮ → 主题** to switch between Light (default), Dark, Mori Soft, and Mori Forest; the choice is saved across launches. The default Light theme no longer follows the system dark-mode setting.
- **Home guide**: when there is no content, the home screen displays usage instructions; the same guide is available anytime via **⋮ → 使用说明**.

## Screens

| Screen | Purpose |
| --- | --- |
| `MainActivity` | Home and practice screen (all entries or filtered by date); slim top bar with progress title, ⋮ menu (导入文本 / 导入日历 / 复习今日已看 / 主题 / 赞赏 / 使用说明) and a Wi-Fi icon on the right (网页管理); menu items include 字体大小 |
| `ImportActivity` | Paste text, import from a `.txt` file, or export all sentences to `.txt` |
| `CalendarActivity` | Month calendar showing dates with imports |
| `DateTranslationsActivity` | List, delete, and practice entries for a selected date |
| `WebAdminActivity` | Start/stop the local web admin server and show/copy its URL |

## Project Structure

```text
app/src/main/
├── java/com/example/translationpractice/
│   ├── MainActivity.kt              # Home / practice screen
│   ├── ImportActivity.kt            # Import text/file and export to .txt
│   ├── CalendarActivity.kt          # Import calendar
│   ├── DateTranslationsActivity.kt  # Date entry list and deletion
│   ├── TranslationDbHelper.kt       # SQLite schema, queries, import, delete/renumber
│   ├── TranslationParser.kt         # Translation model, line parser and export formatter
│   ├── DateFormats.kt               # Date keys, formatting and validation
│   ├── WebAdminServer.kt            # NanoHTTPD server: web page + JSON API
│   ├── WebAdminServerManager.kt     # Server lifecycle, Wi-Fi IP, token, URL
│   ├── WebAdminService.kt           # Foreground service keeping server alive
│   ├── WebAdminActivity.kt          # Start/stop screen with URL and copy button
│   └── EdgeToEdgeUtils.kt           # Edge-to-edge inset handling
├── assets/
│   └── web_admin.html               # Embedded web admin page (HTML/CSS/JS)
└── res/
    ├── drawable/                    # Vector icons and adaptive icon layers (foreground/background/monochrome)
    ├── layout/                      # Screen, dialog and list item layouts
    ├── mipmap-*/                    # Legacy launcher icons (Android 7.x)
    └── values/                      # Strings (Chinese UI) and colors
```

Unit tests live in `app/src/test/java/com/example/translationpractice/` (`TranslationParserTest`, `DateFormatsTest`, `ExampleUnitTest`).

## Web Admin API

The embedded server binds to the phone's Wi-Fi IPv4 address on the first free port from `8090` to `8099`. The full URL (including `?token=<token>`) is shown in the app after starting the service; the token is generated once with `SecureRandom` and stored in the app's private `SharedPreferences`.

All `/api/*` requests require `?token=<token>`. On the phone's Web Admin screen you can also save a username and password ("Easy link login"); the token-free easy link (base URL only) is then shown, and opening `/` without a token serves a bilingual login page that redirects to the tokenized URL after a successful `POST /login`.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/` | Web admin page when `?token=<token>` is valid; otherwise the login page |
| `GET` | `/login` | Login page (also accepts `Accept-Language: zh*` for Chinese) |
| `POST` | `/login` | Form login with `username` and `password`; redirects `302` to `/?token=<token>` on success |
| `GET` | `/api/translations` | List all entries as a JSON array, ordered by `id`; with `page`, `pageSize`, and/or `sort=asc\|desc` returns a paged object `{items,total,page,pageSize,totalPages,sort}` |
| `POST` | `/api/translations` | Add one `{ "chinese", "english", "importDate" }` or a batch `{ "entries": [{ "chinese", "english" }], "importDate" }` |
| `PUT` | `/api/translations/{id}` | Update `{ "chinese", "english", "importDate" }` |
| `DELETE` | `/api/translations/{id}` | Delete entry and renumber remaining IDs |

Example entry returned by `GET /api/translations`:

```json
{
  "id": 1,
  "chinese": "你好",
  "english": "Hello",
  "importDate": "2026-12-29"
}
```

Behavior and errors:

- `importDate` must be a valid `yyyy-MM-dd` date and defaults to today when empty on create.
- Batch adds validate every entry first and insert all entries in one SQLite transaction; a batch response includes `"count"`.
- `chinese` and `english` cannot contain newlines or `|`.
- Invalid input returns `400` with `{ "success": false, "error": "..." }` (for example `第2行：英文不能为空`).
- Missing IDs return `404`; missing or wrong token on `/api/*` returns JSON `401 { "success": false, "error": "Invalid token" }`; other protected paths return plain-text `401 Unauthorized`; unknown routes return `404`.

## Tech Stack

- Kotlin
- Android SDK `compileSdk` / `targetSdk` 37, `minSdk` 24
- SQLite via `SQLiteOpenHelper`
- AppCompat + Material Components
- ConstraintLayout
- NanoHTTPD (embedded local web server)
- JUnit for unit tests

## Permissions

| Permission | Purpose |
| --- | --- |
| `INTERNET` | Serve the local web admin page and API |
| `ACCESS_NETWORK_STATE` | Network state access for the local server |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the web admin server running in the background with a notification |
| `POST_NOTIFICATIONS` | Show the foreground service notification (Android 13+) |

`WebAdminActivity` and `WebAdminService` are not exported; they are only started from within the app.

## Database

Database name: `translations.db` (version 4)

Table `translations`:

| Column | Type | Notes |
| --- | --- | --- |
| `id` | INTEGER PRIMARY KEY | Continuous `1..N` numbering |
| `chinese` | TEXT NOT NULL | Chinese sentence |
| `english` | TEXT NOT NULL | English sentence |
| `import_date` | TEXT | `yyyy-MM-dd`; indexed |
| `last_viewed_date` | TEXT | Local `yyyy-MM-dd` of the last revealed answer for today-only skipping |

Migrations:

- Version 2 removed the built-in seed entries and deletes legacy rows with a `NULL` import date.
- Version 3 recreates the table to renumber existing entries from `1`.
- Version 4 adds `last_viewed_date`.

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

Release build:

```powershell
.\gradlew.bat assembleRelease
```

Release APK output: `app/build/outputs/apk/release/app-release.apk`. It is currently signed with the local debug key so it can be installed directly and can update existing debug installs; replace the signing config with your own release keystore before publishing on an app store.

Install on a connected device:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Usage

1. Open the app and tap **导入文本**.
2. Paste lines in `中文|英文` format or tap **从文件读取** to select a `.txt` text file (UTF-8).
3. Tap **导入** to save the entries with today's date.
4. Tap **导入日历** and select a circled date to view that day's sentences.
5. Delete unwanted sentences or tap **开始练习** to practice them.
6. To manage entries from a computer, tap the Wi-Fi icon at the top right to open **网页管理** → **启动服务**, then open the shown URL (including the token) in a browser on the same Wi-Fi network:
   - Paste one or more `中文|英文` lines into the add box and tap **添加** (the date is fixed to today; new sentences are saved with today's date).
   - Or tap **从 .txt 文件读取** to load a `.txt` file (UTF-8) into the add box, then tap **添加**.
   - Tap **导出为 .txt** to download all sentences as `中文|英文` lines (`TranslationPractice-YYYY-MM-DD-HH-mm-ss.txt`).
   - Use **编辑** to change Chinese and English inline, then **保存** (the original date is kept).
   - Use **删除** and confirm in the browser dialog.
   - Tap **停止服务** on the phone screen (or tap the notification to open that screen) when finished.
7. To back up all sentences (uninstalling clears local data), tap **导出为 TXT** on the 导入文本 screen and pick where to save the `.txt` file. After reinstalling, tap **从文件读取** on the same screen, open the file, then tap **导入** to restore.

## Web Admin Troubleshooting

- **Page does not open**: make sure the phone and computer are on the same Wi-Fi/hotspot and the router does not enable client isolation (AP isolation).
- **`401` response**: the URL is missing the token or has an outdated token; copy the URL again from the phone screen.
- **Start fails**: the phone may not be connected to Wi-Fi/hotspot, or ports `8090`–`8099` may all be occupied.
- **Service stops in the background**: some phone manufacturers aggressively kill background apps; allow background activity/battery for this app if needed.
- **Changes not visible in the app**: leave and return to the app screen; it reloads entries from SQLite on resume.

## Support

If this app helps you, you can buy the author a coffee via WeChat:

<img src="screenshots/zanshangma.png" width="240" alt="WeChat 赞赏码">

The same QR code is available in the app via **赞赏** in the header.

## License

MIT — see [LICENSE](LICENSE).
