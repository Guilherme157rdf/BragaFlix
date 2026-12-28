package com.ivor.openstream.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ContentStatusTest {
    @Test
    fun mapsEnglishStatuses() {
        assertEquals(ContentStatus.RETURNING, "Returning Series".toContentStatus())
        assertEquals(ContentStatus.IN_PRODUCTION, "In Production".toContentStatus())
        assertEquals(ContentStatus.PLANNED, "Planned".toContentStatus())
        assertEquals(ContentStatus.PILOT, "Pilot".toContentStatus())
        assertEquals(ContentStatus.ENDED, "Ended".toContentStatus())
        assertEquals(ContentStatus.CANCELED, "Canceled".toContentStatus())
        assertEquals(ContentStatus.CANCELED, "Cancelled".toContentStatus())
        assertEquals(ContentStatus.RELEASED, "Released".toContentStatus())
    }

    @Test
    fun mapsPortugueseStatuses() {
        assertEquals(ContentStatus.RETURNING, "Em exibição".toContentStatus())
        assertEquals(ContentStatus.IN_PRODUCTION, "Em produção".toContentStatus())
        assertEquals(ContentStatus.PLANNED, "Planejado".toContentStatus())
        assertEquals(ContentStatus.PILOT, "Piloto".toContentStatus())
        assertEquals(ContentStatus.ENDED, "Finalizado".toContentStatus())
        assertEquals(ContentStatus.CANCELED, "Cancelado".toContentStatus())
        assertEquals(ContentStatus.RELEASED, "Lançado".toContentStatus())
    }

    @Test
    fun ignoresCaseAndWhitespaceAndFallsBackToUnknown() {
        assertEquals(ContentStatus.ENDED, "  ended ".toContentStatus())
        assertEquals(ContentStatus.UNKNOWN, null.toContentStatus())
        assertEquals(ContentStatus.UNKNOWN, "".toContentStatus())
        assertEquals(ContentStatus.UNKNOWN, "Something new".toContentStatus())
    }
}
