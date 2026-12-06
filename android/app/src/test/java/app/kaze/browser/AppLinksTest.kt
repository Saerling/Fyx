/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser

import app.kaze.browser.engine.AppLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** El "sitio" de una dirección decide si un enlace salta a su app (otro sitio) o se queda en Fyx (el mismo). */
class AppLinksTest {
    @Test
    fun subdominiosSonElMismoSitio() {
        assertEquals(AppLinks.siteOf("m.youtube.com"), AppLinks.siteOf("www.youtube.com"))
        assertEquals("youtube.com", AppLinks.siteOf("music.youtube.com"))
        assertEquals("youtube.com", AppLinks.siteOf("YouTube.com."))
    }

    @Test
    fun dominiosDePaisConservanTresPartes() {
        assertEquals("tienda.com.co", AppLinks.siteOf("www.tienda.com.co"))
        assertEquals("bbc.co.uk", AppLinks.siteOf("news.bbc.co.uk"))
        assertNotEquals(AppLinks.siteOf("a.com.co"), AppLinks.siteOf("b.com.co"))
    }

    @Test
    fun sitiosDistintos() {
        assertNotEquals(AppLinks.siteOf("google.com"), AppLinks.siteOf("youtube.com"))
        assertEquals("", AppLinks.siteOf(null))
    }
}
