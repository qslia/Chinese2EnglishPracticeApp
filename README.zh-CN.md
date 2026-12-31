# TranslationPractice（翻译练习）

<img src="screenshots/icon-rounded-512.png" width="128" alt="翻译练习应用图标">

[English](README.md) | 简体中文

一个使用自己的句子对练习中译英的 Android 应用。

支持以 `中文|英文` 格式导入句子对（可在应用内导入，也可以在电脑浏览器中通过 Wi-Fi 导入），按日期练习，并通过可拖动的进度条查看当前进度。

## 界面速写

**手机界面 — 首页**

![首页界面手绘速写](screenshots/home-sketch.svg)

**网页界面 — 网页管理**

![网页管理界面手绘速写](screenshots/webpage-admin-sketch.svg)

## 下载与安装

- 从 [GitHub Releases](https://github.com/qslia/Chinese2EnglishPracticeApp/releases/latest) 下载最新的已签名 APK（例如 `TranslationPractice-v1.2.6.apk`）。
- 将 APK 复制到 Android 7.0 及以上版本的手机，按提示允许“安装未知来源应用”后直接安装，无需自行编译。
- 也可以通过 adb 覆盖安装：

  ```powershell
  adb install -r TranslationPractice-v1.2.6.apk
  ```

## 功能

- **手动导入**：粘贴文本或从 `.txt` 文件读取（UTF-8 编码）。
  - 每行一条，格式：`中文|英文`
  - 示例：`你好|Hello`
  - 保存前会严格校验格式。
- **导出备份**：在「导入文本」页面点击「导出为 TXT」，可把全部句子按 `中文|英文` 格式保存到自选的 `.txt` 文件。卸载应用会清空本地数据；重新安装后用「从文件读取」打开该文件并点击「导入」即可恢复。
- **赞赏**：点击右上角菜单（⋮）中的「赞赏」可打开作者的微信赞赏码。
- **本地存储**：导入的句子保存在 SQLite 中，并记录导入日期（`yyyy-MM-dd`）。
- **全局连续编号**：
  - 编号从 `1` 开始。
  - 每次新导入（无论文本输入还是文件导入）都接着当前最大编号往后排，跨日期也不重置。
  - 删除一条后，数据库和界面中剩余的句子都会重新编号为 `1..N`。
- **导入日历**：
  - 有导入记录的日期会用颜色圈出。
  - 点击日期可查看当天导入的全部句子及其编号。
  - 可逐条删除句子，删除前会弹出确认对话框（`确定要删除这条内容吗？`）。
  - 可从列表页面直接开始练习当天剩余的句子。
- **练习模式**（首页或指定日期）：
  - 句子占据屏幕大部分空间：顶栏精简为进度标题和右上角 ⋮ 菜单，标题下方是一条细进度条，底部为三个图标按钮。
  - 点击眼睛图标显示/隐藏英文答案。
  - 使用左右箭头按钮切换句子；长按箭头可连续切换。
  - 拖动细进度条可直接跳到任意一条。
  - 标题显示 `第 X / Y 条`（分子为句子的全局编号，分母为截至所练习日期的累计句子数）；按日期练习时标题前还会显示日期。
  - 显示英文答案后，该句会记录为今天已查看，今天不再出现在练习中，次日自动恢复；全部看完后会显示完成提示。
  - 当天有已查看的句子时，右上角菜单中会出现「复习今日已看」，可再次练习这些句子且不清除已查看状态；选择「返回今日练习」即可返回。
  - 重新打开应用时会继续显示上次查看的句子（首页与各日期练习分别记录位置）。
- **通过 Wi-Fi 进行网页管理**：
  - 点击顶栏右侧的 Wi-Fi 图标打开「网页管理」，点击「启动服务」后启动内置 HTTP 服务（NanoHTTPD），并显示带访问 token 的网址。
  - 在连接同一 Wi-Fi/热点的电脑浏览器中打开该网址，即可直接添加、编辑、删除手机 SQLite 数据库中的句子。
  - 添加格式与应用内导入相同，每行一条 `中文|英文`（每行只能包含一个 `|` 分隔符）。可一次粘贴多行批量添加；空行会被忽略，保存前会校验所有行。
  - 添加输入框为固定高度、可滚动的多行文本框；粘贴的多行会逐行校验，错误会带行号提示，全部合法后在一个事务中插入。
  - 已有句子可在列表中直接编辑（中文/英文）或删除，删除前浏览器会弹出确认框；编辑时保留原日期。
  - 列表可通过「编号：升序 / 编号：降序」按钮切换编号的升序或降序显示；导出 .txt 仍按编号升序排列。
  - 列表支持分页（每页 50 / 100 / 200 条），提供「首页 / 上一页 / 下一页 / 末页」按钮和「第 x–y 条，共 N 条」提示，句子很多时也能快速显示。
  - **导入 / 导出 `.txt`**：添加区域有「从 .txt 文件读取」按钮（读取 UTF-8 文本文件到输入框，再点击「添加」导入）；「导出为 .txt」会把全部句子按 `中文|英文` 格式下载为 `TranslationPractice-YYYY-MM-DD-HH-mm-ss.txt`。
  - 所有请求都必须携带网址中的 token；没有 token 或 token 错误的请求返回 `401`。
  - 服务运行在前台服务中并显示通知，因此应用退到后台后仍可访问；点击通知可打开管理页面并停止服务。
  - 修改规则与应用内一致：新句子接在最大编号之后，删除后剩余编号重新排列为 `1..N`；网页端修改后，已打开的应用界面会立即从 SQLite 刷新（返回界面时也会重新加载）。
- **字体大小**：点击 **⋮ → 字体大小** 可调整句子文字大小（24 / 28 / 32 / 40 / 48sp，默认 32sp），中文和英文同步生效；选择会保存并在下次启动时生效。
- **主题**：点击 **⋮ → 主题** 可在浅色（默认）、深色、Mori Soft、Mori Forest 之间切换；选择会保存并在下次启动时生效。默认浅色主题不再跟随系统深色模式。
- **首页使用说明**：没有内容时首页会显示使用指南；也可以随时点击 **⋮ → 使用说明** 再次查看。

## 界面

| 界面 | 用途 |
| --- | --- |
| `MainActivity` | 首页和练习界面（全部句子或按日期筛选）；精简顶栏显示进度标题、⋮ 菜单（导入文本 / 导入日历 / 复习今日已看 / 主题 / 赞赏 / 使用说明）和右侧的 Wi-Fi 图标（网页管理）；菜单项包含字体大小 |
| `ImportActivity` | 粘贴文本、从 `.txt` 文件导入，或把全部句子导出为 `.txt` |
| `CalendarActivity` | 显示有导入记录的月历 |
| `DateTranslationsActivity` | 查看、删除和练习某一天的句子 |
| `WebAdminActivity` | 启动/停止本地网页管理服务，并显示/复制访问地址 |

## 项目结构

```text
app/src/main/
├── java/com/example/translationpractice/
│   ├── MainActivity.kt              # 首页 / 练习界面
│   ├── ImportActivity.kt            # 导入文本/文件与导出为 .txt
│   ├── CalendarActivity.kt          # 导入日历
│   ├── DateTranslationsActivity.kt  # 某日句子列表与删除
│   ├── TranslationDbHelper.kt       # SQLite 表结构、查询、导入、删除与重新编号
│   ├── TranslationParser.kt         # 翻译数据模型、行解析与导出格式化
│   ├── DateFormats.kt               # 日期键、格式化与校验
│   ├── WebAdminServer.kt            # NanoHTTPD 服务：网页与 JSON API
│   ├── WebAdminServerManager.kt     # 服务生命周期、Wi-Fi IP、token、访问地址
│   ├── WebAdminService.kt           # 保持服务运行的前台服务
│   ├── WebAdminActivity.kt          # 启动/停止界面，显示网址和复制按钮
│   └── EdgeToEdgeUtils.kt           # Edge-to-edge 边距处理
├── assets/
│   └── web_admin.html               # 内置网页管理页面（HTML/CSS/JS）
└── res/
    ├── drawable/                    # 矢量图标与自适应图标图层（前景/背景/单色）
    ├── layout/                      # 界面、对话框与列表项布局
    ├── mipmap-*/                    # 旧版启动图标（Android 7.x）
    └── values/                      # 字符串（中文界面）与颜色
```

单元测试位于 `app/src/test/java/com/example/translationpractice/`（`TranslationParserTest`、`DateFormatsTest`、`ExampleUnitTest`）。

## 网页管理 API

内置服务绑定到手机的 Wi-Fi IPv4 地址，并在 `8090`–`8099` 中选择第一个可用端口。启动后应用会显示完整网址（包含 `?token=<token>`）；token 使用 `SecureRandom` 生成一次，并保存在应用私有的 `SharedPreferences` 中。

所有 `/api/*` 请求仍需携带 `?token=<token>`。在手机的网页管理界面中还可以设置账号和密码（快捷访问登录），保存后会显示不带 token 的快捷链接；浏览器打开不带 token 的 `/` 时会显示中英文登录页，登录成功后跳转到带 token 的地址。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/` | 携带有效 `?token=<token>` 时返回网页管理页面，否则返回登录页 |
| `GET` | `/login` | 登录页（`Accept-Language: zh*` 显示中文，否则英文） |
| `POST` | `/login` | 表单登录（`username`、`password`），成功后 `302` 跳转到 `/?token=<token>` |
| `GET` | `/api/translations` | 按 `id` 顺序返回全部句子的 JSON 数组；携带 `page`、`pageSize` 和/或 `sort=asc\|desc` 时返回分页对象 `{items,total,page,pageSize,totalPages,sort}` |
| `POST` | `/api/translations` | 添加一条 `{ "chinese", "english", "importDate" }`，或批量 `{ "entries": [{ "chinese", "english" }], "importDate" }` |
| `PUT` | `/api/translations/{id}` | 更新 `{ "chinese", "english", "importDate" }` |
| `DELETE` | `/api/translations/{id}` | 删除句子并重新编号剩余条目 |

`GET /api/translations` 返回的单条示例：

```json
{
  "id": 1,
  "chinese": "你好",
  "english": "Hello",
  "importDate": "2026-12-29"
}
```

行为与错误说明：

- `importDate` 必须是有效的 `yyyy-MM-dd` 日期；创建时留空默认使用今天。
- 批量添加会先校验每一条，然后在同一个 SQLite 事务中全部插入；批量响应会包含 `"count"`。
- `chinese` 和 `english` 不能包含换行或 `|`。
- 输入无效时返回 `400` 和 `{ "success": false, "error": "..." }`（例如 `第2行：英文不能为空`）。
- 编号不存在返回 `404`；`/api/*` 缺少 token 或 token 错误返回 JSON `401 { "success": false, "error": "Invalid token" }`；其他受保护路径返回纯文本 `401 Unauthorized`；未知路径返回 `404`。

## 技术栈

- Kotlin
- Android SDK `compileSdk` / `targetSdk` 37，`minSdk` 24
- SQLite（`SQLiteOpenHelper`）
- AppCompat + Material Components
- ConstraintLayout
- NanoHTTPD（内置本地网页服务）
- JUnit 单元测试

## 权限

| 权限 | 用途 |
| --- | --- |
| `INTERNET` | 提供本地网页管理页面和 API |
| `ACCESS_NETWORK_STATE` | 本地服务访问网络状态 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | 通过前台服务通知让网页管理服务在后台继续运行 |
| `POST_NOTIFICATIONS` | 显示前台服务通知（Android 13+） |

`WebAdminActivity` 和 `WebAdminService` 不对外导出，只能从应用内部启动。

## 数据库

数据库名：`translations.db`（版本 4）

表 `translations`：

| 列 | 类型 | 说明 |
| --- | --- | --- |
| `id` | INTEGER PRIMARY KEY | 连续的 `1..N` 编号 |
| `chinese` | TEXT NOT NULL | 中文句子 |
| `english` | TEXT NOT NULL | 英文句子 |
| `import_date` | TEXT | `yyyy-MM-dd`；已建索引 |
| `last_viewed_date` | TEXT | 最近一次查看英文答案的本地日期 `yyyy-MM-dd`，用于当天跳过已查看句子 |

迁移：

- 版本 2 移除了内置初始化句子，并删除旧版本中没有导入日期（`NULL`）的内置词条。
- 版本 3 重建表，把已有词条从 `1` 开始重新编号。
- 版本 4 新增 `last_viewed_date` 列。

删除操作在事务中完成。当编号是连续的 `1..N` 时，只把被删除编号之后的条目整体减 1；否则重建表并重新编号。

## 构建与运行

环境要求：Android Studio（或 Android SDK + JDK 11）以及已连接的设备/模拟器。

```powershell
# Windows
.\gradlew.bat testDebugUnitTest assembleDebug

# macOS / Linux
./gradlew testDebugUnitTest assembleDebug
```

调试版 APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

构建发布版：

```powershell
.\gradlew.bat assembleRelease
```

发布版 APK 输出路径：`app/build/outputs/apk/release/app-release.apk`。目前使用本地调试密钥签名，可直接安装并覆盖已有调试版本；如需上架应用商店，请替换为自己的发布密钥。

安装到已连接的设备：

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 使用说明

1. 打开应用，点击 **导入文本**。
2. 粘贴 `中文|英文` 格式的多行文本，或点击 **从文件读取** 选择 `.txt` 文本文件（UTF-8 编码）。
3. 点击 **导入**，内容会保存并记录为今天导入。
4. 点击 **导入日历**，选择带颜色的日期查看当天句子。
5. 可删除不需要的句子，或点击 **开始练习** 开始练习。
6. 如需在电脑上管理句子，点击顶栏右侧的 Wi-Fi 图标打开「网页管理」→ **启动服务**，然后在同一 Wi-Fi 下的电脑浏览器中打开显示的网址（需包含 token）：
   - 在添加框中粘贴一行或多行 `中文|英文`，点击 **添加**（日期固定显示为今天，新增句子记为今天）。
   - 或点击 **从 .txt 文件读取**，把 `.txt` 文件（UTF-8）内容读入添加框，再点击 **添加**。
   - 点击 **导出为 .txt** 可把全部句子按 `中文|英文` 格式下载为 `TranslationPractice-YYYY-MM-DD-HH-mm-ss.txt`。
   - 点击 **编辑** 可直接修改中文和英文，然后点击 **保存**（日期保持不变）。
   - 点击 **删除**，在浏览器确认框中确认。
   - 使用完毕后，在手机页面点击 **停止服务**（或点击通知打开该页面后停止）。
7. 如需备份全部句子（卸载应用会清空本地数据），在「导入文本」页面点击 **导出为 TXT**，选择保存位置即可得到 `.txt` 文件；重新安装后在同一页面点击 **从文件读取** 打开该文件，再点击 **导入** 即可恢复。

## 网页管理常见问题

- **页面打不开**：确认手机和电脑连接同一 Wi-Fi/热点，并且路由器未开启客户端隔离（AP 隔离）。
- **返回 `401`**：网址缺少 token 或 token 已过期/不正确；请从手机页面重新复制网址。
- **启动失败**：手机可能未连接 Wi-Fi/热点，或 `8090`–`8099` 端口全部被占用。
- **后台服务被停止**：部分手机厂商会激进清理后台应用；如有需要，请为本应用允许后台运行/关闭电池限制。
- **应用里看不到修改**：离开当前页面再返回，应用会在 `onResume` 时从 SQLite 重新加载。

## 支持作者

如果这个应用对你有帮助，欢迎通过微信赞赏作者：

<img src="screenshots/zanshangma.png" width="240" alt="微信赞赏码">

应用首页顶栏的「赞赏」中也可以打开赞赏码。

## 许可证

MIT — 见 [LICENSE](LICENSE)。
