package com.samuhbank.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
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

    var refreshKey by remember { mutableIntStateOf(0) }
    var currentTab by remember { mutableIntStateOf(0) } // 0=हिसाब, 1=महीना, 2=सेटिंग
    val tabBackStack = remember { mutableStateListOf<Int>() }
    var selectedYm by remember { mutableIntStateOf(MonthUtil.currentYm()) }
    var activeMemberId by remember { mutableStateOf<Long?>(null) }

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var payingMember by remember { mutableStateOf<Member?>(null) }
    var showAutoRestoreAccessDialog by remember { mutableStateOf(false) }

    fun navigateToTab(target: Int) {
        if (target == currentTab) return
        if (target == 0) {
            tabBackStack.clear()
        } else {
            tabBackStack.remove(currentTab)
            tabBackStack.add(currentTab)
        }
        currentTab = target
    }

    fun onDataChanged() {
        refreshKey++
        BackupManager.triggerAutoBackupAsync(context, db)
    }

    // Startup auto-restore (if fresh install) or initial auto-backup sync
    LaunchedEffect(Unit) {
        if (db.isEmpty()) {
            val restored = BackupManager.tryAutoRestoreIfEmpty(context, db)
            if (restored) {
                refreshKey++
                Toast.makeText(context, "बैकअप से डेटा वापस आ गया", Toast.LENGTH_SHORT).show()
            } else if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                !Environment.isExternalStorageManager() &&
                !BackupManager.isRestorePromptDismissed(context)
            ) {
                showAutoRestoreAccessDialog = true
            }
        } else {
            BackupManager.triggerAutoBackupAsync(context, db)
        }
    }

    // Retry auto-restore on resume (e.g. immediately after user grants All Files Access)
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        if (lifecycleOwner == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && db.isEmpty()) {
                val restored = BackupManager.tryAutoRestoreIfEmpty(context, db)
                if (restored) {
                    showAutoRestoreAccessDialog = false
                    refreshKey++
                    Toast.makeText(context, "बैकअप से डेटा वापस आ गया", Toast.LENGTH_SHORT).show()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Track Android hardware / gesture Back button cleanly
    BackHandler(enabled = activeMemberId != null || currentTab != 0 || tabBackStack.isNotEmpty()) {
        when {
            activeMemberId != null -> activeMemberId = null
            tabBackStack.isNotEmpty() -> {
                currentTab = tabBackStack.removeAt(tabBackStack.lastIndex)
            }
            currentTab != 0 -> currentTab = 0
        }
    }

    val settings = remember(refreshKey) { db.getSettings() }
    val summaries = remember(refreshKey) { db.getAllMemberSummaries() }
    val registerEntries = remember(refreshKey, selectedYm) { db.getMonthRegister(selectedYm) }

    // Manual SAF Export Backup Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val res = BackupManager.exportBackupToUri(context, db, uri)
            val msg = res.getOrElse { "बैकअप नहीं हो सका" }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // Manual SAF Import Backup Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val res = BackupManager.importBackupFromUri(context, db, uri)
            val msg = res.getOrElse { "फ़ाइल सही नहीं है" }
            if (res.isSuccess) {
                activeMemberId = null
                onDataChanged()
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                        onClick = { navigateToTab(0) },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "हिसाब") },
                        label = { Text("हिसाब") },
                        colors = navItemColors()
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { navigateToTab(1) },
                        icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "महीना") },
                        label = { Text("महीना") },
                        colors = navItemColors()
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { navigateToTab(2) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "सेटिंग") },
                        label = { Text("सेटिंग") },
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
                        onDataChanged()
                        Toast.makeText(context, "सदस्य हटा दिया गया", Toast.LENGTH_SHORT).show()
                    },
                    onDeletePayment = { paymentId ->
                        db.deletePayment(paymentId)
                        onDataChanged()
                        Toast.makeText(context, "एंट्री हटा दी गई", Toast.LENGTH_SHORT).show()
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
                        onExportBackup = {
                            exportLauncher.launch("SamuhBank_Backup_${MonthUtil.todayIso()}.json")
                        },
                        onImportBackup = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onSaveSettings = { updated ->
                            db.saveSettings(updated)
                            onDataChanged()
                            Toast.makeText(context, "सेटिंग सेव हो गई", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // One-time prompt on empty fresh install (Android 11+) to unlock automatic backup read
    if (showAutoRestoreAccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showAutoRestoreAccessDialog = false
                BackupManager.dismissRestorePrompt(context)
            },
            containerColor = SamuhColors.CardDark,
            title = {
                Text(
                    text = "पुराना डेटा खोजें?",
                    color = SamuhColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "ऑटो बैकअप फ़ाइल पढ़ने के लिए फ़ाइल अनुमति दें, ताकि डेटा अपने-आप वापस आ जाए।",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAutoRestoreAccessDialog = false
                    try {
                        val intent = Intent(
                            android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        val fallback = Intent(
                            android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                        )
                        context.startActivity(fallback)
                    }
                }) {
                    Text("अनुमति दें", color = SamuhColors.Emerald, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAutoRestoreAccessDialog = false
                    BackupManager.dismissRestorePrompt(context)
                }) {
                    Text("बाद में", color = SamuhColors.TextSecondary)
                }
            }
        )
    }

    // Add Member Dialog
    if (showAddMemberDialog) {
        AddEditMemberDialog(
            initialMember = null,
            defaultJoinYm = settings.startYm,
            onDismiss = { showAddMemberDialog = false },
            onSave = { name, husbandName, phone, photo, joinYm ->
                db.addMember(name, husbandName, phone, photo, joinYm)
                showAddMemberDialog = false
                onDataChanged()
                Toast.makeText(context, "$name जुड़ गईं", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Edit Member Dialog
    editingMember?.let { m ->
        AddEditMemberDialog(
            initialMember = m,
            defaultJoinYm = settings.startYm,
            onDismiss = { editingMember = null },
            onSave = { name, husbandName, phone, photo, joinYm ->
                db.updateMember(
                    m.copy(
                        name = name,
                        husbandName = husbandName,
                        phone = phone,
                        photoBase64 = photo,
                        joinYm = joinYm
                    )
                )
                editingMember = null
                onDataChanged()
                Toast.makeText(context, "जानकारी अपडेट हो गई", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Record Payment Dialog
    payingMember?.let { m ->
        RecordPaymentDialog(
            member = m,
            settings = settings,
            previewMonthsProvider = { count -> db.previewNextUnpaidMonths(m, count) },
            onDismiss = { payingMember = null },
            onConfirm = { monthsCount, paidDate, note ->
                db.recordPaymentFifo(m, monthsCount, paidDate, note)
                payingMember = null
                onDataChanged()
                Toast.makeText(context, "जमा हो गया", Toast.LENGTH_SHORT).show()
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
