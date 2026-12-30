package ir.barforooshi.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Device-bound AES-256-GCM backup. */
object EncryptedBackup {
    private const val KEY_ALIAS = "barforooshi_backup_aes_v1"
    private const val MAX_BACKUP_BYTES = 200 * 1024 * 1024
    private val SUPPORTED_ROOM_VERSIONS = setOf(10, 11)
    private val MAGIC = byteArrayOf(0x42, 0x46, 0x42, 0x4B, 0x01)

    fun export(context: Context, destination: Uri) {
        AppDatabase.checkpointForBackup()
        val databaseFile = context.getDatabasePath("barforooshi.db")
        require(databaseFile.exists()) { "فایل پایگاه داده پیدا نشد." }
        require(databaseFile.length() in 1..MAX_BACKUP_BYTES.toLong()) { "اندازه پایگاه داده معتبر نیست." }
        val plain = databaseFile.readBytes()
        require(plain.isNotEmpty() && plain.size <= MAX_BACKUP_BYTES) { "اندازه پایگاه داده معتبر نیست." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(MAGIC)
        val encrypted = cipher.doFinal(plain)
        context.contentResolver.openOutputStream(destination, "w")?.use { stream ->
            DataOutputStream(stream).use { out ->
                out.write(MAGIC); out.writeInt(cipher.iv.size); out.write(cipher.iv)
                out.writeInt(encrypted.size); out.write(encrypted); out.flush()
            }
        } ?: error("امکان ایجاد فایل پشتیبان وجود ندارد.")
    }

    /** Validates the authenticated SQLite payload before replacing the live DB. */
    fun restore(context: Context, source: Uri) {
        val encryptedBytes = context.contentResolver.openInputStream(source)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total = Math.addExact(total, count)
                require(total <= MAX_BACKUP_BYTES + 128) { "اندازه فایل پشتیبان بیش از حد مجاز است." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("خواندن فایل پشتیبان ممکن نیست.")
        require(encryptedBytes.size in 32..(MAX_BACKUP_BYTES + 128)) { "اندازه فایل پشتیبان معتبر نیست." }
        val plain = DataInputStream(encryptedBytes.inputStream()).use { input ->
            val magic = ByteArray(MAGIC.size); input.readFully(magic)
            require(magic.contentEquals(MAGIC)) { "فرمت یا نسخه فایل پشتیبان پشتیبانی نمی‌شود." }
            val ivLength = input.readInt(); require(ivLength == 12) { "ساختار فایل پشتیبان نامعتبر است." }
            val iv = ByteArray(ivLength); input.readFully(iv)
            val encryptedLength = input.readInt()
            require(encryptedLength in 16..(MAX_BACKUP_BYTES + 16)) { "اندازه داده رمز‌شده نامعتبر است." }
            require(encryptedLength == input.available()) { "فایل پشتیبان ناقص یا دارای داده اضافی است." }
            val encrypted = ByteArray(encryptedLength); input.readFully(encrypted)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getExistingKey(), GCMParameterSpec(128, iv))
            cipher.updateAAD(MAGIC); cipher.doFinal(encrypted)
        }
        require(plain.isNotEmpty() && plain.size <= MAX_BACKUP_BYTES) { "محتوای پایگاه داده معتبر نیست." }
        val databaseFile = context.getDatabasePath("barforooshi.db")
        databaseFile.parentFile?.mkdirs()
        val tempFile = File(databaseFile.parentFile, "barforooshi.restore.tmp")
        val previousFile = File(databaseFile.parentFile, "barforooshi.previous.tmp")
        try {
            tempFile.writeBytes(plain)
            validateDatabase(tempFile)
            AppDatabase.closeForRestore()
            File(databaseFile.path + "-wal").delete()
            File(databaseFile.path + "-shm").delete()
            if (databaseFile.exists()) require(databaseFile.renameTo(previousFile)) { "آماده‌سازی پایگاه داده فعلی ناموفق بود." }
            if (!tempFile.renameTo(databaseFile)) {
                if (previousFile.exists()) previousFile.renameTo(databaseFile)
                error("جایگزینی پایگاه داده انجام نشد.")
            }
            previousFile.delete()
        } catch (e: Exception) {
            tempFile.delete()
            if (!databaseFile.exists() && previousFile.exists()) previousFile.renameTo(databaseFile)
            throw e
        }
    }

    private fun validateDatabase(file: File) {
        val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            db.rawQuery("PRAGMA integrity_check", null).use { c ->
                require(c.moveToFirst() && c.getString(0) == "ok") { "سلامت پایگاه داده تأیید نشد." }
            }
            require(db.version in SUPPORTED_ROOM_VERSIONS) { "نسخه پایگاه داده این پشتیبان با نسخه فعلی برنامه سازگار نیست." }
            val required = setOf("persons", "cargo_files", "inventory_movements", "sales", "sale_returns", "journal_entries", "journal_lines", "accounts")
            val actual = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) actual += c.getString(0)
            }
            require(actual.containsAll(required)) { "ساختار پایگاه داده پشتیبان کامل نیست." }
        } finally { db.close() }
    }

    private fun getExistingKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return (store.getKey(KEY_ALIAS, null) as? SecretKey)
            ?: error("کلید رمزگذاری این دستگاه پیدا نشد؛ بازیابی این فایل ممکن نیست.")
    }

    private fun getOrCreateKey(): SecretKey {
        runCatching { getExistingKey() }.getOrNull()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return generator.generateKey()
    }
}
