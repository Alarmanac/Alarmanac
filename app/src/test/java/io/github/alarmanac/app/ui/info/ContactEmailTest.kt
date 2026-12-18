package io.github.alarmanac.app.ui.info

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactEmailTest {

    @Test
    fun uri_addressesProjectWithEncodedSubject() {
        assertEquals(
            "mailto:alarmanac@gmail.com?subject=Alarmanac%200.3.1",
            contactEmailUri("0.3.1"),
        )
    }
}
