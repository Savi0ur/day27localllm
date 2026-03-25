package ru.haraev.localllmchat.navigation

import java.net.URLDecoder
import java.net.URLEncoder

sealed class Screen(val route: String) {
    data object ModelSelection : Screen("model_selection")
    data object Chat : Screen("chat/{modelPath}/{modelName}") {
        fun createRoute(modelPath: String, modelName: String): String {
            val encodedPath = URLEncoder.encode(modelPath, "UTF-8")
            val encodedName = URLEncoder.encode(modelName, "UTF-8")
            return "chat/$encodedPath/$encodedName"
        }

        fun decodePath(encoded: String): String = URLDecoder.decode(encoded, "UTF-8")
        fun decodeName(encoded: String): String = URLDecoder.decode(encoded, "UTF-8")
    }
}
