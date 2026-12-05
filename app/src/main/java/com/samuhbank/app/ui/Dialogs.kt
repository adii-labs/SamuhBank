package com.samuhbank.app.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MonthUtil
import java.util.Calendar
import java.util.Locale

@Composable
fun AddEditMemberDialog(
    initialMember: Member?,
    defaultJoinYm: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, husbandName: String, phone: String, photoBase64: String, joinYm: Int) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialMember?.name ?: "") }
    var husbandName by remember { mutableStateOf(initialMember?.husbandName ?: "") }
    var phone by remember { mutableStateOf(initialMember?.phone ?: "") }
    var photoBase64 by remember { mutableStateOf(initialMember?.photoBase64 ?: "") }
    var joinYm by remember { mutableIntStateOf(initialMember?.joinYm ?: defaultJoinYm) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val encoded = MonthUtil.decodePhotoFromUri(context, uri)
            if (encoded.isNotBlank()) photoBase64 = encoded
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SamuhColors.CardDark,
        title = {
            Text(
                text = if (initialMember == null) "नया सदस्य" else "सदस्य बदलें",
                color = SamuhColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Photo Picker Row with clean corner × badge when photo is selected
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(62.dp)) {
                        Box(modifier = Modifier.align(Alignment.Center)) {
                            MemberAvatar(
                                name = name.ifBlank { "सदस्य" },
                                photoBase64 = photoBase64,
                                size = 56.dp
                            )
                        }
                        if (photoBase64.isNotBlank()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(SamuhColors.CardElevated)
                                    .border(1.dp, SamuhColors.TextSecondary.copy(alpha = 0.7f), CircleShape)
                                    .clickable { photoBase64 = "" }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "फोटो हटाएँ",
                                    tint = SamuhColors.TextPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = { photoPicker.launch("image/*") },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SamuhColors.BorderDark)
                    ) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = SamuhColors.Sky,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (photoBase64.isBlank()) "फोटो चुनें" else "फोटो बदलें",
                            color = SamuhColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("सदस्य का नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )

                OutlinedTextField(
                    value = husbandName,
                    onValueChange = { husbandName = it },
                    label = { Text("पति का नाम") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("मोबाइल नंबर") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )

                // Joining Month Stepper
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SamuhColors.CardElevated,
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("शुरुआत महीना", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                            Text(
                                MonthUtil.formatYm(joinYm),
                                color = SamuhColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Row {
                            IconButton(onClick = { joinYm = MonthUtil.prevMonth(joinYm) }) {
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = "पिछला",
                                    tint = SamuhColors.TextPrimary
                                )
                            }
                            IconButton(onClick = { joinYm = MonthUtil.nextMonth(joinYm) }) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "अगला",
                                    tint = SamuhColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onSave(name.trim(), husbandName.trim(), phone.trim(), photoBase64, joinYm)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("सेव करें", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें", color = SamuhColors.TextSecondary)
            }
        }
    )
}

@Composable
fun RecordPaymentDialog(
    member: Member,
    settings: GroupSettings,
    previewMonthsProvider: (Int) -> List<Int>,
    onDismiss: () -> Unit,
    onConfirm: (monthsCount: Int, paidDate: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var monthsCount by remember { mutableIntStateOf(1) }
    var paidDate by remember { mutableStateOf(MonthUtil.todayIso()) }
    var note by remember { mutableStateOf("") }

    val previewMonths = remember(member.id, monthsCount) {
        previewMonthsProvider(monthsCount)
    }
    val totalAmount = previewMonths.size * settings.monthlyAmount
    val monthScrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SamuhColors.CardDark,
        title = {
            Column {
                Text(
                    text = "पैसा जमा करें",
                    color = SamuhColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = member.name,
                    color = SamuhColors.Emerald,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Quick 1 to 5 month selector in a single clean row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { count ->
                        val selected = monthsCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { monthsCount = count },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SamuhColors.Emerald.copy(alpha = 0.24f) else SamuhColors.CardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) SamuhColors.Emerald else SamuhColors.BorderDark
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$count",
                                    color = if (selected) SamuhColors.Emerald else SamuhColors.TextSecondary,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Stepper + Total + Hindi Month-by-Month Scrollable Box with visible scrollbar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SamuhColors.CardElevated,
                    border = BorderStroke(1.dp, SamuhColors.Emerald.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (monthsCount > 1) monthsCount-- },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = "कम करें",
                                        tint = SamuhColors.TextPrimary
                                    )
                                }
                                Text(
                                    text = "$monthsCount माह",
                                    color = SamuhColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = { if (monthsCount < 36) monthsCount++ },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = "बढ़ाएँ",
                                        tint = SamuhColors.TextPrimary
                                    )
                                }
                            }
                            Text(
                                text = MonthUtil.formatRupees(totalAmount),
                                color = SamuhColors.Emerald,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (previewMonths.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = SamuhColors.BorderDark)
                            Spacer(Modifier.height(6.dp))

                            val showScrollbar = monthScrollState.maxValue > 0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 150.dp)
                                    .drawWithContent {
                                        drawContent()
                                        val maxScroll = monthScrollState.maxValue
                                        if (maxScroll > 0) {
                                            val barWidth = 3.5.dp.toPx()
                                            val viewportHeight = size.height
                                            val totalHeight = viewportHeight + maxScroll
                                            val thumbHeight = (viewportHeight * (viewportHeight / totalHeight))
                                                .coerceAtLeast(22.dp.toPx())
                                            val scrollFraction = monthScrollState.value.toFloat() / maxScroll.toFloat()
                                            val thumbTop = scrollFraction * (viewportHeight - thumbHeight)
                                            val x = size.width - barWidth

                                            drawRoundRect(
                                                color = SamuhColors.BorderDark.copy(alpha = 0.8f),
                                                topLeft = Offset(x, 0f),
                                                size = Size(barWidth, viewportHeight),
                                                cornerRadius = CornerRadius(barWidth, barWidth)
                                            )
                                            drawRoundRect(
                                                color = SamuhColors.Sky.copy(alpha = 0.85f),
                                                topLeft = Offset(x, thumbTop),
                                                size = Size(barWidth, thumbHeight),
                                                cornerRadius = CornerRadius(barWidth, barWidth)
                                            )
                                        }
                                    }
                                    .verticalScroll(monthScrollState)
                                    .padding(end = if (showScrollbar) 10.dp else 0.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                previewMonths.forEach { ym ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(SamuhColors.CardDark.copy(alpha = 0.65f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = MonthUtil.formatYm(ym),
                                            color = SamuhColors.Sky,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = MonthUtil.formatRupees(settings.monthlyAmount),
                                            color = SamuhColors.TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Date Picker Row with Icon instead of text
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SamuhColors.CardElevated,
                    border = BorderStroke(1.dp, SamuhColors.BorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val cal = Calendar.getInstance()
                            val parts = paidDate.split("-")
                            val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
                            val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
                            val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                            DatePickerDialog(context, { _, year, month, day ->
                                paidDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                            }, y, m, d).show()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = SamuhColors.Sky,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("जमा तारीख", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                            Text(
                                text = MonthUtil.formatDisplayDate(paidDate),
                                color = SamuhColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SamuhColors.SkyBg.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditCalendar,
                                contentDescription = "तारीख बदलें",
                                tint = SamuhColors.Sky,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Clean Note Input with literal "नोट..." placeholder
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("नोट...", color = SamuhColors.TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(monthsCount, paidDate, note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("जमा करें • ${MonthUtil.formatRupees(totalAmount)}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("रद्द करें", color = SamuhColors.TextSecondary)
            }
        }
    )
}

@Composable
fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SamuhColors.TextPrimary,
    unfocusedTextColor = SamuhColors.TextPrimary,
    focusedBorderColor = SamuhColors.Emerald,
    unfocusedBorderColor = SamuhColors.BorderDark,
    focusedLabelColor = SamuhColors.Emerald,
    unfocusedLabelColor = SamuhColors.TextSecondary,
    cursorColor = SamuhColors.Emerald
)
