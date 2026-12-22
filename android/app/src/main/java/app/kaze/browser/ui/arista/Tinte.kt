/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.kaze.browser.ui.arista

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * El color de la página que se está viendo (theme-color o su cabecera), ya filtrado por el ajuste
 * "Color de la página". Lo pone MainActivity; el vidrio de la barra lo mezcla un poco con el suyo.
 */
object TintePagina {
    var color by mutableStateOf<Color?>(null)
}
