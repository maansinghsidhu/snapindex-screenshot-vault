# SnapIndex — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.snapindex`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Procesamiento de capturas en el dispositivo
Toda la extracción de texto OCR, decodificación QR, indexación semántica de conceptos, análisis de recibos y detección de chips inteligentes de entidades se ejecutan **100 % localmente en tu dispositivo**. Tus archivos de imagen de capturas originales nunca se suben.

## 2. Acceso multimedia estrictamente limitado
SnapIndex solo lee tu colección de **Capturas** (o las imágenes que compartas explícitamente en la aplicación). Tu carrete de cámara personal y las carpetas no relacionadas nunca se escanean.

## 3. Cero anuncios y cero rastreadores
SnapIndex no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 4. Modo sin conexión de código abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**. Las tarjetas indexadas, el texto OCR, el estado de la Bóveda privada y las copias JSON portables permanecen exclusivamente en el almacenamiento local del dispositivo.

## 5. Sincronización en la nube opcional (Variante `play`)
El inicio de sesión de cuenta es estrictamente opcional. Si eliges iniciar sesión con Google o Correo/Contraseña en la compilación de Google Play y tocas **Sincronizar ahora**, solo se guardan los metadatos del índice OCR, etiquetas inteligentes, fijaciones y preferencias en tu base de datos privada y aislada de Firestore (`snapindex-screenshot-vault`). Puedes cerrar sesión en un toque o eliminar permanentemente tu cuenta en la nube y tus datos sincronizados en cualquier momento desde **Ajustes**.

## 6. Seguridad de la Bóveda local y portabilidad de datos
- Las capturas colocadas en la **Bóveda privada** requieren autenticación biométrica o credencial del dispositivo para verse y activan automáticamente la protección contra capturas de pantalla de Android (`FLAG_SECURE`) mientras están desbloqueadas.
- Exporta o restaura tu índice en cualquier momento como JSON portable directamente desde **Ajustes**.
- Limpia las miniaturas en caché con un toque sin afectar a las imágenes originales ni al texto indexado.
- Consultas o solicitudes de privacidad: `maanindersinghsidhu@gmail.com`.
