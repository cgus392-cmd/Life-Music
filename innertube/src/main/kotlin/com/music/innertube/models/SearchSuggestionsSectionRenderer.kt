package com.music.innertube.models

import kotlinx.serialization.Serializable

// 2.2.0 · Búsqueda: campos opcionales y soporte de historySuggestionRenderer (13-12).
@Serializable
data class SearchSuggestionsSectionRenderer(
    val contents: List<Content>? = null,
) {
    @Serializable
    data class Content(
        val searchSuggestionRenderer: SearchSuggestionRenderer? = null,
        val historySuggestionRenderer: SearchSuggestionRenderer? = null,
        val musicResponsiveListItemRenderer: MusicResponsiveListItemRenderer? = null,
    ) {
        @Serializable
        data class SearchSuggestionRenderer(
            val suggestion: Runs? = null,
            val navigationEndpoint: NavigationEndpoint? = null,
        )
    }
}
