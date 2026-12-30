package com.litebrowser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlUtilTest {
    @Test fun domain() = assertEquals("https://example.com/a", UrlUtil.toUrl(" example.com/a "))
    @Test fun fullUrl() = assertEquals("http://x.id", UrlUtil.toUrl("http://x.id"))
    @Test fun search() = assertEquals("https://www.google.com/search?q=cuaca+hari+ini", UrlUtil.toUrl("cuaca hari ini"))
    @Test fun number() = assertEquals("https://www.google.com/search?q=3.14", UrlUtil.toUrl("3.14"))
    @Test fun empty() = assertNull(UrlUtil.toUrl("  "))
}
