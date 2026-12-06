package com.samuhbank.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.MonthUtil

@Composable
fun SettingsScreen(
    settings: GroupSettings,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSaveSettings: (GroupSettings) -> Unit
) {
    var groupName by remember(settings.groupName) { mutableStateOf(settings.groupName) }
    var presidentName by remember(settings.presidentName) { mutableStateOf(settings.presidentName) }
    var monthlyAmountText by remember(settings.monthlyAmount) { mutableStateOf(settings.monthlyAmount.toString()) }
    var startYm by remember(settings.startYm) { mutableIntStateOf(settings.startYm) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    val parsedAmount = monthlyAmountText.toIntOrNull()
    val isValid = groupName.trim().isNotEmpty() &&
        presidentName.trim().isNotEmpty() &&
        parsedAmount != null && parsedAmount >= 1
    val hasChanges = groupName.trim() != settings.groupName ||
        presidentName.trim() != settings.presidentName ||
        (parsedAmount != null && parsedAmount != settings.monthlyAmount) ||
        startYm != settings.startYm
    val canSave = isValid && hasChanges

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "सेटिंग",
                color = SamuhColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Group Settings Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "समूह की जानकारी",
                        color = SamuhColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("समूह का नाम") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    OutlinedTextField(
                        value = presidentName,
                        onValueChange = { presidentName = it },
                        label = { Text("अध्यक्ष का नाम") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    OutlinedTextField(
                        value = monthlyAmountText,
                        onValueChange = { monthlyAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("मासिक राशि") },
                        prefix = { Text("₹ ", color = SamuhColors.Emerald) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SamuhColors.CardElevated,
                        border = BorderStroke(1.dp, SamuhColors.BorderDark)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("शुरुआत महीना", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                                Text(
                                    MonthUtil.formatYm(startYm),
                                    color = SamuhColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Row {
                                IconButton(onClick = { startYm = MonthUtil.prevMonth(startYm) }) {
                                    Icon(
                                        Icons.Default.ChevronLeft,
                                        contentDescription = "पिछला",
                                        tint = SamuhColors.TextPrimary
                                    )
                                }
                                IconButton(onClick = { startYm = MonthUtil.nextMonth(startYm) }) {
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = "अगला",
                                        tint = SamuhColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (canSave) {
                                onSaveSettings(
                                    GroupSettings(
                                        groupName = groupName.trim(),
                                        presidentName = presidentName.trim(),
                                        monthlyAmount = parsedAmount!!,
                                        startYm = startYm
                                    )
                                )
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SamuhColors.Indigo,
                            contentColor = SamuhColors.TextPrimary,
                            disabledContainerColor = SamuhColors.CardElevated,
                            disabledContentColor = SamuhColors.TextSecondary.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("सेव करें", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Manual icon-only Backup & Restore row (kept intact alongside live auto-backup)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "डेटा बैकअप",
                        color = SamuhColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(
                            onClick = onExportBackup,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = SamuhColors.CardElevated,
                                contentColor = SamuhColors.Emerald
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = "बैकअप सेव करें",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { showRestoreConfirm = true },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = SamuhColors.CardElevated,
                                contentColor = SamuhColors.Sky
                            ),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = "बैकअप वापस लाएँ",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = SamuhColors.CardDark,
            title = {
                Text(
                    text = "बैकअप वापस लाएँ?",
                    color = SamuhColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "पुरानी बैकअप फ़ाइल चुनने पर अभी का डेटा बदल जाएगा।",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestoreConfirm = false
                    onImportBackup()
                }) {
                    Text("फ़ाइल चुनें", color = SamuhColors.Sky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text("नहीं", color = SamuhColors.TextSecondary)
                }
            }
        )
    }
}
