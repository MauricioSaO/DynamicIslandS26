package com.dynamicisland.s26

import com.dynamicisland.s26.util.MeetingLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeetingLinksTest {

    @Test
    fun findsMeetLinkInLocation() {
        val link = MeetingLinks.find("https://meet.google.com/abc-defg-hij", null)
        assertEquals("Meet", link?.provider)
        assertEquals("https://meet.google.com/abc-defg-hij", link?.url)
    }

    @Test
    fun findsZoomSubdomainInDescription() {
        val link = MeetingLinks.find("Sala 3", "Entre pelo link: https://us02web.zoom.us/j/123456?pwd=xyz.")
        assertEquals("Zoom", link?.provider)
        assertEquals("https://us02web.zoom.us/j/123456?pwd=xyz", link?.url)
    }

    @Test
    fun findsTeamsLink() {
        val link = MeetingLinks.find(null, "<https://teams.microsoft.com/l/meetup-join/19%3ameeting>")
        assertEquals("Teams", link?.provider)
    }

    @Test
    fun ignoresLookalikeDomainsAndOtherLinks() {
        assertNull(MeetingLinks.find("https://zoom.us.evil.example/j/1", "https://example.com/agenda"))
        assertNull(MeetingLinks.find("https://notzoom.us/j/1"))
    }

    @Test
    fun returnsNullForBlankText() {
        assertNull(MeetingLinks.find("", null, "   "))
    }
}
