package com.fingrad.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InsertChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fingrad.app.FinanceActions
import com.fingrad.app.FinanceViewModel
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.domain.Category
import com.fingrad.app.ui.add.AddTransactionSheet
import com.fingrad.app.ui.bills.BillsScreen
import com.fingrad.app.ui.crypto.CryptoScreen
import com.fingrad.app.ui.debts.DebtsScreen
import com.fingrad.app.ui.goals.GoalsScreen
import com.fingrad.app.ui.history.HistoryScreen
import com.fingrad.app.ui.home.HomeScreen
import com.fingrad.app.ui.loans.LoansScreen
import com.fingrad.app.ui.onboarding.OnboardingScreen
import com.fingrad.app.ui.settings.SettingsScreen
import com.fingrad.app.ui.stats.StatsScreen
import com.fingrad.app.ui.theme.FinGradTheme
import com.fingrad.app.ui.theme.LocalDarkTheme
import com.fingrad.app.ui.theme.Palette
import com.fingrad.app.ui.wallet.WalletScreen
import java.time.LocalDate

/** "Today" can be overridden for previews and screenshot tests. */
val LocalToday = staticCompositionLocalOf<LocalDate> { LocalDate.now() }

/** Request to open the add/edit sheet. */
data class AddRequest(
    val editing: TxEntity? = null,
    val income: Boolean = false,
    val category: Category? = null,
    val amount: Long = 0,
)

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val WALLET = "wallet"
    const val GOALS = "goals"
    const val LOANS = "loans"
    const val DEBTS = "debts"
    const val CRYPTO = "crypto"
    const val BILLS = "bills"
    const val SETTINGS = "settings"
}

private data class Tab(val route: String, val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Главная", Icons.Rounded.Home),
    Tab(Routes.HISTORY, "История", Icons.AutoMirrored.Rounded.ReceiptLong),
    Tab(Routes.STATS, "Статистика", Icons.Rounded.InsertChart),
    Tab(Routes.WALLET, "Капитал", Icons.Rounded.AccountBalanceWallet),
)

@Composable
fun FinGradRoot(vm: FinanceViewModel) {
    val data by vm.state.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val d = data ?: return
    FinGradTheme(d.settings.theme) {
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(vm) {
            vm.messages.collect { m ->
                val r = snackbar.showSnackbar(m.text, m.actionLabel, duration = SnackbarDuration.Short)
                if (r == SnackbarResult.ActionPerformed) m.action?.invoke()
            }
        }
        if (!d.settings.onboarded) {
            OnboardingScreen(d.settings, onDone = vm::saveSettings)
        } else {
            MainScaffold(d, vm, refreshing, snackbar)
        }
    }
}

@Composable
fun MainScaffold(
    data: FinanceData,
    actions: FinanceActions,
    refreshing: Boolean,
    snackbar: SnackbarHostState,
    nav: NavHostController = rememberNavController(),
    startRoute: String = Routes.HOME,
) {
    var addRequest by remember { mutableStateOf<AddRequest?>(null) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: startRoute
    val showBar = tabs.any { it.route == route }
    val open: (String) -> Unit = { nav.navigate(it) { launchSingleTop = true } }
    val back: () -> Unit = { nav.popBackStack() }
    val onAdd: (AddRequest) -> Unit = { addRequest = it }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            AnimatedVisibility(showBar, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                BottomBar(route, onTab = { r ->
                    nav.navigate(r) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }, onAdd = { addRequest = AddRequest() })
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = startRoute, modifier = Modifier.fillMaxSize()) {
            composable(Routes.HOME) { HomeScreen(data, actions, padding, onAdd, open) }
            composable(Routes.HISTORY) { HistoryScreen(data, padding, onAdd) }
            composable(Routes.STATS) { StatsScreen(data, padding) }
            composable(Routes.WALLET) { WalletScreen(data, padding, open) }
            composable(Routes.GOALS) { GoalsScreen(data, actions, back) }
            composable(Routes.LOANS) { LoansScreen(data, actions, back) }
            composable(Routes.DEBTS) { DebtsScreen(data, actions, back) }
            composable(Routes.CRYPTO) { CryptoScreen(data, actions, refreshing, back) }
            composable(Routes.BILLS) { BillsScreen(data, actions, back) }
            composable(Routes.SETTINGS) { SettingsScreen(data.settings, actions, back) }
        }
    }

    addRequest?.let { req ->
        AddTransactionSheet(
            request = req,
            currency = data.settings.currency,
            onDismiss = { addRequest = null },
            onSave = { actions.saveTx(it) },
            onDelete = { actions.deleteTx(it) },
        )
    }
}

@Composable
private fun BottomBar(route: String, onTab: (String) -> Unit, onAdd: () -> Unit) {
    val dark = LocalDarkTheme.current
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(if (dark) 0.dp else 18.dp, RoundedCornerShape(26.dp), spotColor = Palette.Blue.copy(alpha = 0.35f))
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            tabs.take(2).forEach { TabItem(it, it.route == route, onTab, Modifier.weight(1f)) }
            Spacer(Modifier.weight(0.9f))
            tabs.drop(2).forEach { TabItem(it, it.route == route, onTab, Modifier.weight(1f)) }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(66.dp)
                .shadow(14.dp, CircleShape, spotColor = Palette.Orange)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Palette.Amber, Palette.Orange, Color(0xFFFF4D5E))))
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, "Добавить операцию", tint = Color.White, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
private fun TabItem(tab: Tab, active: Boolean, onTab: (String) -> Unit, modifier: Modifier) {
    val color = if (active) Palette.Blue else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onTab(tab.route) }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(if (active) Palette.Blue.copy(alpha = 0.14f) else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 3.dp),
        ) {
            Icon(tab.icon, tab.title, tint = color, modifier = Modifier.size(24.dp))
        }
        Text(tab.title, color = color, fontSize = 11.sp, fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1)
    }
}

/** Wraps content with providers for tests and previews. */
@Composable
fun PreviewHost(today: LocalDate, dark: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalToday provides today) {
        FinGradTheme(if (dark) com.fingrad.app.data.prefs.ThemeMode.DARK else com.fingrad.app.data.prefs.ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
        }
    }
}
