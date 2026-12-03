package com.fingrad.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.fingrad.app.ui.FinGradRoot

class MainActivity : ComponentActivity() {

    private val vm: FinanceViewModel by viewModels {
        FinanceViewModel.factory((application as FinGradApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { vm.state.value == null }
        enableEdgeToEdge()
        setContent { FinGradRoot(vm) }
    }
}
