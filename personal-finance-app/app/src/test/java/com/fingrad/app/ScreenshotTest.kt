package com.fingrad.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.fingrad.app.data.FinanceData
import com.fingrad.app.data.prefs.AppSettings
import com.fingrad.app.data.prefs.ThemeMode
import com.fingrad.app.domain.UtilityKind
import com.fingrad.app.ui.AppNav
import com.fingrad.app.ui.LocalToday
import com.fingrad.app.ui.Routes
import com.fingrad.app.ui.Section
import com.fingrad.app.ui.components.Panel
import com.fingrad.app.ui.onboarding.OnboardingScreen
import com.fingrad.app.ui.theme.FinGradTheme
import com.fingrad.app.ui.utilities.HouseScene
import com.fingrad.app.ui.utilities.MarkStatus
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h2000dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val data = SampleData.build()

    private fun set(content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = true
        compose.setContent {
            CompositionLocalProvider(LocalToday provides SampleData.today) { content() }
        }
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        set(content)
        compose.onRoot().captureRoboImage("../screenshots/$name.png")
    }

    private fun screen(route: String, d: FinanceData = data, theme: ThemeMode = ThemeMode.LIGHT) = @Composable {
        FinGradTheme(theme) {
            AppNav(d, NoActions, false, SnackbarHostState(), rememberNavController(), route)
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun sheet(name: String, route: String) {
        set(screen(route))
        compose.onNodeWithContentDescription("Добавить").performClick()
        compose.mainClock.advanceTimeBy(3000)
        compose.waitForIdle()
        captureScreenRoboImage("../screenshots/$name.png")
    }

    @Test fun home() = shot("01_home", screen(Routes.HOME))
    @Test fun income() = shot("02_income", screen(Section.INCOME.route))
    @Test fun savings() = shot("03_savings", screen(Section.SAVINGS.route))
    @Test fun loans() = shot("04_loans", screen(Section.LOANS.route))
    @Test fun debts() = shot("05_debts", screen(Section.DEBTS.route))
    @Test fun goals() = shot("06_goals", screen(Section.GOALS.route))
    @Test fun utilities() = shot("07_utilities", screen(Section.UTILITIES.route))
    @Test fun spending() = shot("08_spending", screen(Section.SPENDING.route))
    @Test fun birthdays() = shot("09_birthdays", screen(Section.BIRTHDAYS.route))
    @Test fun planner() = shot("10_planner", screen(Section.PLANNER.route))
    @Test fun settings() = shot("11_settings", screen(Routes.SETTINGS))
    @Test fun homeDark() = shot("12_home_dark", screen(Routes.HOME, theme = ThemeMode.DARK))
    @Test fun utilitiesDark() = shot("13_utilities_dark", screen(Section.UTILITIES.route, theme = ThemeMode.DARK))
    @Test fun emptyHome() = shot("14_home_empty", screen(Routes.HOME, FinanceData(AppSettings(onboarded = true))))
    @Test fun onboarding() = shot("15_onboarding") { FinGradTheme(ThemeMode.LIGHT) { OnboardingScreen(AppSettings()) {} } }
    @Test fun loanForm() = sheet("16_loan_form", Section.LOANS.route)
    @Test fun spendForm() = sheet("17_spend_form", Section.SPENDING.route)

    private fun houses(name: String, kinds: List<UtilityKind>) = shot(name) {
        FinGradTheme(ThemeMode.LIGHT) {
            Column(Modifier.padding(16.dp)) {
                kinds.forEach { k ->
                    Panel(Modifier.padding(bottom = 12.dp)) {
                        HouseScene(k, UtilityKind.house.associateWith { MarkStatus.WAITING }, {})
                    }
                }
            }
        }
    }

    @Test fun housesA() = houses("18_house_a", UtilityKind.house.take(5))
    @Test fun housesB() = houses("19_house_b", UtilityKind.house.drop(5))
}
