package com.mindera.instaproducts.feature.maps.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BuildProductUrlUseCaseTest {
    private val useCase = BuildProductUrlUseCase()

    @Test
    fun `builds sainsburys search link`() {
        val url = useCase(ProductRetailer.SAINSBURYS, "Taste the Difference pizza")

        assertEquals(
            "https://www.sainsburys.co.uk/shop/gb/groceries/search?query=Taste+the+Difference+pizza",
            url,
        )
    }

    @Test
    fun `builds argos search link`() {
        val url = useCase(ProductRetailer.ARGOS, "No.1 pistachio gelato")

        assertEquals(
            "https://www.argos.co.uk/search/No.1+pistachio+gelato/",
            url,
        )
    }

    @Test
    fun `url-encodes special characters in the query`() {
        val url = useCase(ProductRetailer.ARGOS, "Café & Croissant")

        assertEquals("https://www.argos.co.uk/search/Caf%C3%A9+%26+Croissant/", url)
    }

    @Test
    fun `rejects blank product name`() {
        assertThrows(IllegalArgumentException::class.java) {
            useCase(ProductRetailer.SAINSBURYS, "   ")
        }
    }
}
