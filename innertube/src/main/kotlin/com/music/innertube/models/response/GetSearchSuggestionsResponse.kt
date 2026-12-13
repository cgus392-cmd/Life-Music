package com.music.innertube.models.response

import com.music.innertube.models.SearchSuggestionsSectionRenderer
import kotlinx.serialization.Serializable

// 2.2.0 · Búsqueda: searchSuggestionsSectionRenderer opcional para que casillas extra
// en $.contents[0] (sesiones con cuenta/historial) no rompan toda la respuesta (13-12).
@Serializable
data class GetSearchSuggestionsResponse(
    val contents: List<Content>? = null,
) {
    @Serializable
    data class Content(
        val searchSuggestionsSectionRenderer: SearchSuggestionsSectionRenderer? = null,
    )
}
