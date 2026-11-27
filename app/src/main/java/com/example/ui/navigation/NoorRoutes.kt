package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface NoorRoute {
    @Serializable
    data object Splash : NoorRoute

    @Serializable
    data object Home : NoorRoute

    @Serializable
    data class DuaLibrary(val initialCategoryId: String? = null) : NoorRoute

    @Serializable
    data class DuaDetails(val duaId: String) : NoorRoute

    @Serializable
    data class Reciters(
        val fromSelectionFlow: Boolean = false,
        val duaId: String? = null,
    ) : NoorRoute

    @Serializable
    data object Studio : NoorRoute

    @Serializable
    data object SyncEditor : NoorRoute

    @Serializable
    data object Export : NoorRoute

    @Serializable
    data object Projects : NoorRoute

    @Serializable
    data object Templates : NoorRoute

    @Serializable
    data object Settings : NoorRoute
}
