# 截屏索引 (SnapIndex) — 隐私政策

**最后更新：** 2026-12-03 · **包名：** `io.appfactory.snapindex`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 本地截屏处理
所有 OCR 文字提取、二维码解码、语义概念索引、小票解析与智能实体标签检测均**100% 在您的设备本地运行**。您的原始截屏图片文件绝不会被上传。

## 2. 严格限定的媒体访问
截屏索引仅读取您的 **Screenshots** 集合（或您明确分享到应用内的图片）。绝不会扫描您的个人相机胶卷或无关文件夹。

## 3. 零广告与零追踪器
截屏索引**不包含任何广告 SDK**、**不含行为分析工具**，也**不含任何第三方追踪库**。

## 4. 开源离线模式（`foss` 变体）
开源的 `foss` 构建版本（通过 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）**声明零 `INTERNET` 权限**。已索引卡片、OCR 文字、隐私保险库状态和便携 JSON 备份均完全存储在本地设备存储中。

## 5. 可选云同步（`play` 变体）
账号登录完全可选。仅当您在 Google Play 版本中选择使用 Google 或邮箱/密码登录并点击**立即同步**时，您的 OCR 索引元数据、智能标签、固定状态和偏好设置才会存储在专属于您且多租户隔离的 Firestore 数据库（`snapindex-screenshot-vault`）中。您随时可以在**设置**中一键退出登录或永久删除云端账号及同步数据。

## 6. 本地保险库安全与数据可迁移性
- 放入**隐私保险库**的截屏需要通过生物识别或设备锁屏凭据验证方可查看，并在解锁期间自动开启 Android 防截屏保护（`FLAG_SECURE`）。
- 随时直接从**设置**将索引导出为便携 JSON 或从备份恢复。
- 一键清除缩略图缓存，完全不影响原图或已索引文字。
- 疑问或隐私请求请联系：`maanindersinghsidhu@gmail.com`
