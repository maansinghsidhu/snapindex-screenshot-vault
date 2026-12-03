# SnapIndex — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.snapindex`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Processamento de Capturas no Dispositivo
Toda a extração de texto OCR, decodificação QR, indexação semântica de conceitos, análise de recibos e detecção de chips inteligentes de entidades são executadas **100% localmente no seu dispositivo**. Seus arquivos de imagem originais nunca são enviados.

## 2. Acesso à Mídia Estritamente Limitado
O SnapIndex lê apenas sua coleção de **Capturas** (ou imagens que você compartilhar explicitamente no aplicativo). Seu rolo de câmera pessoal e pastas não relacionadas nunca são verificados.

## 3. Zero Anúncios e Zero Rastreadores
O SnapIndex não contém **nenhum SDK de publicidade**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 4. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Cartões indexados, texto OCR, estado do Cofre Privado e backups JSON portáteis permanecem exclusivamente no armazenamento local do dispositivo.

## 5. Sincronização na Nuvem Opcional (Variante `play`)
O login de conta é estritamente opcional. Se você escolher entrar com Google ou E-mail/Senha na compilação do Google Play e tocar em **Sincronizar agora**, apenas os metadados do índice OCR, tags inteligentes, fixações e preferências são armazenados no seu banco Firestore privado e isolado (`snapindex-screenshot-vault`). Você pode sair em um toque ou excluir permanentemente sua conta na nuvem e seus dados sincronizados a qualquer momento em **Configurações**.

## 6. Segurança do Cofre Local e Portabilidade de Dados
- As capturas colocadas no **Cofre Privado** exigem autenticação biométrica ou credencial do dispositivo para visualização e ativam automaticamente a proteção contra captura de tela do Android (`FLAG_SECURE`) enquanto desbloqueadas.
- Exporte ou restaure seu índice a qualquer momento como JSON portátil diretamente em **Configurações**.
- Limpe miniaturas em cache com um toque sem afetar imagens originais ou texto indexado.
- Dúvidas ou solicitações de privacidade: `maanindersinghsidhu@gmail.com`.
