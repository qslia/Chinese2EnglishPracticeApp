package com.example.translationpractice

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class TranslationDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createTranslationsTable(db)
        createImportDateIndex(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // 版本 2 移除了内置素材，清掉旧版本写入的没有导入日期的内置词条。
            db.execSQL(
                "DELETE FROM $TABLE_TRANSLATIONS WHERE $COLUMN_IMPORT_DATE IS NULL"
            )
        }
        if (oldVersion < 3) {
            // 版本 3 重建表，把已有词条的 id 重新按顺序编号为 1..N。
            // 旧表还没有 last_viewed_date 列，重建后新列为 NULL。
            renumberIds(db, includeLastViewedDate = false)
        } else if (oldVersion < 4) {
            // 版本 4 记录每条句子最近一次被查看的本地日期。
            db.execSQL(
                "ALTER TABLE $TABLE_TRANSLATIONS ADD COLUMN $COLUMN_LAST_VIEWED_DATE TEXT"
            )
        }
    }

    private fun createTranslationsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSLATIONS (
                $COLUMN_ID INTEGER PRIMARY KEY,
                $COLUMN_CHINESE TEXT NOT NULL,
                $COLUMN_ENGLISH TEXT NOT NULL,
                $COLUMN_IMPORT_DATE TEXT,
                $COLUMN_LAST_VIEWED_DATE TEXT
            )
            """.trimIndent()
        )
    }

    private fun createImportDateIndex(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX idx_translations_import_date ON $TABLE_TRANSLATIONS ($COLUMN_IMPORT_DATE)"
        )
    }

    private fun renumberIds(db: SQLiteDatabase, includeLastViewedDate: Boolean = true) {
        val oldTable = "${TABLE_TRANSLATIONS}_old"
        db.execSQL("ALTER TABLE $TABLE_TRANSLATIONS RENAME TO $oldTable")
        createTranslationsTable(db)
        if (includeLastViewedDate) {
            db.execSQL(
                """
                INSERT INTO $TABLE_TRANSLATIONS (
                    $COLUMN_CHINESE,
                    $COLUMN_ENGLISH,
                    $COLUMN_IMPORT_DATE,
                    $COLUMN_LAST_VIEWED_DATE
                )
                SELECT $COLUMN_CHINESE, $COLUMN_ENGLISH, $COLUMN_IMPORT_DATE, $COLUMN_LAST_VIEWED_DATE
                FROM $oldTable
                ORDER BY $COLUMN_ID ASC
                """.trimIndent()
            )
        } else {
            db.execSQL(
                """
                INSERT INTO $TABLE_TRANSLATIONS ($COLUMN_CHINESE, $COLUMN_ENGLISH, $COLUMN_IMPORT_DATE)
                SELECT $COLUMN_CHINESE, $COLUMN_ENGLISH, $COLUMN_IMPORT_DATE
                FROM $oldTable
                ORDER BY $COLUMN_ID ASC
                """.trimIndent()
            )
        }
        db.execSQL("DROP TABLE $oldTable")
        createImportDateIndex(db)
    }

    fun getAllTranslations(): List<Translation> =
        queryTranslations(selection = null, selectionArgs = null)

    /**
     * 返回导入日期不晚于 importDate（yyyy-MM-dd）的句子总数。
     */
    fun getTranslationCountUpToDate(importDate: String): Int =
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM $TABLE_TRANSLATIONS WHERE $COLUMN_IMPORT_DATE IS NOT NULL AND $COLUMN_IMPORT_DATE <= ?",
            arrayOf(importDate),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    /**
     * 返回数据库中的句子总数。
     */
    fun getTranslationCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_TRANSLATIONS", null)
            .use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

    /**
     * 按编号升序或降序分页返回句子。
     */
    fun getTranslationsPage(limit: Int, offset: Int, descending: Boolean): List<Translation> {
        val direction = if (descending) "DESC" else "ASC"
        return readableDatabase.rawQuery(
            """
            SELECT $COLUMN_ID, $COLUMN_CHINESE, $COLUMN_ENGLISH, $COLUMN_IMPORT_DATE, $COLUMN_LAST_VIEWED_DATE
            FROM $TABLE_TRANSLATIONS
            ORDER BY $COLUMN_ID $direction
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf(limit.toString(), offset.toString()),
        ).use { readTranslations(it) }
    }

    /**
     * 只返回在 importDate（yyyy-MM-dd）当天导入的词条。
     */
    fun getTranslationsByDate(importDate: String): List<Translation> =
        queryTranslations(
            selection = "$COLUMN_IMPORT_DATE = ?",
            selectionArgs = arrayOf(importDate),
        )

    private fun queryTranslations(
        selection: String?,
        selectionArgs: Array<String>?,
    ): List<Translation> {
        readableDatabase.query(
            TABLE_TRANSLATIONS,
            arrayOf(
                COLUMN_ID,
                COLUMN_CHINESE,
                COLUMN_ENGLISH,
                COLUMN_IMPORT_DATE,
                COLUMN_LAST_VIEWED_DATE,
            ),
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_ID ASC",
        ).use { cursor -> return readTranslations(cursor) }
    }

    private fun readTranslations(cursor: Cursor): List<Translation> {
        val result = mutableListOf<Translation>()
        val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
        val chineseIndex = cursor.getColumnIndexOrThrow(COLUMN_CHINESE)
        val englishIndex = cursor.getColumnIndexOrThrow(COLUMN_ENGLISH)
        val importDateIndex = cursor.getColumnIndexOrThrow(COLUMN_IMPORT_DATE)
        val lastViewedDateIndex = cursor.getColumnIndexOrThrow(COLUMN_LAST_VIEWED_DATE)
        while (cursor.moveToNext()) {
            result += Translation(
                chinese = cursor.getString(chineseIndex),
                english = cursor.getString(englishIndex),
                id = cursor.getLong(idIndex),
                importDate = if (cursor.isNull(importDateIndex)) {
                    null
                } else {
                    cursor.getString(importDateIndex)
                },
                lastViewedDate = if (cursor.isNull(lastViewedDateIndex)) {
                    null
                } else {
                    cursor.getString(lastViewedDateIndex)
                },
            )
        }
        return result
    }

    /**
     * 记录指定句子最近一次被查看的本地日期（yyyy-MM-dd）。
     */
    fun markTranslationViewed(id: Long, viewedDate: String): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_LAST_VIEWED_DATE, viewedDate)
        }
        return writableDatabase.update(
            TABLE_TRANSLATIONS,
            values,
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        ) > 0
    }

    /**
     * 修改指定 id 的中文、英文和导入日期，返回是否更新成功。
     */
    fun updateTranslation(
        id: Long,
        chinese: String,
        english: String,
        importDate: String,
    ): Boolean {
        val values = ContentValues().apply {
            put(COLUMN_CHINESE, chinese)
            put(COLUMN_ENGLISH, english)
            put(COLUMN_IMPORT_DATE, importDate)
        }
        return writableDatabase.update(
            TABLE_TRANSLATIONS,
            values,
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        ) > 0
    }

    /**
     * 删除指定 id 的词条，并把剩余词条的 id 重新按顺序编号为 1..N。
     * 删除和重新编号在同一个事务中完成，返回是否删除成功。
     */
    fun deleteTranslationAndRenumber(id: Long): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val wasContiguous = hasContiguousIds(db)
            val deleted = db.delete(
                TABLE_TRANSLATIONS,
                "$COLUMN_ID = ?",
                arrayOf(id.toString()),
            ) > 0
            if (!deleted) {
                return false
            }
            if (wasContiguous) {
                // 常见情况：id 是 1..N，删除 k 后只需把大于 k 的 id 整体减 1。
                // 先转成负数避免主键冲突，再减 1 转回正数。
                db.execSQL(
                    "UPDATE $TABLE_TRANSLATIONS SET $COLUMN_ID = -$COLUMN_ID WHERE $COLUMN_ID > ?",
                    arrayOf(id.toString()),
                )
                db.execSQL(
                    "UPDATE $TABLE_TRANSLATIONS SET $COLUMN_ID = -$COLUMN_ID - 1 WHERE $COLUMN_ID < 0"
                )
            } else {
                // 兜底：id 不连续时重建表按顺序重新编号。
                renumberIds(db)
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    private fun hasContiguousIds(db: SQLiteDatabase): Boolean {
        db.rawQuery(
            "SELECT COUNT(*), COALESCE(MIN($COLUMN_ID), 0), COALESCE(MAX($COLUMN_ID), 0) FROM $TABLE_TRANSLATIONS",
            null,
        ).use { cursor ->
            cursor.moveToFirst()
            val count = cursor.getLong(0)
            val minId = cursor.getLong(1)
            val maxId = cursor.getLong(2)
            return count == 0L || (minId == 1L && maxId == count)
        }
    }

    /**
     * 在一个事务中插入手动导入的词条，并记录导入日期（yyyy-MM-dd）。
     */
    fun insertImported(entries: List<Translation>, importDate: String): Int {
        if (entries.isEmpty()) {
            return 0
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            var nextId = getNextId(db)
            entries.forEach { entry ->
                db.insertOrThrow(
                    TABLE_TRANSLATIONS,
                    null,
                    entry.toContentValues(importDate = importDate, id = nextId),
                )
                nextId += 1
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return entries.size
    }

    /**
     * 返回下一个可用的 id：空表从 1 开始，否则接着当前最大 id 往后排。
     */
    private fun getNextId(db: SQLiteDatabase): Long {
        db.rawQuery(
            "SELECT COALESCE(MAX($COLUMN_ID), 0) FROM $TABLE_TRANSLATIONS",
            null,
        ).use { cursor ->
            cursor.moveToFirst()
            return cursor.getLong(0) + 1
        }
    }

    /**
     * 返回每个有导入记录的日期对应的导入条数，key 为 yyyy-MM-dd。
     */
    fun getImportCountsByDate(): Map<String, Int> {
        val result = mutableMapOf<String, Int>()
        readableDatabase.rawQuery(
            """
            SELECT $COLUMN_IMPORT_DATE, COUNT(*)
            FROM $TABLE_TRANSLATIONS
            WHERE $COLUMN_IMPORT_DATE IS NOT NULL
            GROUP BY $COLUMN_IMPORT_DATE
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result[cursor.getString(0)] = cursor.getInt(1)
            }
        }
        return result
    }

    private fun Translation.toContentValues(
        importDate: String?,
        id: Long? = null,
    ): ContentValues = ContentValues().apply {
        if (id != null) {
            put(COLUMN_ID, id)
        }
        put(COLUMN_CHINESE, chinese)
        put(COLUMN_ENGLISH, english)
        put(COLUMN_IMPORT_DATE, importDate)
    }

    companion object {
        private const val DB_NAME = "translations.db"
        private const val DB_VERSION = 4

        const val TABLE_TRANSLATIONS = "translations"
        const val COLUMN_ID = "id"
        const val COLUMN_CHINESE = "chinese"
        const val COLUMN_ENGLISH = "english"
        const val COLUMN_IMPORT_DATE = "import_date"
        const val COLUMN_LAST_VIEWED_DATE = "last_viewed_date"
    }
}
