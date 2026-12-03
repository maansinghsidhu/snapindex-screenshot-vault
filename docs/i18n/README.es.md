# SnapIndex: Búsqueda de capturas

> **Búsqueda OCR instantánea sin conexión, chips inteligentes accionables y recuerdo editorial para tus capturas — cero anuncios, cero modelos LLM pesados, cero registro obligatorio.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex es una app Android nativa en Kotlin + Jetpack Compose diseñada en torno a una identidad visual de **Mazo editorial de fichas** (`io.appfactory.snapindex`). Construida con superficies cálidas Papel prensa claro y Redacción oscuro, píldoras de entidades en Menta marcador e Índigo eléctrico, física táctil de deslizar para archivar y tipografías abiertas incluidas (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), se abre directamente en tu mazo de capturas y barra de búsqueda — limitándose estrictamente a tu carpeta de Capturas para que tu carrete permanezca ordenado.

---

## Capacidades principales: Gratis vs. Pro en el dispositivo

SnapIndex indexa tus capturas localmente en el nivel gratuito e incluye un práctico selector en tiempo de ejecución `Free <-> Pro Preview` en **Ajustes** para evaluar cada función sin muros de pago.

| Capacidad | Nivel Gratis | Nivel Pro en el dispositivo |
| :--- | :--- | :--- |
| **OCR incremental sin conexión e indexación QR** | Indexador local rápido (Tesseract 5 + ZXing en `foss`; ML Kit integrado en `play`) | Incluido |
| **Búsqueda de texto completo y carpetas automáticas** | Búsqueda instantánea Room **FTS5** en **Recibos**, **Códigos y entradas**, **Chats**, **Enlaces**, **Memes** y **Otros** | Incluido + **Búsqueda semántica en el dispositivo** (índice coseno ligero de 128 dimensiones por conceptos/trigramas con motivos de coincidencia) |
| **Chips de entidades inteligentes accionables** | Copia en 1 toque de OTP, promos y números de seguimiento; unir a Wi-Fi QR; abrir URL, teléfono, correo y eventos | Incluido |
| **Organización del mazo y archivo** | Deslizar táctil para archivar con controles accesibles para restaurar/eliminar (imágenes originales intactas) | **Reglas de purga inteligente por caducidad** (archiva entradas temporales de 2FA, seguimiento y estacionamiento tras 7 o 30 días) |
| **Extracción de recibos y gastos** | Vista filtrada de la carpeta `Recibos` | Analizador estructurado de **Comercio, Fecha, Impuestos, Total y Divisa** + exportación en 1 toque a **CSV** y **Markdown** |
| **Protección de capturas sensibles** | Almacenamiento estrictamente local | **Bóveda privada biométrica** (oculta tarjetas en bóveda del mazo, búsqueda, widget y exportaciones) |

---

## Garantía de privacidad y aislamiento de variantes

SnapIndex impone una separación estricta en tiempo de compilación entre sus variantes de producto `foss` y `play`:

| Garantía | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a internet / red** | Cero permisos `INTERNET` o `ACCESS_NETWORK_STATE` en el manifiesto combinado; 100 % sin conexión | `INTERNET` combinado transitivamente por Identity Platform Auth Tenant y base de datos Firestore aislada (`snapindex-screenshot-vault`) solo para sincronización opcional en la nube |
| **Analíticas, anuncios y rastreadores** | Cero anuncios, cero analíticas, cero telemetría | Cero anuncios, cero SDK publicitarios de terceros |
| **Binarios propietarios / GMS** | Cero Play Services, cero Firebase, cero ML Kit (usa Tesseract 5 + ZXing bajo Apache-2.0) | ML Kit Text Recognition v2 integrado, ML Kit Barcode Scanning, Credential Manager y Firebase Auth estrictamente en `src/play/` |
| **Copia de seguridad y restauración** | Copia y restauración JSON portable tanto en `foss` como en `play` | Copia y restauración JSON portable + respaldo cifrado opcional en la nube |

---

## Superpoderes nativos de Android

- **Widget de inicio Jetpack Glance (`SnapIndexWidget`)**: Fija tu tarjeta de embarque, entrada QR o cupón activo como una ficha en tu pantalla de inicio con una barra `Buscar capturas…` en 1 toque.
- **Mosaico de Ajustes rápidos (`SnapIndexTileService`)**: Añade `Indexar y fijar última captura` al panel de Ajustes rápidos de Android para indexar y fijar tu captura más reciente en un toque.
- **Destino de compartir Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Comparte una o varias capturas `image/*` desde cualquier galería, navegador o app de mensajería directo a SnapIndex para aplicar OCR, extraer chips inteligentes y archivar al instante.
- **Acceso directo estático (`shortcuts.xml`)**: Mantén pulsado el icono del lanzador para `Buscar capturas` y saltar directo a la búsqueda instantánea.

---

## Compilar desde el código fuente

Requiere **JDK 17** y **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100 % código abierto (cero Play Services / Firebase)
./gradlew assembleFossDebug

# Ejecutar pruebas unitarias locales JVM y Robolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Para ejecutar la puerta completa de análisis estático y pruebas:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licencia

SnapIndex está licenciado bajo la [Licencia Apache, versión 2.0](../../LICENSE).
