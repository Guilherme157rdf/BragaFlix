package com.ivor.openstream.domain.model

import java.util.Locale

/** TMDB's title status, independent of the language its text was answered in. */
enum class ContentStatus {
    RETURNING,
    IN_PRODUCTION,
    PLANNED,
    PILOT,
    ENDED,
    CANCELED,
    RELEASED,
    UNKNOWN
}

fun String?.toContentStatus(): ContentStatus = when (this?.trim()?.lowercase(Locale.ROOT)) {
    "returning series", "em exibição", "em exibicao", "em andamento", "returning" -> ContentStatus.RETURNING
    "in production", "em produção", "em producao" -> ContentStatus.IN_PRODUCTION
    "planned", "planejado", "planeada" -> ContentStatus.PLANNED
    "pilot", "piloto" -> ContentStatus.PILOT
    "ended", "finalizado", "finalizada", "terminou" -> ContentStatus.ENDED
    "canceled", "cancelled", "cancelado", "cancelada" -> ContentStatus.CANCELED
    "released", "lançado", "lancado", "lançada", "lancada" -> ContentStatus.RELEASED
    else -> ContentStatus.UNKNOWN
}
