package com.samuhbank.app.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    onSave: (name: String, phone: String, photoBase64: String, joinYm: Int) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialMember?.name ?: "") }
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
                text = if (initialMember == null) "Naya Member Jodein" else "Member Edit Karein",
                color = SamuhColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Optional Photo Picker Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MemberAvatar(name = name.ifBlank { "M" }, photoBase64 = photoBase64, size = 54.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        OutlinedButton(
                            onClick = { photoPicker.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SamuhColors.BorderDark)
                        ) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = SamuhColors.Sky,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoBase64.isBlank()) "Photo Chunein (Optional)" else "Photo Badlein",
                                color = SamuhColors.TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                        if (photoBase64.isNotBlank()) {
                            Text(
                                text = "Photo Hatayein",
                                color = SamuhColors.Red,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .padding(top = 4.dp, start = 4.dp)
                                    .clickable { photoBase64 = "" }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member Ka Naam *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number (Optional)") },
                    singleLine = true,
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
                            Text("Shuruat Mahina", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                            Text(
                                MonthUtil.formatYm(joinYm),
                                color = SamuhColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        Row {
                            IconButton(onClick = { joinYm = MonthUtil.prevMonth(joinYm) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Prev", tint = SamuhColors.TextPrimary)
                            }
                            IconButton(onClick = { joinYm = MonthUtil.nextMonth(joinYm) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = SamuhColors.TextPrimary)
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
                        onSave(name.trim(), phone.trim(), photoBase64, joinYm)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Text("Save Karein", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SamuhColors.TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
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
    var isOldUnknownDate by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val previewMonths = remember(member.id, monthsCount) {
        previewMonthsProvider(monthsCount)
    }
    val totalAmount = previewMonths.size * settings.monthlyAmount

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SamuhColors.CardDark,
        title = {
            Column {
                Text(
                    text = "Paisa Jama Karein",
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
                // Quick Month Count Chips
                Text(
                    text = "Kitne Mahine Ka Jama Karna Hai?",
                    color = SamuhColors.TextSecondary,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 6, 12).forEach { count ->
                        FilterChip(
                            selected = monthsCount == count,
                            onClick = { monthsCount = count },
                            label = { Text("$count", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SamuhColors.Emerald.copy(alpha = 0.25f),
                                selectedLabelColor = SamuhColors.Emerald,
                                containerColor = SamuhColors.CardElevated,
                                labelColor = SamuhColors.TextSecondary
                            )
                        )
                    }
                }

                // Stepper + Amount Preview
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
                                    Icon(Icons.Default.Remove, contentDescription = "Minus", tint = SamuhColors.TextPrimary)
                                }
                                Text(
                                    text = "$monthsCount Mahine",
                                    color = SamuhColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { if (monthsCount < 36) monthsCount++ },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Plus", tint = SamuhColors.TextPrimary)
                                }
                            }
                            Text(
                                text = MonthUtil.formatRupees(totalAmount),
                                color = SamuhColors.Emerald,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Auto-FIFO Mahine: ${previewMonths.joinToString(", ") { MonthUtil.formatYm(it) }}",
                            color = SamuhColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Date Picker Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SamuhColors.CardElevated,
                    border = BorderStroke(1.dp, SamuhColors.BorderDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isOldUnknownDate) {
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
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = if (isOldUnknownDate) SamuhColors.TextSecondary else SamuhColors.Sky,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jama Tarikh", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                            Text(
                                text = if (isOldUnknownDate) "Purana Record (Date Unknown)" else MonthUtil.formatDisplayDate(paidDate),
                                color = SamuhColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!isOldUnknownDate) {
                            Text("Badlein", color = SamuhColors.Sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isOldUnknownDate = !isOldUnknownDate }
                ) {
                    Checkbox(
                        checked = isOldUnknownDate,
                        onCheckedChange = { isOldUnknownDate = it },
                        colors = CheckboxDefaults.colors(checkedColor = SamuhColors.Emerald)
                    )
                    Text(
                        text = "Purana record hai (tarikh yaad nahi)",
                        color = SamuhColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional, jaise Cash)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalDate = if (isOldUnknownDate) "Purana Record" else paidDate
                    onConfirm(monthsCount, finalDate, note)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Text("Jama Karein (${MonthUtil.formatRupees(totalAmount)})", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SamuhColors.TextSecondary)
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
