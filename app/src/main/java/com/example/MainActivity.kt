package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.CategoryEntity
import com.example.data.FinanceFormatters
import com.example.data.FinanceRepository
import com.example.data.IncomeSlot
import com.example.data.PeriodMode
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.pdf.PdfReportGenerator
import com.example.ui.components.CategoryEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportPdfDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.FinanceDashboardState
import com.example.viewmodel.FinanceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    OVERVIEW(R.string.nav_overview, Icons.Rounded.Home, Icons.Outlined.Home, "nav_overview"),
    TRANSACTIONS(R.string.nav_transactions, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    CHARTS(R.string.nav_charts, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_charts"),
    CATEGORIES(R.string.nav_categories, Icons.Rounded.Category, Icons.Outlined.Category, "nav_categories"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedApp(
                currentUserId = uid,
                userName = user.displayName,
                userEmail = user.email,
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userName: String?,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FinanceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FinanceViewModel(FinanceRepository(db), currentUserId)
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(AppTab.OVERVIEW) }

    // Back button returns from secondary tabs to Overview
    BackHandler(enabled = activeTab != AppTab.OVERVIEW) {
        activeTab = AppTab.OVERVIEW
    }

    // Modal sheet / dialog states
    var showTransactionSheet by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var sheetInitialSlot by remember { mutableStateOf<IncomeSlot?>(null) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var pendingDeleteTransactionId by remember { mutableStateOf<String?>(null) }

    var showCategorySheet by remember { mutableStateOf(false) }
    var categorySheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDeleteCategoryId by remember { mutableStateOf<String?>(null) }

    var showPdfDialog by remember { mutableStateOf(false) }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var pendingSavePdfMode by remember { mutableStateOf<PeriodMode?>(null) }
    var latestDashboard by remember { mutableStateOf<FinanceDashboardState?>(null) }

    (uiState as? UiState.Success)?.data?.let { latestDashboard = it }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val mode = pendingSavePdfMode
        val dash = latestDashboard
        pendingSavePdfMode = null
        if (uri != null && mode != null && dash != null) {
            isGeneratingPdf = true
            scope.launch {
                try {
                    val title = FinanceFormatters.formatPeriodTitle(dash.anchorDateKey, mode)
                    val (stats, txs) = viewModel.buildExportSnapshot(dash, mode)
                    withContext(Dispatchers.IO) {
                        PdfReportGenerator.generateToUri(
                            context = context,
                            uri = uri,
                            periodMode = mode,
                            periodTitle = title,
                            userEmail = userEmail,
                            stats = stats,
                            transactions = txs,
                        )
                    }
                    showPdfDialog = false
                    viewModel.notifyMessage("PDF report bol úspešne uložený.")
                } catch (e: Exception) {
                    viewModel.notifyMessage(e.localizedMessage ?: "Nepodarilo sa uložiť PDF report.")
                } finally {
                    isGeneratingPdf = false
                }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun openNewTransaction(type: TransactionType, slot: IncomeSlot? = null) {
        editingTransaction = null
        sheetInitialType = type
        sheetInitialSlot = slot
        showTransactionSheet = true
    }

    fun openEditTransaction(tx: TransactionEntity) {
        editingTransaction = tx
        sheetInitialType = tx.parsedType
        sheetInitialSlot = tx.parsedSlot
        showTransactionSheet = true
    }

    fun openNewCategory(type: TransactionType) {
        editingCategory = null
        categorySheetInitialType = type
        showCategorySheet = true
    }

    fun openEditCategory(cat: CategoryEntity) {
        editingCategory = cat
        categorySheetInitialType = cat.parsedType
        showCategorySheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (activeTab == AppTab.OVERVIEW || activeTab == AppTab.TRANSACTIONS) {
                    FloatingActionButton(
                        onClick = { openNewTransaction(TransactionType.EXPENSE) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_transaction_desc),
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val current = uiState) {
                        UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Načítavam vaše financie…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyStateCard(
                                    title = "Nepodarilo sa načítať dáta",
                                    subtitle = current.message,
                                    actionLabel = stringResource(R.string.action_sign_out),
                                    onAction = {
                                        signOutUser(credentialManager, scope)
                                    },
                                )
                            }
                        }

                        is UiState.Success -> {
                            val dash = current.data
                            when (activeTab) {
                                AppTab.OVERVIEW -> OverviewScreen(
                                    state = dash,
                                    userName = userName,
                                    onPeriodModeChange = viewModel::setPeriodMode,
                                    onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                    onNextPeriod = { viewModel.shiftPeriod(1) },
                                    onJumpToday = viewModel::jumpToToday,
                                    onQuickAddExpense = { openNewTransaction(TransactionType.EXPENSE) },
                                    onQuickAddIncome = { slot -> openNewTransaction(TransactionType.INCOME, slot) },
                                    onExportPdf = { showPdfDialog = true },
                                    onOpenCharts = { activeTab = AppTab.CHARTS },
                                    onSeeAllTransactions = { activeTab = AppTab.TRANSACTIONS },
                                    onEditTransaction = ::openEditTransaction,
                                )

                                AppTab.TRANSACTIONS -> TransactionsScreen(
                                    state = dash,
                                    onPeriodModeChange = viewModel::setPeriodMode,
                                    onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                    onNextPeriod = { viewModel.shiftPeriod(1) },
                                    onJumpToday = viewModel::jumpToToday,
                                    onTypeFilterChange = viewModel::setTypeFilter,
                                    onCategoryFilterChange = viewModel::setCategoryFilter,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onAddTransaction = { openNewTransaction(TransactionType.EXPENSE) },
                                    onEditTransaction = ::openEditTransaction,
                                )

                                AppTab.CHARTS -> ChartsScreen(
                                    state = dash,
                                    onPeriodModeChange = viewModel::setPeriodMode,
                                    onPrevPeriod = { viewModel.shiftPeriod(-1) },
                                    onNextPeriod = { viewModel.shiftPeriod(1) },
                                    onJumpToday = viewModel::jumpToToday,
                                    onExportPdf = { showPdfDialog = true },
                                )

                                AppTab.CATEGORIES -> CategoriesScreen(
                                    state = dash,
                                    userEmail = userEmail,
                                    onAddCategory = ::openNewCategory,
                                    onEditCategory = ::openEditCategory,
                                    onExportPdf = { showPdfDialog = true },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Transaction ModalBottomSheet
    val currentDash = latestDashboard
    if (showTransactionSheet && currentDash != null) {
        val defaultDateKey = if (currentDash.periodMode == PeriodMode.DAY) {
            currentDash.anchorDateKey
        } else {
            FinanceFormatters.todayDateKey()
        }
        TransactionEditorSheet(
            categories = currentDash.categories,
            initialType = sheetInitialType,
            initialDateKey = defaultDateKey,
            initialSlot = sheetInitialSlot,
            editingTransaction = editingTransaction,
            isSaving = isSaving,
            onSave = { existingId, type, amountCents, category, dateKey, note, slot ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    type = type,
                    amountCents = amountCents,
                    category = category,
                    dateKey = dateKey,
                    note = note,
                    slot = slot,
                    onDone = {
                        showTransactionSheet = false
                        editingTransaction = null
                    },
                )
            },
            onDelete = { txId ->
                pendingDeleteTransactionId = txId
            },
            onAddCategoryRequest = { type ->
                openNewCategory(type)
            },
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
            },
        )
    }

    // Add / Edit Category ModalBottomSheet
    if (showCategorySheet && currentDash != null) {
        CategoryEditorSheet(
            initialType = categorySheetInitialType,
            editingCategory = editingCategory,
            isSaving = isSaving,
            onSave = { existing, name, type, iconKey, colorHex ->
                val nextSort = (currentDash.categories.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                viewModel.saveCategory(
                    existing = existing,
                    name = name,
                    type = type,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    nextSortOrder = nextSort,
                    onDone = {
                        showCategorySheet = false
                        editingCategory = null
                    },
                )
            },
            onDelete = { catId ->
                pendingDeleteCategoryId = catId
            },
            onDismiss = {
                showCategorySheet = false
                editingCategory = null
            },
        )
    }

    // Delete Transaction Confirmation
    pendingDeleteTransactionId?.let { txId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTransactionId = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteTransactionId = null
                        viewModel.deleteTransaction(txId) {
                            showTransactionSheet = false
                            editingTransaction = null
                        }
                    }
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTransactionId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // Delete Category Confirmation
    pendingDeleteCategoryId?.let { catId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategoryId = null },
            title = { Text(stringResource(R.string.category_delete_title)) },
            text = { Text(stringResource(R.string.category_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCategoryId = null
                        viewModel.deleteCategory(catId) {
                            showCategorySheet = false
                            editingCategory = null
                        }
                    }
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategoryId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // Export PDF Dialog
    if (showPdfDialog && currentDash != null) {
        ExportPdfDialog(
            initialMode = currentDash.periodMode,
            anchorDateKey = currentDash.anchorDateKey,
            isGenerating = isGeneratingPdf,
            onSharePdf = { mode ->
                isGeneratingPdf = true
                scope.launch {
                    try {
                        val title = FinanceFormatters.formatPeriodTitle(currentDash.anchorDateKey, mode)
                        val (stats, txs) = viewModel.buildExportSnapshot(currentDash, mode)
                        val file = withContext(Dispatchers.IO) {
                            PdfReportGenerator.generateToCacheFile(
                                context = context,
                                periodMode = mode,
                                periodTitle = title,
                                userEmail = userEmail,
                                stats = stats,
                                transactions = txs,
                            )
                        }
                        showPdfDialog = false
                        PdfReportGenerator.sharePdfFile(context, file, title)
                    } catch (e: Exception) {
                        viewModel.notifyMessage(e.localizedMessage ?: "Nepodarilo sa vytvoriť PDF report.")
                    } finally {
                        isGeneratingPdf = false
                    }
                }
            },
            onSavePdf = { mode ->
                val title = FinanceFormatters.formatPeriodTitle(currentDash.anchorDateKey, mode)
                pendingSavePdfMode = mode
                savePdfLauncher.launch(PdfReportGenerator.buildFileName(mode, title))
            },
            onDismiss = { showPdfDialog = false },
        )
    }
}
