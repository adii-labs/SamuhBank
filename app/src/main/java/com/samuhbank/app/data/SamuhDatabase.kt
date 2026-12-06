package com.samuhbank.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SamuhDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "samuh_bank.db"
        private const val DB_VERSION = 2
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE settings (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE members (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                husband_name TEXT DEFAULT '',
                phone TEXT DEFAULT '',
                photo_base64 TEXT DEFAULT '',
                join_ym INTEGER NOT NULL DEFAULT 202511,
                is_active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                member_id INTEGER NOT NULL,
                amount INTEGER NOT NULL,
                months_count INTEGER NOT NULL,
                paid_date TEXT NOT NULL,
                note TEXT DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE payment_months (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                payment_id INTEGER NOT NULL,
                member_id INTEGER NOT NULL,
                ym INTEGER NOT NULL,
                paid_date TEXT NOT NULL,
                UNIQUE(member_id, ym)
            )
            """.trimIndent()
        )
        insertDefaultSettings(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE members ADD COLUMN husband_name TEXT DEFAULT ''")
        }
    }

    private fun insertDefaultSettings(db: SQLiteDatabase) {
        val defaults = mapOf(
            "group_name" to "मेरा बचत समूह",
            "president_name" to "अध्यक्ष",
            "monthly_amount" to "100",
            "start_ym" to "202511"
        )
        for ((k, v) in defaults) {
            val cv = ContentValues().apply {
                put("key", k)
                put("value", v)
            }
            db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    fun isEmpty(): Boolean {
        var count = 0
        readableDatabase.rawQuery("SELECT COUNT(*) FROM members", null).use { c ->
            if (c.moveToFirst()) count += c.getInt(0)
        }
        readableDatabase.rawQuery("SELECT COUNT(*) FROM payments", null).use { c ->
            if (c.moveToFirst()) count += c.getInt(0)
        }
        return count == 0
    }

    // --- Settings ---

    fun getSettings(): GroupSettings {
        val map = mutableMapOf<String, String>()
        readableDatabase.rawQuery("SELECT key, value FROM settings", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return GroupSettings(
            groupName = map["group_name"] ?: "मेरा बचत समूह",
            presidentName = map["president_name"] ?: "अध्यक्ष",
            monthlyAmount = map["monthly_amount"]?.toIntOrNull()?.coerceAtLeast(1) ?: 100,
            startYm = map["start_ym"]?.toIntOrNull() ?: 202511
        )
    }

    fun saveSettings(settings: GroupSettings) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val pairs = mapOf(
                "group_name" to settings.groupName.trim().ifBlank { "मेरा बचत समूह" },
                "president_name" to settings.presidentName.trim().ifBlank { "अध्यक्ष" },
                "monthly_amount" to settings.monthlyAmount.coerceAtLeast(1).toString(),
                "start_ym" to settings.startYm.toString()
            )
            for ((k, v) in pairs) {
                val cv = ContentValues().apply {
                    put("key", k)
                    put("value", v)
                }
                db.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // --- Members ---

    fun getAllMembers(): List<Member> {
        val list = mutableListOf<Member>()
        readableDatabase.rawQuery(
            "SELECT id, name, husband_name, phone, photo_base64, join_ym, is_active FROM members WHERE is_active = 1 ORDER BY name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Member(
                        id = c.getLong(0),
                        name = c.getString(1),
                        husbandName = c.getString(2) ?: "",
                        phone = c.getString(3) ?: "",
                        photoBase64 = c.getString(4) ?: "",
                        joinYm = c.getInt(5),
                        isActive = c.getInt(6) == 1
                    )
                )
            }
        }
        return list
    }

    fun addMember(
        name: String,
        husbandName: String,
        phone: String,
        photoBase64: String,
        joinYm: Int
    ): Long {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("husband_name", husbandName.trim())
            put("phone", phone.trim())
            put("photo_base64", photoBase64)
            put("join_ym", joinYm)
            put("is_active", 1)
        }
        return writableDatabase.insert("members", null, cv)
    }

    fun updateMember(member: Member) {
        val cv = ContentValues().apply {
            put("name", member.name.trim())
            put("husband_name", member.husbandName.trim())
            put("phone", member.phone.trim())
            put("photo_base64", member.photoBase64)
            put("join_ym", member.joinYm)
        }
        writableDatabase.update("members", cv, "id = ?", arrayOf(member.id.toString()))
    }

    fun deleteMember(memberId: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("payment_months", "member_id = ?", arrayOf(memberId.toString()))
            db.delete("payments", "member_id = ?", arrayOf(memberId.toString()))
            db.delete("members", "id = ?", arrayOf(memberId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // --- FIFO Payment Logic ---

    fun getPaidMonthsMap(memberId: Long): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        readableDatabase.rawQuery(
            "SELECT ym, paid_date FROM payment_months WHERE member_id = ? ORDER BY ym ASC",
            arrayOf(memberId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                map[c.getInt(0)] = c.getString(1)
            }
        }
        return map
    }

    fun previewNextUnpaidMonths(member: Member, monthsCount: Int): List<Int> {
        if (monthsCount <= 0) return emptyList()
        val paidSet = getPaidMonthsMap(member.id).keys
        val target = mutableListOf<Int>()
        var cur = member.joinYm
        var guard = 0
        while (target.size < monthsCount && guard < 1200) {
            if (cur !in paidSet) {
                target.add(cur)
            }
            cur = MonthUtil.nextMonth(cur)
            guard++
        }
        return target
    }

    fun recordPaymentFifo(
        member: Member,
        monthsCount: Int,
        paidDate: String,
        note: String
    ): List<Int> {
        val settings = getSettings()
        val monthsToPay = previewNextUnpaidMonths(member, monthsCount)
        if (monthsToPay.isEmpty()) return emptyList()

        val totalAmount = monthsToPay.size * settings.monthlyAmount
        val db = writableDatabase
        db.beginTransaction()
        try {
            val paymentCv = ContentValues().apply {
                put("member_id", member.id)
                put("amount", totalAmount)
                put("months_count", monthsToPay.size)
                put("paid_date", paidDate)
                put("note", note.trim())
                put("created_at", System.currentTimeMillis())
            }
            val paymentId = db.insert("payments", null, paymentCv)
            for (ym in monthsToPay) {
                val pmCv = ContentValues().apply {
                    put("payment_id", paymentId)
                    put("member_id", member.id)
                    put("ym", ym)
                    put("paid_date", paidDate)
                }
                db.insert("payment_months", null, pmCv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return monthsToPay
    }

    fun deletePayment(paymentId: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("payment_months", "payment_id = ?", arrayOf(paymentId.toString()))
            db.delete("payments", "id = ?", arrayOf(paymentId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Returns member payments strictly date-wise (newest YYYY-MM-DD at the top).
     * Legacy "Purana Record" entries without dates always stay at the bottom.
     */
    fun getPaymentsForMember(memberId: Long): List<Payment> {
        val payments = mutableListOf<Payment>()
        val db = readableDatabase
        db.rawQuery(
            """
            SELECT id, member_id, amount, months_count, paid_date, note, created_at
            FROM payments
            WHERE member_id = ?
            ORDER BY
                CASE WHEN paid_date GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]' THEN 0 ELSE 1 END ASC,
                paid_date DESC,
                created_at DESC,
                id DESC
            """.trimIndent(),
            arrayOf(memberId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val pId = c.getLong(0)
                val covered = mutableListOf<Int>()
                db.rawQuery(
                    "SELECT ym FROM payment_months WHERE payment_id = ? ORDER BY ym ASC",
                    arrayOf(pId.toString())
                ).use { mc ->
                    while (mc.moveToNext()) {
                        covered.add(mc.getInt(0))
                    }
                }
                payments.add(
                    Payment(
                        id = pId,
                        memberId = c.getLong(1),
                        amount = c.getInt(2),
                        monthsCount = c.getInt(3),
                        paidDate = c.getString(4),
                        note = c.getString(5) ?: "",
                        coveredMonths = covered,
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
        return payments
    }

    // --- Summaries & Register ---

    fun getMemberSummary(member: Member, settings: GroupSettings = getSettings()): MemberSummary {
        val currentYm = MonthUtil.currentYm()
        val paidMap = getPaidMonthsMap(member.id)
        val paidMonths = paidMap.keys.sorted()

        val expectedUpToToday = MonthUtil.monthsBetweenInclusive(member.joinYm, currentYm)
        val pendingMonths = expectedUpToToday.filter { it !in paidMap }
        val advanceMonths = paidMonths.filter { it > currentYm }

        var totalPaid = 0
        readableDatabase.rawQuery(
            "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE member_id = ?",
            arrayOf(member.id.toString())
        ).use { c ->
            if (c.moveToFirst()) totalPaid = c.getInt(0)
        }

        val nextUnpaid = previewNextUnpaidMonths(member, 1).firstOrNull() ?: currentYm

        return MemberSummary(
            member = member,
            totalPaidAmount = totalPaid,
            paidMonths = paidMonths,
            paidMonthDates = paidMap,
            pendingMonths = pendingMonths,
            pendingAmount = pendingMonths.size * settings.monthlyAmount,
            advanceMonths = advanceMonths,
            nextUnpaidYm = nextUnpaid
        )
    }

    fun getAllMemberSummaries(): List<MemberSummary> {
        val settings = getSettings()
        return getAllMembers().map { getMemberSummary(it, settings) }
    }

    fun getMonthRegister(ym: Int): List<MonthRegisterEntry> {
        val members = getAllMembers()
        val paidMap = mutableMapOf<Long, String>()
        readableDatabase.rawQuery(
            "SELECT member_id, paid_date FROM payment_months WHERE ym = ?",
            arrayOf(ym.toString())
        ).use { c ->
            while (c.moveToNext()) {
                paidMap[c.getLong(0)] = c.getString(1)
            }
        }
        return members.map { m ->
            val beforeJoin = ym < m.joinYm
            val date = paidMap[m.id]
            MonthRegisterEntry(
                member = m,
                isPaid = date != null,
                paidDate = date,
                isBeforeJoin = beforeJoin
            )
        }
    }

    // --- Full Raw Export & Import Helpers for BackupManager ---

    fun getAllPaymentsRaw(): List<Payment> {
        val list = mutableListOf<Payment>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT id, member_id, amount, months_count, paid_date, note, created_at FROM payments ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val pId = c.getLong(0)
                val covered = mutableListOf<Int>()
                db.rawQuery(
                    "SELECT ym FROM payment_months WHERE payment_id = ? ORDER BY ym ASC",
                    arrayOf(pId.toString())
                ).use { mc ->
                    while (mc.moveToNext()) covered.add(mc.getInt(0))
                }
                list.add(
                    Payment(
                        id = pId,
                        memberId = c.getLong(1),
                        amount = c.getInt(2),
                        monthsCount = c.getInt(3),
                        paidDate = c.getString(4),
                        note = c.getString(5) ?: "",
                        coveredMonths = covered,
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
        return list
    }

    fun replaceAllDataFromBackup(
        settings: GroupSettings,
        members: List<Member>,
        payments: List<Payment>
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("payment_months", null, null)
            db.delete("payments", null, null)
            db.delete("members", null, null)
            db.delete("settings", null, null)

            val pairs = mapOf(
                "group_name" to settings.groupName,
                "president_name" to settings.presidentName,
                "monthly_amount" to settings.monthlyAmount.toString(),
                "start_ym" to settings.startYm.toString()
            )
            for ((k, v) in pairs) {
                val cv = ContentValues().apply {
                    put("key", k)
                    put("value", v)
                }
                db.insert("settings", null, cv)
            }

            for (m in members) {
                val cv = ContentValues().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("husband_name", m.husbandName)
                    put("phone", m.phone)
                    put("photo_base64", m.photoBase64)
                    put("join_ym", m.joinYm)
                    put("is_active", if (m.isActive) 1 else 0)
                }
                db.insert("members", null, cv)
            }

            for (p in payments) {
                val pCv = ContentValues().apply {
                    put("id", p.id)
                    put("member_id", p.memberId)
                    put("amount", p.amount)
                    put("months_count", p.monthsCount)
                    put("paid_date", p.paidDate)
                    put("note", p.note)
                    put("created_at", p.createdAt)
                }
                db.insert("payments", null, pCv)
                for (ym in p.coveredMonths) {
                    val pmCv = ContentValues().apply {
                        put("payment_id", p.id)
                        put("member_id", p.memberId)
                        put("ym", ym)
                        put("paid_date", p.paidDate)
                    }
                    db.insertWithOnConflict("payment_months", null, pmCv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
