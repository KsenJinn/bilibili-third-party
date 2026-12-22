package com.bilipulse.app

import com.bilipulse.app.data.model.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun formatCountHandlesWanAndYi() {
        assertEquals("520", FormatUtils.formatCount(520))
        assertEquals("1.3萬", FormatUtils.formatCount(12800))
        assertEquals("2.5億", FormatUtils.formatCount(250_000_000L))
    }

    @Test
    fun formatDurationFormatsMinutesAndHours() {
        assertEquals("00:00", FormatUtils.formatDuration(0))
        assertEquals("01:05", FormatUtils.formatDuration(65))
        assertEquals("1:01:01", FormatUtils.formatDuration(3661))
    }

    @Test
    fun fixUrlUpgradesProtocol() {
        assertEquals("https://i0.hdslb.com/a.jpg", FormatUtils.fixUrl("//i0.hdslb.com/a.jpg"))
        assertEquals("https://i0.hdslb.com/b.jpg", FormatUtils.fixUrl("http://i0.hdslb.com/b.jpg"))
        assertEquals("https://i0.hdslb.com/c.jpg", FormatUtils.fixUrl("https://i0.hdslb.com/c.jpg"))
    }

    @Test
    fun stripHtmlTagsRemovesEmHighlights() {
        assertEquals("Kotlin Compose 教學", FormatUtils.stripHtmlTags("<em class=\"keyword\">Kotlin</em> Compose 教學"))
    }

    @Test
    fun parseDurationTextWorksForBothFormats() {
        assertEquals(754, FormatUtils.parseDurationText("12:34"))
        assertEquals(3723, FormatUtils.parseDurationText("1:02:03"))
    }
}
