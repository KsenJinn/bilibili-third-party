package com.bilipulse.app

import com.bilipulse.app.data.network.WbiSigner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WbiSignerTest {
    @Test
    fun extractKeyFromBiliImageUrl() {
        val url = "https://i0.hdslb.com/bfs/wbi/7cd084941338484aae1ad9425b84077c.png"
        assertEquals("7cd084941338484aae1ad9425b84077c", WbiSigner.extractKey(url))
    }

    @Test
    fun mixinKeyMatchesKnownReferenceVector() {
        val imgKey = "7cd084941338484aae1ad9425b84077c"
        val subKey = "4932caff0ff746eab6f01bf08b70ac45"
        val mixinKey = WbiSigner.getMixinKey(imgKey + subKey)
        assertEquals("ea1db124af3c7062474693fa704f4ff8", mixinKey)
    }

    @Test
    fun signQueryFiltersForbiddenCharsAndAppendsWRid() {
        val imgKey = "7cd084941338484aae1ad9425b84077c"
        val subKey = "4932caff0ff746eab6f01bf08b70ac45"
        val signed = WbiSigner.signQuery(
            params = mapOf("foo" to "114", "bar" to "514", "baz" to "1919810!*'()"),
            imgKey = imgKey,
            subKey = subKey,
            wtsSeconds = 1702204169L
        )
        assertTrue(signed.contains("bar=514"))
        assertTrue(signed.contains("baz=1919810"))
        assertTrue(signed.contains("wts=1702204169"))
        assertTrue(signed.contains("w_rid="))
        val wRid = signed.substringAfter("w_rid=")
        assertEquals(32, wRid.length)
    }
}
