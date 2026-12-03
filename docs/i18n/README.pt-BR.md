# SnapIndex: Busca em Capturas

> **Busca OCR offline instantânea, chips inteligentes acionáveis e organização editorial para suas capturas de tela — zero anúncios, zero excesso de LLMs, zero login obrigatório.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

O SnapIndex é um aplicativo Android nativo em Kotlin + Jetpack Compose projetado em torno de uma identidade visual de **Fichário Editorial de Cartões** (`io.appfactory.snapindex`). Construído com superfícies quentes Papel jornal claro e Redação escuro, pílulas de entidade em Menta marcador e Índigo elétrico, física tátil de deslizar para arquivar e tipografia aberta integrada (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), ele abre direto no seu fichário de capturas e barra de busca — isolando-se estritamente à sua pasta de Capturas para manter o rolo de câmera organizado.

---

## Principais Recursos: Grátis vs. Pro no Dispositivo

O SnapIndex indexa suas capturas localmente no plano gratuito e inclui um seletor prático em tempo de execução `Free <-> Pro Preview` em **Configurações** para que cada recurso possa ser avaliado sem paywalls.

| Recurso | Plano Grátis | Plano Pro no Dispositivo |
| :--- | :--- | :--- |
| **OCR Incremental Offline e Indexação QR** | Indexador local rápido (Tesseract 5 + ZXing no `foss`; ML Kit integrado no `play`) | Incluído |
| **Busca de Texto Completo e Pastas Automáticas** | Busca instantânea Room **FTS5** em **Recibos**, **Códigos e ingressos**, **Conversas**, **Links**, **Memes** e **Outros** | Incluído + **Busca Semântica no Dispositivo** (índice cosseno leve de 128 dimensões por conceitos/trigramas com motivos da correspondência) |
| **Chips Inteligentes Acionáveis** | Cópia em 1 toque de OTP, promos e rastreios; conectar ao Wi-Fi QR; abrir URLs, telefone, e-mail e eventos | Incluído |
| **Organização do Fichário e Arquivo** | Deslize tátil para arquivar com controles acessíveis de restaurar/excluir (imagens originais intactas) | **Regras de Limpeza Inteligente Automática** (arquiva entradas temporárias de 2FA, rastreio e estacionamento após 7 ou 30 dias) |
| **Extração de Recibos e Despesas** | Visualização filtrada da pasta `Recibos` | Analisador estruturado de **Estabelecimento, Data, Imposto, Total e Moeda** + exportação em 1 toque para **CSV** e **Markdown** |
| **Proteção de Capturas Sensíveis** | Armazenamento estritamente no dispositivo | **Cofre Privado com Biometria** (oculta cartões no cofre do fichário, busca, widget e exportações) |

---

## Garantia de Privacidade e Isolamento de Variantes

O SnapIndex aplica uma separação rigorosa em tempo de compilação entre suas variantes de produto `foss` e `play`:

| Garantia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Internet / Rede** | Zero permissões `INTERNET` ou `ACCESS_NETWORK_STATE` no manifesto mesclado; 100% offline | `INTERNET` mesclada transitivamente pelo Identity Platform Auth Tenant e banco Firestore isolado (`snapindex-screenshot-vault`) exclusivamente para Sincronização na Nuvem opcional |
| **Análises, Anúncios e Rastreadores** | Zero anúncios, zero análises, zero telemetria | Zero anúncios, zero SDKs de publicidade de terceiros |
| **Binários Proprietários / GMS** | Zero Play Services, zero Firebase, zero ML Kit (usa Tesseract 5 + ZXing sob Apache-2.0) | ML Kit Text Recognition v2 integrado, ML Kit Barcode Scanning, Credential Manager e Firebase Auth estritamente em `src/play/` |
| **Backup e Restauração** | Backup e restauração JSON portátil tanto no `foss` quanto no `play` | Backup e restauração JSON portátil + backup criptografado opcional na nuvem |

---

## Superpoderes Nativos do Android

- **Widget de Tela Inicial Jetpack Glance (`SnapIndexWidget`)**: Fixe seu cartão de embarque, ingresso QR ou cupom ativo como um cartão na tela inicial junto com uma barra `Buscar capturas…` em 1 toque.
- **Bloco de Configurações Rápidas (`SnapIndexTileService`)**: Adiciona `Indexar e fixar última captura` ao painel de Configurações Rápidas do Android para indexar e fixar seu print mais recente em um toque.
- **Destino de Compartilhamento Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Compartilhe uma ou várias capturas `image/*` de qualquer galeria, navegador ou app de mensagens direto no SnapIndex para aplicar OCR, extrair chips inteligentes e arquivar na hora.
- **Atalho Estático do App (`shortcuts.xml`)**: Pressione e segure o ícone do app para `Buscar capturas` e ir direto à busca instantânea.

---

## Compilar a partir do Código-Fonte

Requer **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100% código aberto (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Executar testes unitários locais JVM e Robolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Para executar o conjunto completo de análise estática e testes:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licença

O SnapIndex é licenciado sob a [Licença Apache, Versão 2.0](../../LICENSE).
