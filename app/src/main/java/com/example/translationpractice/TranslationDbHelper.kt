package com.example.translationpractice

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import java.io.IOException

class TranslationDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val appContext = context.applicationContext

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_TRANSLATIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CHINESE TEXT NOT NULL,
                $COLUMN_ENGLISH TEXT NOT NULL,
                $COLUMN_IMPORT_DATE TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_translations_import_date ON $TABLE_TRANSLATIONS ($COLUMN_IMPORT_DATE)"
        )
        seedFromAssets(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 目前只有版本 1，后续升级数据库时在这里迁移。
    }

    /**
     * 首次创建数据库时，把 assets/translations.txt 中的内置素材写入数据库。
     * 内置素材不记录导入日期，因此不会出现在导入日历中。
     */
    private fun seedFromAssets(db: SQLiteDatabase) {
        val entries = try {
            val text = appContext.assets.open(ASSETS_TRANSLATIONS_FILE)
                .bufferedReader()
                .use { it.readText() }
            TranslationParser.parse(text).entries
        } catch (e: IOException) {
            Log.e(TAG, "Unable to read $ASSETS_TRANSLATIONS_FILE", e)
            emptyList()
        }

        if (entries.isEmpty()) {
            return
        }

        db.beginTransaction()
        try {
            entries.forEach { entry ->
                db.insertOrThrow(TABLE_TRANSLATIONS, null, entry.toContentValues(importDate = null))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllTranslations(): List<Translation> =
        queryTranslations(selection = null, selectionArgs = null)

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
        val result = mutableListOf<Translation>()
        readableDatabase.query(
            TABLE_TRANSLATIONS,
            arrayOf(COLUMN_ID, COLUMN_CHINESE, COLUMN_ENGLISH),
            selection,
            selectionArgs,
            null,
            null,
            "$COLUMN_ID ASC",
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
            val chineseIndex = cursor.getColumnIndexOrThrow(COLUMN_CHINESE)
            val englishIndex = cursor.getColumnIndexOrThrow(COLUMN_ENGLISH)
            while (cursor.moveToNext()) {
                result += Translation(
                    chinese = cursor.getString(chineseIndex),
                    english = cursor.getString(englishIndex),
                    id = cursor.getLong(idIndex),
                )
            }
        }
        return result
    }

    /**
     * 删除指定 id 的词条，返回是否删除成功。
     */
    fun deleteTranslation(id: Long): Boolean =
        writableDatabase.delete(
            TABLE_TRANSLATIONS,
            "$COLUMN_ID = ?",
            arrayOf(id.toString()),
        ) > 0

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
            entries.forEach { entry ->
                db.insertOrThrow(
                    TABLE_TRANSLATIONS,
                    null,
                    entry.toContentValues(importDate = importDate),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return entries.size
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

    private fun Translation.toContentValues(importDate: String?): ContentValues =
        ContentValues().apply {
            put(COLUMN_CHINESE, chinese)
            put(COLUMN_ENGLISH, english)
            put(COLUMN_IMPORT_DATE, importDate)
        }

    companion object {
        private const val TAG = "TranslationDbHelper"
        private const val DB_NAME = "translations.db"
        private const val DB_VERSION = 1
        private const val ASSETS_TRANSLATIONS_FILE = "translations.txt"

        const val TABLE_TRANSLATIONS = "translations"
        const val COLUMN_ID = "id"
        const val COLUMN_CHINESE = "chinese"
        const val COLUMN_ENGLISH = "english"
        const val COLUMN_IMPORT_DATE = "import_date"
    }
}
