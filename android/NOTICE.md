# Licencia de la app Android de Fyx

La app Android de Fyx (todo lo que hay en `android/`) se distribuye en conjunto bajo la
**GNU General Public License v3.0** ([`LICENSE`](LICENSE)). La app de escritorio (`desktop/`) no
cambia: sigue con la Mozilla Public License 2.0 del [`LICENSE`](../LICENSE) raíz.

## Código de terceros

- **Mochy Music** — © realidkroo, GPL-3.0 (<https://github.com/realidkroo/Mochy-Music>).
  Hasta el rediseño Arista, el paquete `app.kaze.browser.ui.mochy` tenía componentes de diseño y movimiento
  copiados o adaptados de Mochy (que a su vez viene de ViviMusic y Metrolist, ambos GPL-3.0). Arista los
  reemplazó por código propio (`app.kaze.browser.ui.arista`); las versiones anteriores de Fyx los incluyen.
  Gracias a realidkroo.
- **Z-Sync** — © 2026 Kjell Behrends, licencia MIT (<https://github.com/Kjell6/Z-Sync>).
  El paquete `app.kaze.browser.zsync` (`android/app/src/main/java/app/kaze/browser/zsync/`) está
  adaptado de Z-Sync; la licencia MIT es compatible con la GPL-3.0 y su aviso se conserva en cada archivo.
- **GeckoView** (Mozilla, MPL-2.0) se usa como biblioteca.

## Tipografías

- **Geist** y **Geist Mono** — © 2023 Vercel, SIL Open Font License 1.1
  ([`licencias/OFL-Geist.txt`](licencias/OFL-Geist.txt)). La letra de la interfaz y de los encabezados.
- **Instrument Serif** — © 2022 The Instrument Serif Project Authors, SIL Open Font License 1.1
  ([`licencias/OFL-InstrumentSerif.txt`](licencias/OFL-InstrumentSerif.txt)). La letra de los títulos.
- **Literata** — © 2017 The Literata Project Authors, SIL Open Font License 1.1
  ([`licencias/OFL-Literata.txt`](licencias/OFL-Literata.txt)). La letra del modo Lector.

En `app/src/main/res/font/` van instancias estáticas con solo los caracteres latinos; la OFL permite
modificarlas y distribuirlas junto con el programa.

## El resto del código

El código propio de Fyx conserva su aviso MPL-2.0 en cada archivo. La MPL-2.0 permite combinarlo con
código GPL (la GPL-3.0 es una "Secondary License" de la MPL-2.0, sección 3.3), así que la app
compilada se distribuye bajo GPL-3.0 y esos archivos, por separado, también siguen disponibles bajo MPL-2.0.
