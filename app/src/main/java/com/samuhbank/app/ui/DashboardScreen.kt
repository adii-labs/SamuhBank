package com.samuhbank.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MemberSummary
import com.samuhbank.app.data.MonthUtil

@Composable
fun DashboardScreen(
    settings: GroupSettings,
    summaries: List<MemberSummary>,
    onMemberClick: (Member) -> Unit,
    onQuickPayClick: (Member) -> Unit,
    onAddMemberClick: () -> Unit
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0=सभी, 1=बाकी, 2=पूरा
    val currentYm = remember { MonthUtil.currentYm() }

    val totalFund = summaries.sumOf { it.totalPaidAmount }
    val totalPending = summaries.sumOf { it.pendingAmount }
    val pendingMembersCount = summaries.count { it.pendingMonths.isNotEmpty() }
    val paidThisMonthCount = summaries.count { currentYm in it.paidMonthDates }

    val filtered = remember(summaries, filterTab) {
        when (filterTab) {
            1 -> summaries.filter { it.pendingMonths.isNotEmpty() }
                .sortedByDescending { it.pendingMonths.size }
            2 -> summaries.filter { it.pendingMonths.isEmpty() }
            else -> summaries
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.groupName,
                        color = SamuhColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "अध्यक्ष: ${settings.presidentName} • ${MonthUtil.formatYm(currentYm)}",
                        color = SamuhColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onAddMemberClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SamuhColors.Emerald.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "सदस्य जोड़ें",
                        tint = SamuhColors.Emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "सदस्य",
                        color = SamuhColors.Emerald,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Main Total Fund Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.Emerald.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "कुल समूह जमा",
                        color = SamuhColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = MonthUtil.formatRupees(totalFund),
                        color = SamuhColors.Emerald,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = SamuhColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "सदस्य: ${summaries.size}",
                            color = SamuhColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Two-column KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(
                        1.dp,
                        if (totalPending > 0) SamuhColors.Amber.copy(alpha = 0.4f) else SamuhColors.BorderDark
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "आज तक बाकी",
                            color = SamuhColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MonthUtil.formatRupees(totalPending),
                            color = if (totalPending > 0) SamuhColors.Amber else SamuhColors.Emerald,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (pendingMembersCount > 0) "$pendingMembersCount सदस्य बाकी" else "सबका पूरा जमा",
                            color = SamuhColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = MonthUtil.formatYm(currentYm),
                            color = SamuhColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$paidThisMonthCount / ${summaries.size}",
                            color = SamuhColors.Sky,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "जमा हो गया",
                            color = SamuhColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "सभी ${summaries.size}",
                    "बाकी $pendingMembersCount",
                    "पूरा ${summaries.size - pendingMembersCount}"
                )
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterTab == idx,
                        onClick = { filterTab = idx },
                        label = { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SamuhColors.Emerald.copy(alpha = 0.2f),
                            selectedLabelColor = SamuhColors.Emerald,
                            containerColor = SamuhColors.CardDark,
                            labelColor = SamuhColors.TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filterTab == idx,
                            borderColor = SamuhColors.BorderDark,
                            selectedBorderColor = SamuhColors.Emerald
                        )
                    )
                }
            }
        }

        // Empty State
        if (summaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "अभी कोई सदस्य नहीं है",
                            color = SamuhColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onAddMemberClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SamuhColors.Emerald,
                                contentColor = SamuhColors.BgDark
                            )
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("सदस्य जोड़ें", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.member.id }) { summary ->
                MemberSummaryCard(
                    summary = summary,
                    onClick = { onMemberClick(summary.member) },
                    onQuickPay = { onQuickPayClick(summary.member) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun MemberSummaryCard(
    summary: MemberSummary,
    onClick: () -> Unit,
    onQuickPay: () -> Unit
) {
    val hasPending = summary.pendingMonths.isNotEmpty()
    val hasAdvance = summary.advanceMonths.isNotEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
        border = BorderStroke(
            1.dp,
            if (hasPending) SamuhColors.Amber.copy(alpha = 0.35f) else SamuhColors.BorderDark
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemberAvatar(
                name = summary.member.name,
                photoBase64 = summary.member.photoBase64,
                size = 46.dp
            )
            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.member.name,
                    color = SamuhColors.TextPrimary,
                    fontSize = 16.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (summary.member.husbandName.isNotBlank()) {
                    Text(
                        text = "पति: ${summary.member.husbandName}",
                        color = SamuhColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "जमा: ${MonthUtil.formatRupees(summary.totalPaidAmount)} • ${summary.paidMonths.size} माह",
                    color = SamuhColors.TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(5.dp))

                when {
                    hasPending -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SamuhColors.AmberBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = SamuhColors.Amber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${summary.pendingMonths.size} माह बाकी • ${MonthUtil.formatRupees(summary.pendingAmount)}",
                                    color = SamuhColors.Amber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    hasAdvance -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SamuhColors.SkyBg
                        ) {
                            Text(
                                text = "पूरा + ${summary.advanceMonths.size} माह एडवांस",
                                color = SamuhColors.Sky,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SamuhColors.EmeraldBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SamuhColors.Emerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "पूरा जमा",
                                    color = SamuhColors.Emerald,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Box {
                Button(
                    onClick = onQuickPay,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SamuhColors.Emerald,
                        contentColor = SamuhColors.BgDark
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "जमा",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("जमा", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
