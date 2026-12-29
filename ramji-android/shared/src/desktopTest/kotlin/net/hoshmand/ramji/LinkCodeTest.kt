package net.hoshmand.ramji

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LinkCodeTest {
    @Test
    fun `the table code is read from a link or typed text`() {
        for (text in listOf("abcdefghjk", " ABCDEFGHJK ", "https://ramji.hoshmand.net/t/abcdefghjk", "ramji.hoshmand.net/t/abcdefghjk/?x=1"))
            assertEquals("abcdefghjk", Lobby.codeFrom(text), text)
        for (text in listOf("", "abc", "https://ramji.hoshmand.net/", "abcdefghj1", "abcdefghjkm"))
            assertNull(Lobby.codeFrom(text), text)
    }
}
