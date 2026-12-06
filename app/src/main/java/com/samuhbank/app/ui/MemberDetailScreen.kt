package com.samuhbank.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.samuhbank.app.data.BackupManager
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MemberSummary
import com.samuhbank.app.data.MonthUtil
import com.samuhbank.app.data.Payment

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberDetailScreen(
    settings: GroupSettings,
    summary: MemberSummary,
    payments: List<Payment>,
    onBack: () -> Unit,
    onAddPayment: () -> Unit,
    onEditMember: (Member) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onDeletePayment: (Long) -> Unit
) {
    val context = LocalContext.current
    var paymentToDelete by remember { mutableStateOf<Payment?>(null) }
    var showDeleteMemberConfirm by remember { mutableStateOf(false) }
    var showPhotoPreview by remember { mutableStateOf(false) }

    val hasPhoto = summary.member.photoBase64.isNotBlank()

    val savePhotoSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri != null && hasPhoto) {
            val res = BackupManager.writeBase64PhotoToUri(context, summary.member.photoBase64, uri)
            val msg = res.getOrElse { "फ़ोटो सेव नहीं हो सकी" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val cleanPhone = remember(summary.member.phone) {
        summary.member.phone.filter { it.isDigit() || it == '+' }
    }

    fun openDialer(number: String) {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        context.startActivity(dialIntent)
    }

    fun placeDirectCall(number: String) {
        try {
            val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
            context.startActivity(callIntent)
        } catch (_: SecurityException) {
            openDialer(number)
        }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (cleanPhone.isNotBlank()) {
            if (granted) placeDirectCall(cleanPhone) else openDialer(cleanPhone)
        }
    }

    val currentYm = remember { MonthUtil.currentYm() }
    val endYm = maxOf(currentYm, summary.paidMonths.maxOrNull() ?: currentYm)
    val allTimelineMonths = remember(summary.member.joinYm, endYm) {
        MonthUtil.monthsBetweenInclusive(summary.member.joinYm, endYm)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "वापस",
                        tint = SamuhColors.TextPrimary
                    )
                }
                Text(
                    text = "सदस्य खाता",
                    color = SamuhColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val text = buildStatementText(settings, summary, payments)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "हिसाब शेयर करें"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "शेयर", tint = SamuhColors.Sky)
                }
                IconButton(onClick = { onEditMember(summary.member) }) {
                    Icon(Icons.Default.Edit, contentDescription = "बदलें", tint = SamuhColors.TextSecondary)
                }
                IconButton(onClick = { showDeleteMemberConfirm = true }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "हटाएँ",
                        tint = SamuhColors.Red.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Member Header Card with clickable photo & Direct Call Button
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .then(
                                if (hasPhoto) Modifier.clickable { showPhotoPreview = true }
                                else Modifier
                            )
                    ) {
                        MemberAvatar(
                            name = summary.member.name,
                            photoBase64 = summary.member.photoBase64,
                            size = 62.dp
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.member.name,
                            color = SamuhColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (summary.member.husbandName.isNotBlank()) {
                            Text(
                                text = "पति: ${summary.member.husbandName}",
                                color = SamuhColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        if (summary.member.phone.isNotBlank()) {
                            Text(
                                text = summary.member.phone,
                                color = SamuhColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = "शुरुआत: ${MonthUtil.formatYm(summary.member.joinYm)}",
                            color = SamuhColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (cleanPhone.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CALL_PHONE
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    placeDirectCall(cleanPhone)
                                } else {
                                    callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SamuhColors.EmeraldBg,
                                contentColor = SamuhColors.Emerald
                            ),
                            border = BorderStroke(1.dp, SamuhColors.Emerald.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "कॉल करें",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "कॉल",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 3 KPI Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard(
                    title = "कुल जमा",
                    value = MonthUtil.formatRupees(summary.totalPaidAmount),
                    valueColor = SamuhColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "जमा माह",
                    value = "${summary.paidMonths.size}",
                    valueColor = SamuhColors.Sky,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "बाकी राशि",
                    value = MonthUtil.formatRupees(summary.pendingAmount),
                    valueColor = if (summary.pendingAmount > 0) SamuhColors.Amber else SamuhColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pending Months Alert Card
        if (summary.pendingMonths.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.AmberBg.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, SamuhColors.Amber.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "बाकी महीने • ${summary.pendingMonths.size} माह • ${MonthUtil.formatRupees(summary.pendingAmount)}",
                            color = SamuhColors.Amber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = summary.pendingMonths.joinToString(", ") { MonthUtil.formatYm(it) },
                            color = SamuhColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Record Payment Button
        item {
            Button(
                onClick = onAddPayment,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "पैसा जमा करें",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Month-by-Month Status Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "हर महीने की स्थिति",
                        color = SamuhColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (ym in allTimelineMonths) {
                            val isPaid = ym in summary.paidMonthDates
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPaid) SamuhColors.EmeraldBg else SamuhColors.RedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPaid) SamuhColors.Emerald.copy(alpha = 0.5f) else SamuhColors.Red.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = "${MonthUtil.formatYm(ym)} ${if (isPaid) "✓" else "•"}",
                                    color = if (isPaid) SamuhColors.Emerald else SamuhColors.Red,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Payment History Header
        item {
            Text(
                text = "जमा इतिहास",
                color = SamuhColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (payments.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Text(
                        text = "अभी तक कोई जमा नहीं है",
                        color = SamuhColors.TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(payments, key = { it.id }) { payment ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = MonthUtil.formatRupees(payment.amount),
                                    color = SamuhColors.Emerald,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "• ${payment.monthsCount} माह",
                                    color = SamuhColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "तारीख: ${MonthUtil.formatDisplayDate(payment.paidDate)}",
                                color = SamuhColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = payment.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) },
                                color = SamuhColors.Sky,
                                fontSize = 12.sp
                            )
                            if (payment.note.isNotBlank()) {
                                Text(
                                    text = "नोट: ${payment.note}",
                                    color = SamuhColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        IconButton(onClick = { paymentToDelete = payment }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "एंट्री हटाएँ",
                                tint = SamuhColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }

    // Full-screen Photo Preview Dialog with Pinch-to-Zoom & Save button
    if (showPhotoPreview && hasPhoto) {
        val bitmap = remember(summary.member.photoBase64) {
            MonthUtil.decodeBase64ToBitmap(summary.member.photoBase64)
        }
        if (bitmap != null) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offsetX by remember { mutableFloatStateOf(0f) }
            var offsetY by remember { mutableFloatStateOf(0f) }

            Dialog(
                onDismissRequest = { showPhotoPreview = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF5050A14))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = summary.member.name,
                                color = SamuhColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            IconButton(
                                onClick = { showPhotoPreview = false },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = SamuhColors.CardElevated,
                                    contentColor = SamuhColors.TextPrimary
                                )
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "बंद करें")
                            }
                        }

                        // Zoomable Image Area
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                                        scale = newScale
                                        if (newScale > 1f) {
                                            offsetX += pan.x
                                            offsetY += pan.y
                                        } else {
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                    }
                                }
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = summary.member.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .graphicsLayer(
                                        scaleX = scale,
                                        scaleY = scale,
                                        translationX = offsetX,
                                        translationY = offsetY
                                    )
                            )
                        }

                        // Bottom Save Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp)
                        ) {
                            Button(
                                onClick = {
                                    val res = BackupManager.saveBase64PhotoToGallery(
                                        context,
                                        summary.member.photoBase64
                                    )
                                    if (res.isSuccess) {
                                        Toast.makeText(
                                            context,
                                            res.getOrNull() ?: "फ़ोटो सेव हो गई",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        savePhotoSafLauncher.launch("SamuhBank_${System.currentTimeMillis()}.jpg")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SamuhColors.Emerald,
                                    contentColor = SamuhColors.BgDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("सेव करें", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm Delete Payment
    paymentToDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            containerColor = SamuhColors.CardDark,
            title = { Text("एंट्री हटाएँ?", color = SamuhColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${MonthUtil.formatRupees(p.amount)} • ${p.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) }} की एंट्री हटानी है?",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePayment(p.id)
                    paymentToDelete = null
                }) {
                    Text("हटाएँ", color = SamuhColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text("नहीं", color = SamuhColors.TextSecondary)
                }
            }
        )
    }

    // Confirm Delete Member
    if (showDeleteMemberConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteMemberConfirm = false },
            containerColor = SamuhColors.CardDark,
            title = { Text("सदस्य हटाएँ?", color = SamuhColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${summary.member.name} और उनका सारा हिसाब हमेशा के लिए हट जाएगा।",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteMemberConfirm = false
                    onDeleteMember(summary.member.id)
                }) {
                    Text("हटाएँ", color = SamuhColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteMemberConfirm = false }) {
                    Text("नहीं", color = SamuhColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
        border = BorderStroke(1.dp, SamuhColors.BorderDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, color = SamuhColors.TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(text = value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun buildStatementText(
    settings: GroupSettings,
    summary: MemberSummary,
    payments: List<Payment>
): String {
    val sb = StringBuilder()
    sb.appendLine("*${settings.groupName} — खाता विवरण*")
    sb.appendLine("सदस्य: ${summary.member.name}")
    if (summary.member.husbandName.isNotBlank()) {
        sb.appendLine("पति: ${summary.member.husbandName}")
    }
    sb.appendLine("शुरुआत: ${MonthUtil.formatYm(summary.member.joinYm)}")
    sb.appendLine("कुल जमा: ${MonthUtil.formatRupees(summary.totalPaidAmount)} • ${summary.paidMonths.size} माह")
    if (summary.pendingMonths.isNotEmpty()) {
        sb.appendLine("बाकी राशि: ${MonthUtil.formatRupees(summary.pendingAmount)} • ${summary.pendingMonths.size} माह")
        sb.appendLine("बाकी महीने: ${summary.pendingMonths.joinToString(", ") { MonthUtil.formatYm(it) }}")
    } else {
        sb.appendLine("बाकी राशि: ₹0 • पूरा जमा")
    }
    if (payments.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("जमा इतिहास:")
        for (p in payments) {
            val months = p.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) }
            sb.appendLine("• ${MonthUtil.formatDisplayDate(p.paidDate)} — ${MonthUtil.formatRupees(p.amount)} • $months")
        }
    }
    return sb.toString().trim()
}
