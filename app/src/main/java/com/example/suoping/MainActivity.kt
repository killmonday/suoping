package com.example.suoping

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.suoping.ui.theme.SuopingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuopingTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Main) }
    
    when (currentScreen) {
        Screen.Main -> {
            MainScreen(
                onNavigateToChangePassword = {
                    currentScreen = Screen.ChangePassword
                },
                onNavigateToDelayLock = {
                    currentScreen = Screen.DelayLock
                },
                onNavigateToPasswordHistory = {
                    currentScreen = Screen.PasswordHistory
                }
            )
        }
        Screen.ChangePassword -> {
            ChangePasswordScreen(
                onBack = {
                    currentScreen = Screen.Main
                },
                onSendResult = { results ->
                    // 可以在这里处理发送结果
                    println("密码修改结果: $results")
                }
            )
        }
        Screen.DelayLock -> {
            DelayLockScreen(
                onBack = {
                    currentScreen = Screen.Main
                },
                onSendResult = { results ->
                    // 可以在这里处理发送结果
                    println("延迟锁屏结果: $results")
                }
            )
        }
        Screen.PasswordHistory -> {
            PasswordHistoryScreen(
                onBack = {
                    currentScreen = Screen.Main
                }
            )
        }
    }
}

sealed class Screen {
    object Main : Screen()
    object ChangePassword : Screen()
    object DelayLock : Screen()
    object PasswordHistory : Screen()
}
