package com.samuhbank.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MonthRegisterEntry
import com.samuhbank.app.data.MonthUtil

@Composable
fun RegisterScreen(
    settings: GroupSettings,
    selectedYm: Int,
    entries: List<MonthRegisterEntry>,
    onChangeMonth: (Int) -> Unit,
    onMemberClick: (Member) -> Unit,
    onQuickPayClick: (Member) -> Unit
) {
    val activeEntries = entries.filter { !it.isBeforeJoin }
    val paidCount = activeEntries.count { it.isPaid }
    val unpaidCount = activeEntries.size - paidCount
    val canGoPrev = selectedYm > settings.startYm

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Mahina Register",
                color = SamuhColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Har mahine kisne kis tarikh ko jama kiya",
                color = SamuhColors.TextSecondary,
                fontSize = 13.sp
            )
        }

        // Month Navigator Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (canGoPrev) onChangeMonth(MonthUtil.prevMonth(selectedYm)) },
                            enabled = canGoPrev
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Month",
                                tint = if (canGoPrev) SamuhColors.TextPrimary else SamuhColors.BorderDark
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = MonthUtil.formatYm(selectedYm),
                                color = SamuhColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedYm != MonthUtil.currentYm()) {
                                Text(
                                    text = "Aaj ke mahine par jayein",
                                    color = SamuhColors.Sky,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable { onChangeMonth(MonthUtil.currentYm()) }
                                )
                            }
                        }

                        IconButton(onClick = { onChangeMonth(MonthUtil.nextMonth(selectedYm)) }) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Month",
                                tint = SamuhColors.TextPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = SamuhColors.EmeraldBg
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Jama: $paidCount / ${activeEntries.size}",
                                    color = SamuhColors.Emerald,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = MonthUtil.formatRupees(paidCount * settings.monthlyAmount),
                                    color = SamuhColors.TextPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (unpaidCount > 0) SamuhColors.AmberBg else SamuhColors.CardElevated
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Baki: $unpaidCount",
                                    color = if (unpaidCount > 0) SamuhColors.Amber else SamuhColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = MonthUtil.formatRupees(unpaidCount * settings.monthlyAmount),
                                    color = SamuhColors.TextPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Text(
                    text = "Koi member nahi mila. Home tab se members add karein.",
                    color = SamuhColors.TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            items(entries, key = { it.member.id }) { entry ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMemberClick(entry.member) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(
                        1.dp,
                        when {
                            entry.isPaid -> SamuhColors.Emerald.copy(alpha = 0.35f)
                            entry.isBeforeJoin -> SamuhColors.BorderDark
                            else -> SamuhColors.Amber.copy(alpha = 0.35f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MemberAvatar(
                            name = entry.member.name,
                            photoBase64 = entry.member.photoBase64,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.member.name,
                                color = SamuhColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    entry.isPaid -> "Tarikh: ${MonthUtil.formatDisplayDate(entry.paidDate ?: "")}"
                                    entry.isBeforeJoin -> "Is mahine se pehle nahi jude the"
                                    else -> "Is mahine ka jama baki hai"
                                },
                                color = SamuhColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        when {
                            entry.isPaid -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Paid",
                                        tint = SamuhColors.Emerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = MonthUtil.formatRupees(settings.monthlyAmount),
                                        color = SamuhColors.Emerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            entry.isBeforeJoin -> {
                                Text(
                                    text = "—",
                                    color = SamuhColors.TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                            else -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = "Baki",
                                        tint = SamuhColors.Amber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    TextButton(onClick = { onQuickPayClick(entry.member) }) {
                                        Text(
                                            text = "+ Jama",
                                            color = SamuhColors.Amber,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
