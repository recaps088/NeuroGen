package com.vimalchaudhary07.neurogenai.security

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.vimalchaudhary07.neurogenai.data.room.DatabaseHolder
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val databaseHolder: DatabaseHolder,
    private val databaseManager: DatabaseManager,
) {
    private val mutex = Mutex()

    private enum class Kind { TEXT, INTEGER, REAL }
    private data class Column(val name: String, val kind: Kind, val nullable: Boolean = false)
    private fun text(name: String, nullable: Boolean = false) = Column(name, Kind.TEXT, nullable)
    private fun int(name: String, nullable: Boolean = false) = Column(name, Kind.INTEGER, nullable)
    private fun real(name: String, nullable: Boolean = false) = Column(name, Kind.REAL, nullable)

    // The format contains only known logical records, never database keys or authentication data.
    private val tables = linkedMapOf(
        "user_profile" to listOf(int("id"), text("name"), int("createdAt"), text("tonePreference"),
            int("sessionCount"), text("activeModelId"), int("moodStreak"), int("lastSessionAt"),
            int("age", true), text("gender", true), text("goals"), text("conditions"),
            text("therapyStyle"), text("connectedWearable", true)),
        "chat_session" to listOf(text("id"), int("startTime"), int("endTime", true),
            text("summaryText", true), text("dominantMood", true), int("messageCount"), int("isTrashed")),
        "chat_message" to listOf(text("id"), text("sessionId"), text("role"), text("content"),
            int("timestamp"), int("isSavedQuote")),
        "mood_entry" to listOf(text("id"), int("timestamp"), int("score"), text("emotion"), text("note", true)),
        "journal_entry" to listOf(text("id"), int("timestamp"), text("content"), int("moodScore", true),
            text("aiInsight", true)),
        "wearable_snapshot" to listOf(text("id"), text("sessionId", true), int("timestamp"),
            int("heartRateBpm", true), real("hrvRmssd", true), int("stressScore", true),
            real("spO2", true), real("sleepQualityLastNight", true)),
    )

    suspend fun exportTo(uri: Uri, passphrase: CharArray): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            databaseManager.awaitInitialized()
            val db = databaseHolder.getDatabase()
            var count = 0
            val document = db.withTransaction {
                val sql = db.openHelper.writableDatabase
                val data = JSONObject()
                var chars = 0L
                for ((table, columns) in tables) {
                    val records = JSONArray()
                    val projection = columns.joinToString(",") { it.name }
                    sql.query("SELECT $projection FROM $table").use { cursor ->
                        while (cursor.moveToNext()) {
                            currentCoroutineContext().ensureActive()
                            val row = JSONObject()
                            columns.forEachIndexed { index, column ->
                                val value: Any = if (cursor.isNull(index)) JSONObject.NULL else when (column.kind) {
                                    Kind.TEXT -> cursor.getString(index)
                                    Kind.INTEGER -> cursor.getLong(index)
                                    Kind.REAL -> cursor.getDouble(index)
                                }
                                // Device-specific model and health authorization are not portable.
                                row.put(column.name, when (column.name) {
                                    "activeModelId" -> ""
                                    "connectedWearable" -> JSONObject.NULL
                                    else -> value
                                })
                            }
                            chars += row.toString().length
                            count++
                            check(chars <= 8_000_000L && count <= 100_000) { "Backup is too large." }
                            records.put(row)
                        }
                    }
                    data.put(table, records)
                }
                JSONObject().put("formatVersion", 1).put("schemaVersion", 4).put("tables", data)
            }
            val plaintext = document.toString().toByteArray(Charsets.UTF_8)
            try {
                val encrypted = BackupCrypto.encrypt(plaintext, passphrase)
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: error("Could not open backup destination.")
                stream.use { it.write(encrypted); it.flush() }
                count
            } finally { plaintext.fill(0) }
        }
    }

    /** Decode and validate all data before any live records are touched. */
    suspend fun restoreFrom(uri: Uri, passphrase: CharArray): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val encrypted = context.contentResolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buffer)
                    if (n == -1) break
                    check(output.size() + n <= BackupCrypto.maxEnvelopeSize) { "Backup is too large." }
                    output.write(buffer, 0, n)
                }
                output.toByteArray()
            } ?: error("Could not open backup file.")
            val plaintext = BackupCrypto.decrypt(encrypted, passphrase)
            val records = try { parse(JSONObject(plaintext.toString(Charsets.UTF_8))) }
                finally { plaintext.fill(0) }
            databaseManager.awaitInitialized()
            val db = databaseHolder.getDatabase()
            // SQLCipher transaction rolls back on constraint failure, cancellation, or any exception.
            db.withTransaction {
                val sql = db.openHelper.writableDatabase
                val modelId = sql.query("SELECT activeModelId FROM user_profile WHERE id = 1").use {
                    if (it.moveToFirst()) it.getString(0) else ""
                }
                sql.execSQL("DELETE FROM journal_entry_fts")
                tables.keys.toList().asReversed().forEach { table -> sql.execSQL("DELETE FROM $table") }
                records.forEach { (table, rows) ->
                    for (row in rows) {
                        currentCoroutineContext().ensureActive()
                        if (table == "user_profile") {
                            row.put("activeModelId", modelId)
                            row.putNull("connectedWearable")
                        }
                        check(sql.insert(table, SQLiteDatabase.CONFLICT_ABORT, row) != -1L) {
                            "Could not restore a record."
                        }
                    }
                }
                sql.execSQL("INSERT INTO journal_entry_fts(rowid, entryId, content, aiInsight) " +
                    "SELECT rowid, id, content, IFNULL(aiInsight, '') FROM journal_entry")
                sql.query("PRAGMA foreign_key_check").use {
                    check(!it.moveToFirst()) { "Backup has invalid relationships." }
                }
            }
            records.values.sumOf { it.size }
        }
    }

    private fun parse(document: JSONObject): Map<String, List<ContentValues>> {
        require(document.getInt("formatVersion") == 1 && document.getInt("schemaVersion") == 4) {
            "Backup version is unsupported."
        }
        val data = document.getJSONObject("tables")
        require(data.keys().asSequence().toSet() == tables.keys) { "Backup is incomplete." }
        var count = 0
        return tables.mapValues { (table, columns) ->
            val array = data.getJSONArray(table)
            count += array.length()
            require(count <= 100_000) { "Too many backup records." }
            if (table == "user_profile") require(array.length() == 1) { "Invalid user profile." }
            List(array.length()) { index ->
                val json = array.getJSONObject(index)
                require(json.keys().asSequence().toSet() == columns.map { it.name }.toSet()) { "Invalid record fields." }
                val values = ContentValues(columns.size)
                for (column in columns) {
                    val value = json.get(column.name)
                    if (value == JSONObject.NULL) {
                        require(column.nullable) { "Missing required backup field." }
                        values.putNull(column.name)
                    } else when (column.kind) {
                        Kind.TEXT -> {
                            require(value is String) { "Invalid text field." }
                            values.put(column.name, value)
                        }
                        Kind.INTEGER -> {
                            require(value is Int || value is Long) { "Invalid integer field." }
                            val number = (value as Number).toLong()
                            if (column.name in setOf("isTrashed", "isSavedQuote")) require(number in 0L..1L)
                            if (column.name in setOf("moodScore", "score")) require(number in 1L..10L)
                            if (table == "user_profile" && column.name == "id") require(number == 1L)
                            values.put(column.name, number)
                        }
                        Kind.REAL -> {
                            require(value is Number && value.toDouble().isFinite()) { "Invalid measurement." }
                            values.put(column.name, value.toDouble())
                        }
                    }
                }
                values
            }
        }
    }
}
