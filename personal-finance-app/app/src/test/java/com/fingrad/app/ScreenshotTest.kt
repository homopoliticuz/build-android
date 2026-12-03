package com.fingrad.app

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation.compose.rememberNavController
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.ThemeMode
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.MainScaffold
import com.fingrad.app.ui.Routes
import com.fingrad.app.ui.onboarding.OnboardingScreen
import com.fingrad.app.ui.theme.FinGradTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.ui.AddRequest
import com.fingrad.app.ui.add.AddTransactionSheet
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h2300dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val data = SampleData.build()

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = true
        compose.setContent {
            CompositionLocalProvider(LocalToday provides SampleData.today) { content() }
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("../screenshots/$name.png")
    }

    private fun screen(route: String, d: FinanceData = data, theme: ThemeMode = ThemeMode.LIGHT) = @Composable {
        FinGradTheme(theme) {
            MainScaffold(d, NoActions, false, SnackbarHostState(), rememberNavController(), route)
        }
    }

    @Test fun home() = shot("01_home", screen(Routes.HOME))
    @Test fun history() = shot("02_history", screen(Routes.HISTORY))
    @Test fun stats() = shot("03_stats", screen(Routes.STATS))
    @Test fun wallet() = shot("04_wallet", screen(Routes.WALLET))
    @Test fun goals() = shot("05_goals", screen(Routes.GOALS))
    @Test fun loans() = shot("06_loans", screen(Routes.LOANS))
    @Test fun debts() = shot("07_debts", screen(Routes.DEBTS))
    @Test fun crypto() = shot("08_crypto", screen(Routes.CRYPTO))
    @Test fun bills() = shot("09_bills", screen(Routes.BILLS))
    @Test fun settings() = shot("10_settings", screen(Routes.SETTINGS))
    @Test fun homeDark() = shot("11_home_dark", screen(Routes.HOME, theme = ThemeMode.DARK))
    @Test fun emptyHome() = shot("12_home_empty", screen(Routes.HOME, FinanceData(AppSettings(onboarded = true))))
    @OptIn(ExperimentalRoborazziApi::class)
    @Test fun addSheet() {
        compose.setContent {
            FinGradTheme(ThemeMode.LIGHT) {
                AddTransactionSheet(AddRequest(category = Category.LUNCH, amount = 45_000_00), Currency.UZS, {}, {}, {})
            }
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
        captureScreenRoboImage("../screenshots/14_add.png")
    }

    @Test fun onboarding() = shot("13_onboarding") { FinGradTheme(ThemeMode.LIGHT) { OnboardingScreen(AppSettings()) {} } }
}
