package com.fingrad.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fingrad.app.FinanceActions
import com.fingrad.app.FinanceViewModel
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.prefs.ThemeMode
import com.fingrad.app.ui.birthdays.BirthdaysScreen
import com.fingrad.app.ui.debts.DebtsScreen
import com.fingrad.app.ui.goals.GoalsScreen
import com.fingrad.app.ui.home.HomeScreen
import com.fingrad.app.ui.income.IncomeScreen
import com.fingrad.app.ui.loans.LoansScreen
import com.fingrad.app.ui.onboarding.OnboardingScreen
import com.fingrad.app.ui.planner.PlannerScreen
import com.fingrad.app.ui.savings.SavingsScreen
import com.fingrad.app.ui.settings.SettingsScreen
import com.fingrad.app.ui.spending.SpendingScreen
import com.fingrad.app.ui.theme.FinGradTheme
import com.fingrad.app.ui.utilities.UtilitiesScreen
import java.time.LocalDate

/** "Today" can be overridden for previews and screenshot tests. */
val LocalToday = staticCompositionLocalOf<LocalDate> { LocalDate.now() }

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
}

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
            AppNav(d, vm, refreshing, snackbar)
        }
    }
}

/** Home is a hub: every section opens on top of it and the back arrow returns to it. */
@Composable
fun AppNav(
    data: FinanceData,
    actions: FinanceActions,
    refreshing: Boolean,
    snackbar: SnackbarHostState,
    nav: NavHostController = rememberNavController(),
    startRoute: String = Routes.HOME,
) {
    val open: (String) -> Unit = { nav.navigate(it) { launchSingleTop = true } }
    val back: () -> Unit = { if (!nav.popBackStack()) nav.navigate(Routes.HOME) }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NavHost(
            nav,
            startDestination = startRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { slideInHorizontally { it / 6 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { it / 6 } + fadeOut() },
        ) {
            composable(Routes.HOME) { HomeScreen(data, actions, open) }
            composable(Section.INCOME.route) { IncomeScreen(data, actions, back) }
            composable(Section.SAVINGS.route) { SavingsScreen(data, actions, refreshing, back) }
            composable(Section.LOANS.route) { LoansScreen(data, actions, back) }
            composable(Section.DEBTS.route) { DebtsScreen(data, actions, back) }
            composable(Section.GOALS.route) { GoalsScreen(data, actions, back) }
            composable(Section.UTILITIES.route) { UtilitiesScreen(data, actions, back) }
            composable(Section.SPENDING.route) { SpendingScreen(data, actions, back) }
            composable(Section.BIRTHDAYS.route) { BirthdaysScreen(data, actions, back) }
            composable(Section.PLANNER.route) { PlannerScreen(data, actions, back) }
            composable(Routes.SETTINGS) { SettingsScreen(data.settings, actions, back) }
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(8.dp),
        )
    }
}

/** Wraps content with providers for tests and previews. */
@Composable
fun PreviewHost(today: LocalDate, dark: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalToday provides today) {
        FinGradTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
        }
    }
}
