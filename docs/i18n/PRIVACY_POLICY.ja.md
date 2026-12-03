# スナップインデックス (SnapIndex) — プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージ ID:** `io.appfactory.snapindex`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内でのスクリーンショット処理
OCR テキスト抽出、QR デコード、セマンティック概念の索引付け、レシート解析、スマートエンティティチップの検出はすべて**お使いの端末上で 100% ローカル実行**されます。元のスクリーンショット画像ファイルがアップロードされることは一切ありません。

## 2. 厳格に限定されたメディアアクセス
スナップインデックスは **Screenshots** コレクション（またはアプリへ明示的に共有された画像）のみを読み取ります。個人のカメラロールや無関係なフォルダをスキャンすることはありません。

## 3. 広告ゼロ・トラッカーゼロ
スナップインデックスには**広告 SDK**、**行動解析**、**サードパーティのトラッキングライブラリ**は一切含まれていません。

## 4. オープンソース・オフラインモード（`foss` フレーバー）
オープンソースの `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releases で配布）は **`INTERNET` 権限を一切宣言していません**。索引カード、OCR テキスト、プライベート保管庫の状態、ポータブル JSON バックアップはすべて端末内のローカルストレージのみに保存されます。

## 5. 任意のクラウド同期（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play ビルドで Google またはメールアドレス／パスワードでログインし **「今すぐ同期」** をタップした場合にのみ、OCR 索引のメタデータ、スマートタグ、ピン留め、設定がお客様専用のテナント分離された Firestore データベース（`snapindex-screenshot-vault`）に保存されます。**設定**画面からいつでもワンタップでログアウト、またはクラウドアカウントと同期データを完全に削除できます。

## 6. ローカル保管庫のセキュリティとデータ可搬性
- **プライベート保管庫**に入れたスクリーンショットは閲覧に生体認証または端末の認証情報が必要となり、ロック解除中は Android の画面キャプチャ保護（`FLAG_SECURE`）が自動的に有効になります。
- **設定**画面からいつでも索引をポータブル JSON として書き出したり復元したりできます。
- 元の画像や索引テキストに影響を与えることなく、キャッシュ済みサムネイルをワンタップで消去できます。
- ご質問やプライバシーに関するご要望：`maanindersinghsidhu@gmail.com`
