package com.example.translationpractice

import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.security.MessageDigest

/**
 * 本地网页管理服务：提供网页和 JSON 接口，用于查看、添加、编辑、删除句子。
 * 所有请求都必须携带启动时生成并写入 URL 的 token。
 */
class WebAdminServer(
    hostname: String,
    port: Int,
    private val dbHelper: TranslationDbHelper,
    private val token: String,
    private val htmlPage: String,
    private val onDataChanged: () -> Unit,
) : NanoHTTPD(hostname, port) {

    @Volatile
    var easyCredentialsProvider: () -> Pair<String, String>? = { null }

    private val dbLock = Any()

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method
        return try {
            when {
                method == Method.GET && (uri == "/" || uri == "/index.html") -> {
                    if (isTokenValid(session)) {
                        adminPageResponse()
                    } else {
                        serveLoginPage(session, error = null)
                    }
                }
                method == Method.GET && uri == "/login" -> {
                    serveLoginPage(session, error = null)
                }
                method == Method.POST && uri == "/login" -> handleLogin(session)
                uri.startsWith("/api/") -> {
                    if (!isTokenValid(session)) {
                        jsonError(Response.Status.UNAUTHORIZED, "Invalid token")
                    } else {
                        handleApi(session, uri)
                    }
                }
                !isTokenValid(session) -> {
                    newFixedLengthResponse(
                        Response.Status.UNAUTHORIZED,
                        MIME_PLAINTEXT,
                        "Unauthorized",
                    )
                }
                else -> jsonError(Response.Status.NOT_FOUND, "接口不存在")
            }
        } catch (e: ApiException) {
            jsonError(e.status, e.message ?: "请求失败")
        } catch (e: Exception) {
            jsonError(Response.Status.INTERNAL_ERROR, "服务器内部错误：${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun closeDatabase() {
        synchronized(dbLock) {
            dbHelper.close()
        }
    }

    private fun adminPageResponse(): Response {
        val themedHtml = htmlPage.replace(WebTheme.PLACEHOLDER, WebTheme.css())
        val response = newFixedLengthResponse(
            Response.Status.OK,
            HTML_MIME,
            themedHtml,
        )
        response.addHeader("Cache-Control", "no-store")
        return response
    }

    private fun handleApi(session: IHTTPSession, uri: String): Response =
        when {
            session.method == Method.GET && uri == "/api/translations" -> handleList(session)
            session.method == Method.POST && uri == "/api/translations" -> handleCreate(session)
            session.method == Method.PUT && TRANSLATION_ITEM_PATH.matches(uri) ->
                handleUpdate(session, parseId(uri))
            session.method == Method.DELETE && TRANSLATION_ITEM_PATH.matches(uri) ->
                handleDelete(parseId(uri))
            else -> jsonError(Response.Status.NOT_FOUND, "接口不存在")
        }

    private fun isTokenValid(session: IHTTPSession): Boolean {
        val provided = session.parameters["token"]?.firstOrNull() ?: return false
        return MessageDigest.isEqual(
            provided.toByteArray(Charsets.UTF_8),
            token.toByteArray(Charsets.UTF_8),
        )
    }

    private fun isChineseRequest(session: IHTTPSession): Boolean {
        val acceptLanguage = session.headers["accept-language"]?.trim().orEmpty()
        return acceptLanguage.startsWith("zh", ignoreCase = true)
    }

    private fun serveLoginPage(session: IHTTPSession, error: String?): Response {
        val chinese = isChineseRequest(session)
        val configured = easyCredentialsProvider() != null
        return loginPageResponse(chinese, configured, error)
    }

    private fun loginPageResponse(chinese: Boolean, configured: Boolean, error: String?): Response {
        val response = newFixedLengthResponse(
            Response.Status.OK,
            HTML_MIME,
            loginPageHtml(chinese, configured, error),
        )
        response.addHeader("Cache-Control", "no-store")
        response.addHeader("X-Frame-Options", "DENY")
        return response
    }

    private fun handleLogin(session: IHTTPSession): Response {
        val chinese = isChineseRequest(session)
        val credentials = easyCredentialsProvider()
        if (credentials == null) {
            return loginPageResponse(chinese, configured = false, error = null)
        }

        val contentLength = session.headers["content-length"]?.toLongOrNull() ?: 0L
        if (contentLength > MAX_BODY_BYTES) {
            return loginPageResponse(chinese, configured = true, error = invalidRequestMessage(chinese))
        }
        val parsed = try {
            session.parseBody(HashMap<String, String>())
            true
        } catch (e: Exception) {
            false
        }
        if (!parsed) {
            return loginPageResponse(chinese, configured = true, error = invalidRequestMessage(chinese))
        }

        val username = session.parameters["username"]?.firstOrNull()
        val password = session.parameters["password"]?.firstOrNull()
        if (username == null || password == null) {
            return loginPageResponse(chinese, configured = true, error = invalidRequestMessage(chinese))
        }

        val usernameMatches = MessageDigest.isEqual(
            username.toByteArray(Charsets.UTF_8),
            credentials.first.toByteArray(Charsets.UTF_8),
        )
        val passwordMatches = MessageDigest.isEqual(
            password.toByteArray(Charsets.UTF_8),
            credentials.second.toByteArray(Charsets.UTF_8),
        )
        if (!usernameMatches || !passwordMatches) {
            return loginPageResponse(
                chinese,
                configured = true,
                error = incorrectCredentialsMessage(chinese),
            )
        }

        val response = newFixedLengthResponse(Response.Status.FOUND, HTML_MIME, "")
        response.addHeader("Location", "/?token=$token")
        response.addHeader("Cache-Control", "no-store")
        response.addHeader("X-Frame-Options", "DENY")
        return response
    }

    private fun invalidRequestMessage(chinese: Boolean): String =
        if (chinese) "请求无效" else "Invalid request"

    private fun incorrectCredentialsMessage(chinese: Boolean): String =
        if (chinese) "账号或密码错误" else "Incorrect account or password"

    private fun escapeHtml(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun loginPageHtml(chinese: Boolean, configured: Boolean, error: String?): String {
        val lang = if (chinese) "zh-CN" else "en"
        val title = if (chinese) "翻译练习 · 登录" else "TranslationPractice · Login"
        val notEnabledMessage = if (chinese) {
            "尚未启用快捷访问。请先在手机的网页管理中设置账号和密码。"
        } else {
            "Easy access is not enabled. Set an account and password in Web Admin on the phone first."
        }
        val usernameLabel = if (chinese) "账号" else "Username"
        val passwordLabel = if (chinese) "密码" else "Password"
        val submitLabel = if (chinese) "登录" else "Login"
        val themeLabel = if (chinese) "主题" else "Theme"
        val themeOptions = if (chinese) {
            listOf(
                "light" to "浅色（默认）",
                "dark" to "深色",
                "mori_soft" to "Mori Soft",
                "mori_forest" to "Mori Forest",
            )
        } else {
            listOf(
                "light" to "Light (default)",
                "dark" to "Dark",
                "mori_soft" to "Mori Soft",
                "mori_forest" to "Mori Forest",
            )
        }
        val themeOptionsHtml = themeOptions.joinToString("\n") { (value, label) ->
            """<option value="$value">$label</option>"""
        }
        val errorHtml = if (error.isNullOrEmpty()) {
            ""
        } else {
            """<p class="error" role="alert">${escapeHtml(error)}</p>"""
        }
        val content = if (configured) {
            """
<form method="post" action="/login" autocomplete="on">
    <label for="username">$usernameLabel</label>
    <input id="username" name="username" type="text" autocomplete="username" autocapitalize="off" spellcheck="false" required>
    <label for="password">$passwordLabel</label>
    <input id="password" name="password" type="password" autocomplete="current-password" required>
    <button type="submit">$submitLabel</button>
</form>
            """.trimIndent()
        } else {
            """<p class="notice">$notEnabledMessage</p>"""
        }
        val themeCss = WebTheme.css()
        return """
<!DOCTYPE html>
<html lang="$lang">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>$title</title>
<style>
$themeCss
    * { box-sizing: border-box; }
    body {
        margin: 0;
        min-height: 100vh;
        display: flex;
        align-items: center;
        justify-content: center;
        padding: 24px 16px;
        background: var(--bg);
        color: var(--text);
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC",
            "Microsoft YaHei", sans-serif;
    }
    .card {
        width: 100%;
        max-width: 380px;
        padding: 28px 24px;
        background: var(--surface);
        border: 1px solid var(--border);
        border-radius: 12px;
        box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
    }
    .theme-picker {
        display: flex;
        align-items: center;
        justify-content: flex-end;
        gap: 6px;
        margin-bottom: 12px;
        color: var(--muted);
        font-size: 13px;
    }
    .theme-picker select {
        height: 34px;
        padding: 0 8px;
        border: 1px solid var(--border);
        border-radius: 8px;
        background: var(--surface);
        color: var(--text);
        font-size: 13px;
    }
    h1 {
        margin: 0 0 20px;
        font-size: 22px;
    }
    label {
        display: block;
        margin: 12px 0 6px;
        color: var(--muted);
        font-size: 14px;
    }
    input {
        width: 100%;
        height: 42px;
        padding: 0 10px;
        border: 1px solid var(--border);
        border-radius: 8px;
        font-size: 15px;
        color: var(--text);
        background: var(--surface);
    }
    input:focus {
        outline: 2px solid var(--primary-soft);
        border-color: var(--primary);
    }
    button {
        width: 100%;
        height: 42px;
        margin-top: 20px;
        border: 1px solid var(--primary);
        border-radius: 8px;
        background: var(--primary);
        color: var(--on-primary);
        font-size: 15px;
        cursor: pointer;
    }
    button:hover { background: var(--primary-dark); }
    .notice {
        margin: 0;
        color: var(--muted);
        font-size: 15px;
        line-height: 1.6;
    }
    .error {
        margin: 0 0 12px;
        padding: 10px 12px;
        border-radius: 8px;
        background: var(--danger-bg);
        color: var(--danger);
        font-size: 14px;
    }
</style>
<script>
(function () {
    try {
        var saved = window.localStorage.getItem('translation_practice_web_theme');
        if (['light', 'dark', 'mori_soft', 'mori_forest'].indexOf(saved) >= 0) {
            document.documentElement.setAttribute('data-theme', saved);
        }
    } catch (e) {
        // 本地存储不可用时使用默认浅色主题。
    }
})();
</script>
</head>
<body>
<div class="card">
<div class="theme-picker">
<span>$themeLabel</span>
<select id="themeSelect" aria-label="$themeLabel">
$themeOptionsHtml
</select>
</div>
<h1>$title</h1>
$errorHtml
$content
</div>
<script>
(function () {
    var select = document.getElementById('themeSelect');
    var allowed = ['light', 'dark', 'mori_soft', 'mori_forest'];
    function apply(theme) {
        var selected = allowed.indexOf(theme) >= 0 ? theme : 'light';
        document.documentElement.setAttribute('data-theme', selected);
        select.value = selected;
    }
    var saved = null;
    try {
        saved = window.localStorage.getItem('translation_practice_web_theme');
    } catch (e) {
        saved = null;
    }
    apply(saved || 'light');
    select.addEventListener('change', function () {
        apply(select.value);
        try {
            window.localStorage.setItem('translation_practice_web_theme', select.value);
        } catch (e) {
            // 本地存储不可用时仅在当前页面切换主题。
        }
    });
})();
</script>
</body>
</html>
        """.trimIndent()
    }

    private fun handleList(session: IHTTPSession): Response {
        val params = session.parameters
        val isPaged = params.containsKey("page") ||
            params.containsKey("pageSize") ||
            params.containsKey("sort")
        if (!isPaged) {
            val entries = synchronized(dbLock) { dbHelper.getAllTranslations() }
            val array = JSONArray()
            entries.forEach { array.put(it.toJson()) }
            return jsonArrayResponse(array)
        }

        val requestedPage = parsePositiveInt(params["page"]?.firstOrNull(), default = 1, name = "page")
        val pageSize = parsePositiveInt(
            params["pageSize"]?.firstOrNull(),
            default = DEFAULT_PAGE_SIZE,
            name = "pageSize",
        ).coerceAtMost(MAX_PAGE_SIZE)
        val sort = params["sort"]?.firstOrNull()?.lowercase() ?: "asc"
        if (sort != "asc" && sort != "desc") {
            throw ApiException(Response.Status.BAD_REQUEST, "sort 参数应为 asc 或 desc")
        }
        val descending = sort == "desc"

        val (entries, total, page, totalPages) = synchronized(dbLock) {
            val totalCount = dbHelper.getTranslationCount()
            val pages = if (totalCount == 0) 0 else (totalCount + pageSize - 1) / pageSize
            val safePage = if (pages == 0) 1 else requestedPage.coerceIn(1, pages)
            val offset = (safePage - 1) * pageSize
            PagedResult(
                entries = dbHelper.getTranslationsPage(pageSize, offset, descending),
                total = totalCount,
                page = safePage,
                totalPages = pages,
            )
        }
        val array = JSONArray()
        entries.forEach { array.put(it.toJson()) }
        val body = JSONObject()
            .put("items", array)
            .put("total", total)
            .put("page", page)
            .put("pageSize", pageSize)
            .put("totalPages", totalPages)
            .put("sort", sort)
        val response = newFixedLengthResponse(Response.Status.OK, JSON_MIME, body.toString())
        response.addHeader("Cache-Control", "no-store")
        return response
    }

    private fun parsePositiveInt(raw: String?, default: Int, name: String): Int {
        if (raw.isNullOrBlank()) {
            return default
        }
        val value = raw.toIntOrNull()
            ?: throw ApiException(Response.Status.BAD_REQUEST, "$name 参数无效")
        if (value < 1) {
            throw ApiException(Response.Status.BAD_REQUEST, "$name 参数必须大于 0")
        }
        return value
    }

    private fun jsonArrayResponse(array: JSONArray): Response {
        val response = newFixedLengthResponse(Response.Status.OK, JSON_MIME, array.toString())
        response.addHeader("Cache-Control", "no-store")
        return response
    }

    private data class PagedResult(
        val entries: List<Translation>,
        val total: Int,
        val page: Int,
        val totalPages: Int,
    )

    private fun handleCreate(session: IHTTPSession): Response {
        val json = parseJsonBody(session)
        if (json.has("entries") && !json.isNull("entries")) {
            return handleBatchCreate(json)
        }
        val input = parseInput(json)
        val created = synchronized(dbLock) {
            dbHelper.insertImported(
                listOf(Translation(input.chinese, input.english)),
                input.importDate,
            )
            dbHelper.getAllTranslations().maxByOrNull { it.id }
        }
        onDataChanged()
        val body = JSONObject()
            .put("success", true)
            .put("entry", created?.toJson() ?: JSONObject.NULL)
        return jsonResponse(Response.Status.OK, body)
    }

    private fun handleBatchCreate(json: JSONObject): Response {
        val array = json.optJSONArray("entries")
            ?: throw ApiException(Response.Status.BAD_REQUEST, "entries 格式错误")
        if (array.length() == 0) {
            throw ApiException(Response.Status.BAD_REQUEST, "没有要添加的句子")
        }
        val rawDate = json.stringOrEmpty("importDate").trim()
        val importDate = if (rawDate.isEmpty()) DateFormats.today() else rawDate
        if (!DateFormats.isValidDate(importDate)) {
            throw ApiException(Response.Status.BAD_REQUEST, "日期格式应为 yyyy-MM-dd")
        }
        val entries = mutableListOf<Translation>()
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index)
                ?: throw ApiException(Response.Status.BAD_REQUEST, "第${index + 1}行：格式错误")
            val chinese = item.stringOrEmpty("chinese").trim()
            val english = item.stringOrEmpty("english").trim()
            validateContent(chinese, english, "第${index + 1}行：")
            entries += Translation(chinese, english)
        }
        val inserted = synchronized(dbLock) {
            dbHelper.insertImported(entries, importDate)
        }
        onDataChanged()
        return jsonResponse(
            Response.Status.OK,
            JSONObject().put("success", true).put("count", inserted),
        )
    }

    private fun handleUpdate(session: IHTTPSession, id: Long): Response {
        val input = parseInput(parseJsonBody(session))
        val updated = synchronized(dbLock) {
            dbHelper.updateTranslation(id, input.chinese, input.english, input.importDate)
        }
        if (!updated) {
            throw ApiException(Response.Status.NOT_FOUND, "未找到该句子")
        }
        onDataChanged()
        val entry = Translation(
            chinese = input.chinese,
            english = input.english,
            id = id,
            importDate = input.importDate,
        )
        return jsonResponse(
            Response.Status.OK,
            JSONObject().put("success", true).put("entry", entry.toJson()),
        )
    }

    private fun handleDelete(id: Long): Response {
        val deleted = synchronized(dbLock) {
            dbHelper.deleteTranslationAndRenumber(id)
        }
        if (!deleted) {
            throw ApiException(Response.Status.NOT_FOUND, "未找到该句子")
        }
        onDataChanged()
        return jsonResponse(Response.Status.OK, JSONObject().put("success", true))
    }

    private fun parseId(uri: String): Long =
        uri.substringAfterLast('/').toLongOrNull()
            ?: throw ApiException(Response.Status.BAD_REQUEST, "无效的编号")

    private fun parseJsonBody(session: IHTTPSession): JSONObject {
        val body = readBody(session)
        if (body.isBlank()) {
            throw ApiException(Response.Status.BAD_REQUEST, "请求内容不能为空")
        }
        return try {
            JSONObject(body)
        } catch (e: JSONException) {
            throw ApiException(Response.Status.BAD_REQUEST, "请求内容不是有效的 JSON")
        }
    }

    private fun parseInput(json: JSONObject): Input {
        val chinese = json.stringOrEmpty("chinese").trim()
        val english = json.stringOrEmpty("english").trim()
        validateContent(chinese, english, "")
        val rawDate = json.stringOrEmpty("importDate").trim()
        val importDate = if (rawDate.isEmpty()) DateFormats.today() else rawDate
        if (!DateFormats.isValidDate(importDate)) {
            throw ApiException(Response.Status.BAD_REQUEST, "日期格式应为 yyyy-MM-dd")
        }
        return Input(chinese, english, importDate)
    }

    private fun validateContent(chinese: String, english: String, prefix: String) {
        when {
            chinese.isEmpty() ->
                throw ApiException(Response.Status.BAD_REQUEST, prefix + "中文不能为空")
            english.isEmpty() ->
                throw ApiException(Response.Status.BAD_REQUEST, prefix + "英文不能为空")
            chinese.contains('\n') || chinese.contains('\r') ||
                english.contains('\n') || english.contains('\r') ->
                throw ApiException(Response.Status.BAD_REQUEST, prefix + "内容不能包含换行")
            chinese.contains('|') || english.contains('|') ->
                throw ApiException(Response.Status.BAD_REQUEST, prefix + "内容不能包含分隔符 |")
        }
    }

    private fun readBody(session: IHTTPSession): String {
        val length = session.headers["content-length"]?.toIntOrNull() ?: 0
        if (length <= 0) {
            return ""
        }
        if (length > MAX_BODY_BYTES) {
            throw ApiException(Response.Status.BAD_REQUEST, "请求内容过大")
        }
        val bytes = ByteArray(length)
        var offset = 0
        val input = session.inputStream
        while (offset < length) {
            val read = input.read(bytes, offset, length - offset)
            if (read < 0) {
                break
            }
            offset += read
        }
        return String(bytes, 0, offset, Charsets.UTF_8)
    }

    private fun Translation.toJson(): JSONObject =
        JSONObject()
            .put("id", id)
            .put("chinese", chinese)
            .put("english", english)
            .put("importDate", importDate.orEmpty())

    private fun JSONObject.stringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key, "")

    private fun jsonResponse(status: Response.IStatus, body: JSONObject): Response {
        val response = newFixedLengthResponse(status, JSON_MIME, body.toString())
        response.addHeader("Cache-Control", "no-store")
        return response
    }

    private fun jsonError(status: Response.IStatus, message: String): Response =
        jsonResponse(status, JSONObject().put("success", false).put("error", message))

    private data class Input(
        val chinese: String,
        val english: String,
        val importDate: String,
    )

    private class ApiException(
        val status: Response.IStatus,
        message: String,
    ) : Exception(message)

    companion object {
        private const val JSON_MIME = "application/json; charset=utf-8"
        private const val HTML_MIME = "text/html; charset=utf-8"
        private const val MAX_BODY_BYTES = 256 * 1024
        private const val DEFAULT_PAGE_SIZE = 50
        private const val MAX_PAGE_SIZE = 200
        private val TRANSLATION_ITEM_PATH = Regex("^/api/translations/\\d+$")
    }
}
