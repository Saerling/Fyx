/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser

import androidx.test.core.app.ApplicationProvider
import app.kaze.browser.engine.Logins
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Gecko pide las contraseñas por dominio base: las guardadas en un subdominio deben encontrarse. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoginsTest {
    private val logins = Logins(ApplicationProvider.getApplicationContext())

    @Test fun subdominioCoincideConDominioBase() {
        assertTrue(logins.coincide("https://accounts.google.com", "google.com"))
        assertTrue(logins.coincide("https://www.unal.edu.co", "unal.edu.co"))
        assertTrue(logins.coincide("https://github.com", "github.com"))
        assertTrue(logins.coincide("https://GitHub.com:443", "https://github.com"))
    }

    @Test fun sitiosDistintosNoCoinciden() {
        assertFalse(logins.coincide("https://notgoogle.com", "google.com"))
        assertFalse(logins.coincide("https://google.com.evil.co", "google.com"))
        assertFalse(logins.coincide("", "google.com"))
    }
}
