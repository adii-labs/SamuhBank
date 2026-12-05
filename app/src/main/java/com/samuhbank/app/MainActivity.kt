package com.samuhbank.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.samuhbank.app.data.BackupManager
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MonthUtil
import com.samuhbank.app.data.SamuhDatabase
import com.samuhbank.app.ui.AddEditMemberDialog
import com.samuhbank.app.ui.DashboardScreen
import com.samuhbank.app.ui.MemberDetailScreen
import com.samuhbank.app.ui.RecordPaymentDialog
import com.samuhbank.app.ui.RegisterScreen
import com.samuhbank.app.ui.SamuhBankTheme
import com.samuhbank.app.ui.SamuhColors
import com.samuhbank.app.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = SamuhDatabase(applicationContext)
        setContent {
            SamuhBankTheme {
                SamuhBankApp(db = db)
            }
        }
    }
}

@Composable
private fun SamuhBankApp(db: SamuhDatabase) {
    val context = LocalContext.current

    // Trigger refresh whenever DB mutates
    var refreshKey by remember { mutableIntStateOf(0) }
    var currentTab by remember { mutableIntStateOf(0) } // 0=Hisaab, 1=Mahina, 2=Backup/Settings
    var selectedYm by remember { mutableIntStateOf(MonthUtil.currentYm()) }
    var activeMemberId by remember { mutableStateOf<Long?>(null) }

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var payingMember by remember { mutableStateOf<Member?>(null) }
    var backupStatusMsg by remember { mutableStateOf<String?>(null) }

    val settings = remember(refreshKey) { db.getSettings() }
    val summaries = remember(refreshKey) { db.getAllMemberSummaries() }
    val registerEntries = remember(refreshKey, selectedYm) { db.getMonthRegister(selectedYm) }

    // SAF Export Backup Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val res = BackupManager.exportBackupToUri(context, db, uri)
            val msg = res.getOrElse { "Backup fail hua: ${it.message}" }
            backupStatusMsg = msg
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    // SAF Import Backup Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = BackupManager.importBackupFromUri(context, db, uri)
            val msg = res.getOrElse { "Restore fail hua: ${it.message}" }
            backupStatusMsg = msg
            if (res.isSuccess) {
                activeMemberId = null
                refreshKey++
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    val selectedSummary = remember(refreshKey, activeMemberId) {
        activeMemberId?.let { id -> summaries.find { it.member.id == id } }
    }

    Scaffold(
        containerColor = SamuhColors.BgDark,
        bottomBar = {
            if (selectedSummary == null) {
                NavigationBar(
                    containerColor = SamuhColors.CardDark,
                    contentColor = SamuhColors.TextPrimary
                ) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0 },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Hisaab") },
                        label = { Text("Hisaab") },
                        colors = navItemColors()
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Mahina") },
                        label = { Text("Mahina") },
                        colors = navItemColors()
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Backup") },
                        label = { Text("Backup") },
                        colors = navItemColors()
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedSummary != null) {
                val memberPayments = remember(refreshKey, selectedSummary.member.id) {
                    db.getPaymentsForMember(selectedSummary.member.id)
                }
                MemberDetailScreen(
                    settings = settings,
                    summary = selectedSummary,
                    payments = memberPayments,
                    onBack = { activeMemberId = null },
                    onAddPayment = { payingMember = selectedSummary.member },
                    onEditMember = { editingMember = it },
                    onDeleteMember = { id ->
                        db.deleteMember(id)
                        activeMemberId = null
                        refreshKey++
                        Toast.makeText(context, "Member delete ho gaya", Toast.LENGTH_SHORT).show()
                    },
                    onDeletePayment = { paymentId ->
                        db.deletePayment(paymentId)
                        refreshKey++
                        Toast.makeText(context, "Payment entry delete ho gayi", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                when (currentTab) {
                    0 -> DashboardScreen(
                        settings = settings,
                        summaries = summaries,
                        onMemberClick = { activeMemberId = it.id },
                        onQuickPayClick = { payingMember = it },
                        onAddMemberClick = { showAddMemberDialog = true }
                    )
                    1 -> RegisterScreen(
                        settings = settings,
                        selectedYm = selectedYm,
                        entries = registerEntries,
                        onChangeMonth = { selectedYm = it },
                        onMemberClick = { activeMemberId = it.id },
                        onQuickPayClick = { payingMember = it }
                    )
                    2 -> SettingsScreen(
                        settings = settings,
                        statusMessage = backupStatusMsg,
                        onExportBackup = {
                            exportLauncher.launch("SamuhBank_Backup_${MonthUtil.todayIso()}.json")
                        },
                        onImportBackup = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onSaveSettings = { updated ->
                            db.saveSettings(updated)
                            refreshKey++
                            backupStatusMsg = "Settings save ho gayi!"
                            Toast.makeText(context, "Settings save ho gayi!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // Add Member Dialog
    if (showAddMemberDialog) {
        AddEditMemberDialog(
            initialMember = null,
            defaultJoinYm = settings.startYm,
            onDismiss = { showAddMemberDialog = false },
            onSave = { name, phone, photo, joinYm ->
                db.addMember(name, phone, photo, joinYm)
                showAddMemberDialog = false
                refreshKey++
                Toast.makeText(context, "$name add ho gaye!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Edit Member Dialog
    editingMember?.let { m ->
        AddEditMemberDialog(
            initialMember = m,
            defaultJoinYm = settings.startYm,
            onDismiss = { editingMember = null },
            onSave = { name, phone, photo, joinYm ->
                db.updateMember(m.copy(name = name, phone = phone, photoBase64 = photo, joinYm = joinYm))
                editingMember = null
                refreshKey++
                Toast.makeText(context, "Member update ho gaya!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Record Payment Dialog (FIFO)
    payingMember?.let { m ->
        RecordPaymentDialog(
            member = m,
            settings = settings,
            previewMonthsProvider = { count -> db.previewNextUnpaidMonths(m, count) },
            onDismiss = { payingMember = null },
            onConfirm = { monthsCount, paidDate, note ->
                val paidMonths = db.recordPaymentFifo(m, monthsCount, paidDate, note)
                payingMember = null
                refreshKey++
                val coveredStr = paidMonths.joinToString(", ") { MonthUtil.formatYm(it) }
                Toast.makeText(context, "Jama ho gaya: $coveredStr", Toast.LENGTH_LONG).show()
            }
        )
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = SamuhColors.Emerald,
    selectedTextColor = SamuhColors.Emerald,
    unselectedIconColor = SamuhColors.TextSecondary,
    unselectedTextColor = SamuhColors.TextSecondary,
    indicatorColor = SamuhColors.Emerald.copy(alpha = 0.16f)
)
