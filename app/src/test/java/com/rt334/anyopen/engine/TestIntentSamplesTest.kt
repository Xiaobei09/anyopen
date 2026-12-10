package com.rt334.anyopen.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TestIntentSamplesTest {

    @Test
    fun `url input keeps custom schemes verbatim`() {
        assertEquals(
            "magnet:?xt=urn:btih:abc",
            TestIntentSamples.normalizeUrlInput(" magnet:?xt=urn:btih:abc ")
        )
        assertEquals("tel:10086", TestIntentSamples.normalizeUrlInput("tel:10086"))
        assertEquals(
            "mailto:test@example.com",
            TestIntentSamples.normalizeUrlInput("mailto:test@example.com")
        )
        assertEquals("spotify:track:xyz", TestIntentSamples.normalizeUrlInput("spotify:track:xyz"))
    }

    @Test
    fun `url input adds https only for web addresses`() {
        assertEquals("https://github.com", TestIntentSamples.normalizeUrlInput("github.com"))
        assertEquals(
            "https://github.com/repo",
            TestIntentSamples.normalizeUrlInput("github.com/repo")
        )
        assertEquals(
            "https://localhost:8080",
            TestIntentSamples.normalizeUrlInput("localhost:8080")
        )
        assertEquals(
            "https://example.com:8443/path",
            TestIntentSamples.normalizeUrlInput("example.com:8443/path")
        )
        assertEquals(
            "http://example.com",
            TestIntentSamples.normalizeUrlInput("http://example.com")
        )
        assertEquals("", TestIntentSamples.normalizeUrlInput("   "))
    }

    @Test
    fun `scheme samples match their rule token`() {
        assertEquals(
            "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567",
            TestIntentSamples.sampleUrlForScheme("magnet")
        )
        assertEquals("tel:10086", TestIntentSamples.sampleUrlForScheme("tel"))
        assertEquals("http://example.com", TestIntentSamples.sampleUrlForScheme("http"))
        assertEquals("https://example.com", TestIntentSamples.sampleUrlForScheme("https"))
        assertEquals("https://github.com", TestIntentSamples.sampleUrlForScheme("github.com"))
        assertEquals(
            "magnet:?xt=urn:btih:abc",
            TestIntentSamples.sampleUrlForScheme("magnet:?xt=urn:btih:abc")
        )
    }

    @Test
    fun `mime samples use a plausible extension`() {
        assertEquals("png", TestIntentSamples.sampleExtensionForMime("image/png"))
        assertEquals("png", TestIntentSamples.sampleExtensionForMime("image/*"))
        assertEquals("mp4", TestIntentSamples.sampleExtensionForMime("video/*"))
        assertEquals("mp3", TestIntentSamples.sampleExtensionForMime("audio/*"))
        assertEquals("txt", TestIntentSamples.sampleExtensionForMime("text/*"))
        assertEquals("bin", TestIntentSamples.sampleExtensionForMime("*/*"))
    }
}
