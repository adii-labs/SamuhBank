package com.samuhbank.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    fun exportBackupToUri(context: Context, db: SamuhDatabase, uri: Uri): Result<String> {
        return try {
            val settings = db.getSettings()
            val members = db.getAllMembers()
            val payments = db.getAllPaymentsRaw()

            val root = JSONObject().apply {
                put("app", "SamuhBank")
                put("version", 1)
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

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return Result.failure(IllegalStateException("File open nahi ho saki"))

            Result.success("Backup save ho gaya! (${members.size} members, ${payments.size} entries)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importBackupFromUri(context: Context, db: SamuhDatabase, uri: Uri): Result<String> {
        return try {
            val jsonStr = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return Result.failure(IllegalStateException("File read nahi ho saki"))

            val root = JSONObject(jsonStr)
            if (root.optString("app") != "SamuhBank") {
                return Result.failure(IllegalArgumentException("Yeh SamuhBank ki sahi backup file nahi hai"))
            }

            val sObj = root.getJSONObject("settings")
            val settings = GroupSettings(
                groupName = sObj.optString("group_name", "Mera Bachat Samuh"),
                presidentName = sObj.optString("president_name", "Adhyaksh"),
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
            Result.success("Data wapas aa gaya! (${members.size} members, ${payments.size} entries)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
