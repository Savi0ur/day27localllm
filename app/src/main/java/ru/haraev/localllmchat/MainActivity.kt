package ru.haraev.localllmchat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import ru.haraev.localllmchat.navigation.NavGraph
import ru.haraev.localllmchat.ui.theme.LocalLlmChatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LocalLlmChatTheme {
                val navController = rememberNavController()
                NavGraph(navController = navController)
            }
        }
    }
}
