package com.samuhbank.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

data class GroupSettings(
    val groupName: String = "मेरा बचत समूह",
    val presidentName: String = "अध्यक्ष",
    val monthlyAmount: Int = 100,
    val startYm: Int = 202511 // नवंबर 2025
)

data class Member(
    val id: Long = 0,
    val name: String,
    val husbandName: String = "",
    val phone: String = "",
    val photoBase64: String = "",
    val joinYm: Int = 202511,
    val isActive: Boolean = true
)

data class Payment(
    val id: Long = 0,
    val memberId: Long,
    val amount: Int,
    val monthsCount: Int,
    val paidDate: String, // "YYYY-MM-DD" or legacy "Purana Record"
    val note: String = "",
    val coveredMonths: List<Int> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class MemberSummary(
    val member: Member,
    val totalPaidAmount: Int,
    val paidMonths: List<Int>,
    val paidMonthDates: Map<Int, String>,
    val pendingMonths: List<Int>,
    val pendingAmount: Int,
    val advanceMonths: List<Int>,
    val nextUnpaidYm: Int
)

data class MonthRegisterEntry(
    val member: Member,
    val isPaid: Boolean,
    val paidDate: String?,
    val isBeforeJoin: Boolean
)

object MonthUtil {
    private val hindiMonths = arrayOf(
        "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )

    fun currentYm(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 100 + (cal.get(Calendar.MONTH) + 1)
    }

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun nextMonth(ym: Int): Int {
        val y = ym / 100
        val m = ym % 100
        return if (m >= 12) (y + 1) * 100 + 1 else y * 100 + (m + 1)
    }

    fun prevMonth(ym: Int): Int {
        val y = ym / 100
        val m = ym % 100
        return if (m <= 1) (y - 1) * 100 + 12 else y * 100 + (m - 1)
    }

    fun monthsBetweenInclusive(startYm: Int, endYm: Int): List<Int> {
        if (endYm < startYm) return emptyList()
        val result = mutableListOf<Int>()
        var cur = startYm
        var guard = 0
        while (cur <= endYm && guard < 1200) {
            result.add(cur)
            cur = nextMonth(cur)
            guard++
        }
        return result
    }

    fun formatYm(ym: Int): String {
        val y = ym / 100
        val m = (ym % 100).coerceIn(1, 12)
        return "${hindiMonths[m - 1]} $y"
    }

    fun formatDisplayDate(isoDate: String): String {
        if (isoDate.isBlank() || isoDate == "Purana Record" || isoDate == "पुराना रिकॉर्ड") {
            return "पुराना रिकॉर्ड"
        }
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val y = parts[0]
        val m = parts[1].toIntOrNull()?.coerceIn(1, 12) ?: return isoDate
        val d = parts[2].toIntOrNull() ?: return isoDate
        return String.format(Locale.US, "%02d %s %s", d, hindiMonths[m - 1], y)
    }

    fun formatRupees(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }

    fun decodePhotoFromUri(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val original = BitmapFactory.decodeStream(stream) ?: return ""
                val maxSize = 600
                val ratio = minOf(
                    maxSize.toFloat() / original.width,
                    maxSize.toFloat() / original.height,
                    1f
                )
                val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
                val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                if (scaled != original) scaled.recycle()
                original.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
