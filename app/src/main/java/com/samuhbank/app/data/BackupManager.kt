package com.samuhbank.app.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

object BackupManager {

    private const val AUTO_FOLDER = "SamuhBank"
    private const val AUTO_FILE_NAME = "samuhbank_auto_backup.json"
    private const val PREFS_NAME = "samuh_auto_backup_prefs"
    private const val KEY_MEDIA_URI = "auto_backup_media_uri"
    private const val KEY_PROMPT_DISMISSED = "auto_restore_prompt_dismissed"

    private val ioExecutor = Executors.newSingleThreadExecutor()

    private fun buildBackupJson(db: SamuhDatabase): String {
        val settings = db.getSettings()
        val members = db.getAllMembers()
        val payments = db.getAllPaymentsRaw()

        val root = JSONObject().apply {
            put("app", "SamuhBank")
            put("version", 2)
            put("exported_at", MonthUtil.todayIso())

            put("settings", JSONObject().apply {
                put("group_name", settings.groupName)
                put("president_name", settings.presidentName)
                put("monthly_amount", settings.monthlyAmount)
                put("start_ym", settings.startYm)
            })

            val membersArr = JSONArray()
            for (m in members) {
                membersArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("husband_name", m.husbandName)
                    put("phone", m.phone)
                    put("photo_base64", m.photoBase64)
                    put("join_ym", m.joinYm)
                    put("is_active", m.isActive)
                })
            }
            put("members", membersArr)

