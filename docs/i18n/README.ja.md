# スナップインデックス (SnapIndex): スクリーンショット検索

> **スクリーンショットの高速オフライン OCR 検索、ワンタップ・スマートチップ、紙面風カード整理 — 広告ゼロ、巨大LLM不要、ログイン強制なし。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

スナップインデックス（SnapIndex、`io.appfactory.snapindex`）は、**エディトリアル・インデックスカード・デッキ（紙面風索引カード）**を軸に設計されたネイティブ Kotlin + Jetpack Compose 製 Android アプリです。温かみのある「ニュースプリント（明）」と「プレスルーム（暗）」のサーフェス、ハイライターミント＆エレクトリックインディゴのエンティティピル、心地よいスワイプ整理の物理挙動、そして同梱のオープンソースフォント（Instrument Serif、Newsreader、IBM Plex Sans、JetBrains Mono）を備え、起動直後からスクショデッキと検索バーへアクセスできます。スキャン対象は Screenshots フォルダのみに厳密限定されるため、カメラロールが散らかることはありません。

---

## 主な機能：Free vs. 端末内 Pro

スナップインデックスは無料プランでもすべてのスクリーンショットをローカルで索引付けします。**設定**画面の `Free <-> Pro プレビュー` 切替スイッチを使えば、課金なしで全機能を体験できます。

| 機能 | Free プラン | 端末内 Pro プラン |
| :--- | :--- | :--- |
| **差分オフライン OCR ＆ QR 索引** | 高速ローカルインデクサ（`foss` は Tesseract 5 + ZXing、`play` は同梱 ML Kit） | 含む |
| **全文検索 ＆ 自動バケット分類** | **レシート**、**コード・チケット**、**チャット**、**リンク**、**ミーム**、**その他**に対する Room **FTS5** 即時検索 | 含む ＋ **端末内セマンティック検索**（一致理由付き 128 次元コンセプト/トライグラム・コサイン索引） |
| **ワンタップ・スマートチップ** | OTP・クーポン・追跡番号のワンタップコピー、Wi-Fi QR 接続、URL・電話・メール・予定の起動 | 含む |
| **デッキ整理 ＆ アーカイブ** | スワイプでアーカイブ、復元・削除コントロール（元画像は変更しません） | **自動期限切れスマート整理ルール**（一時的な 2FA・追跡・駐車券を 7 日または 30 日後に自動アーカイブ） |
| **レシート ＆ 経費抽出** | `レシート` バケットの絞り込み表示 | 構造化された **店舗・日付・税額・合計・通貨** パーサ ＋ ワンタップ **CSV / Markdown** 書き出し |
| **機密スクショの保護** | 端末内のみに厳格保存 | **生体認証ロック付きプライベート保管庫**（デッキ・検索・ウィジェット・書き出しから非表示化） |

---

## プライバシー保証とフレーバー分離

スナップインデックスは、`foss` フレーバーと `play` フレーバーをビルド時に厳格分離しています：

| 保証項目 | `foss` フレーバー（F-Droid / IzzyOnDroid / GitHub） | `play` フレーバー（Google Play） |
| :--- | :--- | :--- |
| **インターネット / 通信アクセス** | マージ済みマニフェストに `INTERNET`・`ACCESS_NETWORK_STATE` 権限ゼロ。100% オフライン | 任意のクラウド同期のためだけに、Identity Platform Auth Tenant ＆ 分離された名前付き Firestore データベース（`snapindex-screenshot-vault`）経由で `INTERNET` を付与 |
| **解析・広告・トラッカー** | 広告ゼロ、解析ゼロ、テレメトリゼロ | 広告ゼロ、サードパーティ広告 SDK ゼロ |
| **プロプライエタリバイナリ / GMS** | Play Services ゼロ、Firebase ゼロ、ML Kit ゼロ（Apache-2.0 の Tesseract 5 + ZXing を使用） | 同梱 ML Kit Text Recognition v2、ML Kit Barcode Scanning、Credential Manager、Firebase Auth を `src/play/` 配下に厳密隔離 |
| **バックアップ ＆ 復元** | ポータブル JSON バックアップ ＆ 復元（`foss` / `play` 共通） | ポータブル JSON バックアップ ＆ 復元 ＋ 任意の暗号化クラウドバックアップ |

---

## Android ネイティブ機能

- **Jetpack Glance ホーム画面ウィジェット（`SnapIndexWidget`）**：有効な搭乗券、QR チケット、クーポンをインデックスカードとしてホーム画面にピン留めし、ワンタップの `スクリーンショットを検索…` バーと並べて表示します。
- **クイック設定タイル（`SnapIndexTileService`）**：Android のクイック設定パネルに「最新スクショを索引＆ピン留め」を追加し、最新のスクリーンショットを1タップで索引付け＆ピン留めします。
- **Android 共有ターゲット（`ACTION_SEND` / `ACTION_SEND_MULTIPLE`）**：ギャラリー、ブラウザ、メッセージアプリから1枚または複数の `image/*` 画像をスナップインデックスへ直接共有し、即座に OCR・スマートチップ抽出・整理を行います。
- **静的アプリショートカット（`shortcuts.xml`）**：ランチャーアイコンを長押しして「スクリーンショットを検索」へ直接ジャンプできます。

---

## ソースからのビルド

**JDK 17** および **Android SDK Platform 35**（`minSdk = 26`、`targetSdk = 35`）が必要です。

```bash
# 100% オープンソースの FOSS デバッグ APK をビルド（Play Services / Firebase ゼロ）
./gradlew assembleFossDebug

# ローカル JVM ＆ Robolectric/Compose 単体テストを実行
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

静的解析とテストゲートを一括実行する場合：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## ライセンス

スナップインデックスは [Apache License, Version 2.0](../../LICENSE) のもとでライセンスされています。
