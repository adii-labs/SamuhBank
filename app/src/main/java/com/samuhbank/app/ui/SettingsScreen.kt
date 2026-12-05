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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.MonthUtil

@Composable
fun SettingsScreen(
    settings: GroupSettings,
    statusMessage: String?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onSaveSettings: (GroupSettings) -> Unit
) {
    var groupName by remember(settings.groupName) { mutableStateOf(settings.groupName) }
    var presidentName by remember(settings.presidentName) { mutableStateOf(settings.presidentName) }
    var monthlyAmountText by remember(settings.monthlyAmount) { mutableStateOf(settings.monthlyAmount.toString()) }
    var startYm by remember(settings.startYm) { mutableIntStateOf(settings.startYm) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Backup & Settings",
                color = SamuhColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Apne data ko phone storage mein safe rakhein",
                color = SamuhColors.TextSecondary,
                fontSize = 13.sp
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SamuhColors.EmeraldBg,
                    border = BorderStroke(1.dp, SamuhColors.Emerald)
                ) {
                    Text(
                        text = statusMessage,
                        color = SamuhColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Backup & Restore Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.Sky.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Data Backup & Recovery",
                        color = SamuhColors.Sky,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Backup file (.json) aapke phone ke Downloads ya Documents folder mein save hogi. Agar galti se app delete ho jaye, toh dobara app install karke wahi file select karein — saare members, photos aur hisaab turant wapas aa jayenge.",
                        color = SamuhColors.TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )

                    Button(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SamuhColors.Emerald,
                            contentColor = SamuhColors.BgDark
                        )
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Backup File Save Karein (.json)", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SamuhColors.Sky.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = SamuhColors.Sky)
                        Spacer(Modifier.width(8.dp))
                        Text("Backup File Se Data Wapas Layein", color = SamuhColors.Sky, fontWeight = FontWeight.Bold)
                    }
                }
            }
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
                        text = "Samuh Ki Jankari",
                        color = SamuhColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Samuh Ka Naam") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    OutlinedTextField(
                        value = presidentName,
                        onValueChange = { presidentName = it },
                        label = { Text("Adhyaksh Ka Naam") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = darkFieldColors()
                    )

                    OutlinedTextField(
                        value = monthlyAmountText,
                        onValueChange = { monthlyAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Har Mahine Ki Rashi (₹)") },
                        singleLine = true,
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
                                Text("Samuh Shuruat Mahina", color = SamuhColors.TextSecondary, fontSize = 11.sp)
                                Text(
                                    MonthUtil.formatYm(startYm),
                                    color = SamuhColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                            Row {
                                IconButton(onClick = { startYm = MonthUtil.prevMonth(startYm) }) {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Prev", tint = SamuhColors.TextPrimary)
                                }
                                IconButton(onClick = { startYm = MonthUtil.nextMonth(startYm) }) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = SamuhColors.TextPrimary)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                GroupSettings(
                                    groupName = groupName.trim().ifBlank { "Mera Bachat Samuh" },
                                    presidentName = presidentName.trim().ifBlank { "Adhyaksh" },
                                    monthlyAmount = monthlyAmountText.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                                    startYm = startYm
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SamuhColors.Indigo,
                            contentColor = SamuhColors.TextPrimary
                        )
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Settings Save Karein", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