            val paymentsArr = JSONArray()
            for (p in payments) {
                val monthsArr = JSONArray()
                p.coveredMonths.forEach { monthsArr.put(it) }
                paymentsArr.put(JSONObject().apply {
                    put("id", p.id)
                    put("member_id", p.memberId)
                    put("amount", p.amount)
                    put("months_count", p.monthsCount)
                    put("paid_date", p.paidDate)
                    put("note", p.note)
                    put("created_at", p.createdAt)
                    put("covered_months", monthsArr)
                })
            }
            put("payments", paymentsArr)
        }
        return root.toString(2)
    }

    private fun restoreFromJsonString(db: SamuhDatabase, jsonStr: String): Result<String> {
        return try {
            val root = JSONObject(jsonStr)
            if (root.optString("app") != "SamuhBank") {
                return Result.failure(IllegalArgumentException("यह सही बैकअप फ़ाइल नहीं है"))
            }

            val sObj = root.getJSONObject("settings")
            val settings = GroupSettings(
                groupName = sObj.optString("group_name", "मेरा बचत समूह"),
                presidentName = sObj.optString("president_name", "अध्यक्ष"),
                monthlyAmount = sObj.optInt("monthly_amount", 100).coerceAtLeast(1),
                startYm = sObj.optInt("start_ym", 202511)
            )

            val members = mutableListOf<Member>()
            val mArr = root.getJSONArray("members")
            for (i in 0 until mArr.length()) {
                val o = mArr.getJSONObject(i)
                members.add(
                    Member(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        husbandName = o.optString("husband_name", ""),
                        phone = o.optString("phone", ""),
                        photoBase64 = o.optString("photo_base64", ""),
                        joinYm = o.optInt("join_ym", settings.startYm),
                        isActive = o.optBoolean("is_active", true)
                    )
                )
            }

            val payments = mutableListOf<Payment>()
            val pArr = root.getJSONArray("payments")
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                val cmArr = o.getJSONArray("covered_months")
                val covered = mutableListOf<Int>()
                for (j in 0 until cmArr.length()) {
                    covered.add(cmArr.getInt(j))
                }
                payments.add(
                    Payment(
                        id = o.getLong("id"),
                        memberId = o.getLong("member_id"),
                        amount = o.getInt("amount"),
                        monthsCount = o.getInt("months_count"),
                        paidDate = o.getString("paid_date"),
                        note = o.optString("note", ""),
                        coveredMonths = covered,
                        createdAt = o.optLong("created_at", System.currentTimeMillis())
                    )
                )
            }

            db.replaceAllDataFromBackup(settings, members, payments)
            Result.success("डेटा वापस आ गया")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Manual SAF Export / Import ---

    fun exportBackupToUri(context: Context, db: SamuhDatabase, uri: Uri): Result<String> {
        return try {
            val json = buildBackupJson(db)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return Result.failure(IllegalStateException("फ़ाइल नहीं खुल सकी"))
            Result.success("बैकअप सेव हो गया")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importBackupFromUri(context: Context, db: SamuhDatabase, uri: Uri): Result<String> {
        return try {
            val jsonStr = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return Result.failure(IllegalStateException("फ़ाइल पढ़ी नहीं जा सकी"))
            restoreFromJsonString(db, jsonStr)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Live Auto-Backup & Fresh-Install Auto-Restore ---

    private fun getDirectBackupFile(): File {
        val docs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        return File(File(docs, AUTO_FOLDER), AUTO_FILE_NAME)
    }

    private fun canUseDirectFileAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isRestorePromptDismissed(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PROMPT_DISMISSED, false)
    }

    fun dismissRestorePrompt(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PROMPT_DISMISSED, true)
            .apply()
    }

    fun triggerAutoBackupAsync(context: Context, db: SamuhDatabase) {
        val appCtx = context.applicationContext
        ioExecutor.execute {
            saveAutoBackup(appCtx, db)
        }
    }

    private fun saveAutoBackup(context: Context, db: SamuhDatabase) {
        try {
            // Never overwrite an existing backup with an empty database
            if (db.isEmpty()) return
            val bytes = buildBackupJson(db).toByteArray(Charsets.UTF_8)

            // 1. Direct atomic overwrite in Documents/SamuhBank/samuhbank_auto_backup.json
            if (canUseDirectFileAccess(context)) {
                val target = getDirectBackupFile()
                target.parentFile?.mkdirs()
                val tmp = File(target.parentFile, "$AUTO_FILE_NAME.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(target)) {
                    target.writeBytes(bytes)
                    tmp.delete()
                }
                return
            }

            // 2. Scoped Storage MediaStore fallback on Android 10+ (zero permissions needed)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val resolver = context.contentResolver

                val savedUriStr = prefs.getString(KEY_MEDIA_URI, null)
                if (!savedUriStr.isNullOrBlank()) {
                    val savedUri = Uri.parse(savedUriStr)
                    if (tryOverwriteUri(context, savedUri, bytes)) return
                }

                val existingUri = findMediaStoreBackupUri(context, exactName = true)
                if (existingUri != null && tryOverwriteUri(context, existingUri, bytes)) {
                    prefs.edit().putString(KEY_MEDIA_URI, existingUri.toString()).apply()
                    return
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, AUTO_FILE_NAME)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_DOCUMENTS}/$AUTO_FOLDER/"
                    )
                }
                val created = resolver.insert(MediaStore.Files.getContentUri("external"), values)
                if (created != null && tryOverwriteUri(context, created, bytes)) {
                    prefs.edit().putString(KEY_MEDIA_URI, created.toString()).apply()
                }
            }
        } catch (_: Exception) {
            // Silent fail: never disrupt user actions
        }
    }

    private fun tryOverwriteUri(context: Context, uri: Uri, bytes: ByteArray): Boolean {
        return try {
            val stream = context.contentResolver.openOutputStream(uri, "rwt")
                ?: context.contentResolver.openOutputStream(uri, "wt")
                ?: return false
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun findMediaStoreBackupUri(context: Context, exactName: Boolean): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = if (exactName) {
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            } else {
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            }
            val nameArg = if (exactName) AUTO_FILE_NAME else "samuhbank_auto_backup%.json"
            val args = arrayOf(nameArg, "%${Environment.DIRECTORY_DOCUMENTS}/$AUTO_FOLDER%")
            val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

            context.contentResolver.query(collection, projection, selection, args, sortOrder)?.use { c ->
                if (c.moveToFirst()) {
                    val id = c.getLong(0)
                    return ContentUris.withAppendedId(collection, id)
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun tryAutoRestoreIfEmpty(context: Context, db: SamuhDatabase): Boolean {
        return try {
            if (!db.isEmpty()) return false

            // 1. Direct file read (works on Android <= 10 or Android 11+ with file access)
            val directFile = getDirectBackupFile()
            if (directFile.exists() && directFile.canRead() && directFile.length() > 10) {
                val text = directFile.readText(Charsets.UTF_8)
                val res = restoreFromJsonString(db, text)
                if (res.isSuccess && !db.isEmpty()) return true
            }

            // 2. Also scan Documents/SamuhBank for any latest auto backup file if direct access granted
            val folder = directFile.parentFile
            if (folder != null && folder.exists() && folder.canRead()) {
                val latest = folder.listFiles { f ->
                    f.isFile && f.name.endsWith(".json", ignoreCase = true) && f.length() > 10
                }?.maxByOrNull { it.lastModified() }
                if (latest != null && latest != directFile && latest.canRead()) {
                    val text = latest.readText(Charsets.UTF_8)
                    val res = restoreFromJsonString(db, text)
                    if (res.isSuccess && !db.isEmpty()) return true
                }
            }

            // 3. MediaStore lookup on Android 10+
            val mediaUri = findMediaStoreBackupUri(context, exactName = false)
            if (mediaUri != null) {
                val text = context.contentResolver.openInputStream(mediaUri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!text.isNullOrBlank()) {
                    val res = restoreFromJsonString(db, text)
                    if (res.isSuccess && !db.isEmpty()) return true
                }
            }

            false
        } catch (_: Exception) {
            false
        }
    }

    // --- Save Member Photo to Device Gallery ---

    fun saveBase64PhotoToGallery(
        context: Context,
        photoBase64: String
    ): Result<String> {
        return try {
            val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
            if (bytes.isEmpty()) return Result.failure(IllegalArgumentException("फ़ोटो उपलब्ध नहीं है"))
            val fileName = "SamuhBank_${System.currentTimeMillis()}.jpg"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$AUTO_FOLDER"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("फ़ोटो सेव नहीं हो सकी"))

                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: return Result.failure(IllegalStateException("फ़ोटो लिखी नहीं जा सकी"))

                val done = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
                Result.success("फ़ोटो गैलरी में सेव हो गई")
            } else {
                val picsDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    AUTO_FOLDER
                )
                picsDir.mkdirs()
                val outFile = File(picsDir, fileName)
                outFile.writeBytes(bytes)
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
                Result.success("फ़ोटो गैलरी में सेव हो गई")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun writeBase64PhotoToUri(context: Context, photoBase64: String, uri: Uri): Result<String> {
        return try {
            val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: return Result.failure(IllegalStateException("फ़ाइल नहीं खुल सकी"))
            Result.success("फ़ोटो सेव हो गई")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
