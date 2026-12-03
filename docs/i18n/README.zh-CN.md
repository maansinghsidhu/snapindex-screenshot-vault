# 截屏索引 (SnapIndex): 离线搜图

> **为您的截屏提供瞬时离线 OCR 搜索、一键智能标签与报刊卡片式记忆检索 — 零广告、无臃肿大模型、无登录门槛。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

截屏索引（SnapIndex，`io.appfactory.snapindex`）是一款围绕**报刊索引卡组（Editorial Index Card Deck）**设计语言打造的原生 Kotlin + Jetpack Compose Android 应用。它拥有温润的新闻纸浅色与印刷室深色表面、荧光薄荷绿与电光靛蓝实体标签、富有触感的滑动归档物理动效，以及本地内置开源字体（Instrument Serif、Newsreader、IBM Plex Sans、JetBrains Mono）。启动即可直达截屏卡组与搜索栏，并严格仅扫描 Screenshots 文件夹，绝不打扰您的个人相机胶卷。

---

## 核心功能：Free 版 vs. 本地 Pro 版

截屏索引在免费版中即可于本地索引所有截屏，并在**设置**中贴心提供了运行时的 `Free <-> Pro 预览` 切换开关，无需付费墙即可完整体验每一项功能。

| 功能 | Free 版 | 本地 Pro 版 |
| :--- | :--- | :--- |
| **增量离线 OCR 与二维码索引** | 快速本地索引器（`foss` 版使用 Tesseract 5 + ZXing；`play` 版内置 ML Kit） | 包含 |
| **全文搜索与自动分类桶** | 基于 Room **FTS5** 对 **小票账单**、**验证码与票券**、**聊天记录**、**链接**、**表情趣图** 与 **其他** 进行毫秒级检索 | 包含 + **本地语义搜索**（轻量 128 维概念/三元组余弦索引，附带匹配原因标注） |
| **一键智能实体标签** | 一键复制验证码、优惠码与快递单号；扫码连 Wi-Fi；打开网址、电话、邮件与日程 | 包含 |
| **卡组整理与归档** | 滑动归档，配合无障碍恢复/删除控制（原图完好无损） | **过期自动智能清理规则**（7 天或 30 天后自动归档临时两步验证、快递及停车条目） |
| **小票与报销提取** | 支持按 `小票账单` 分类筛选查看 | 结构化提取 **商户、日期、税额、总计与币种** + 一键导出 **CSV** 与 **Markdown** |
| **敏感截屏保护** | 严格仅存储在本地设备 | **生物识别隐私保险库**（将加锁卡片从卡组、搜索、小组件和导出中隐藏） |

---

## 隐私保障与构建变体隔离

截屏索引在编译期严格隔离 `foss` 与 `play` 两个产品构建变体（Flavors）：

| 保障维度 | `foss` 变体（F-Droid / IzzyOnDroid / GitHub） | `play` 变体（Google Play） |
| :--- | :--- | :--- |
| **互联网 / 网络访问** | 合并后的 Manifest 中零 `INTERNET` 或 `ACCESS_NETWORK_STATE` 权限；100% 离线 | 仅在开启可选云同步时，由 Identity Platform Auth Tenant 与隔离的命名 Firestore 数据库（`snapindex-screenshot-vault`）传递引入 `INTERNET` 权限 |
| **统计、广告与追踪器** | 零广告、零分析统计、零遥测 | 零广告、零第三方广告 SDK |
| **专有二进制 / GMS** | 零 Play Services、零 Firebase、零 ML Kit（采用 Apache-2.0 的 Tesseract 5 + ZXing） | 内置 ML Kit Text Recognition v2、ML Kit Barcode Scanning、Credential Manager 与 Firebase Auth 严格隔离于 `src/play/` 下 |
| **备份与恢复** | `foss` 与 `play` 均支持便携 JSON 备份与恢复 | 便携 JSON 备份与恢复 + 可选加密云端备份 |

---

## Android 原生特性

- **Jetpack Glance 桌面小组件 (`SnapIndexWidget`)**：将正在使用的登机牌、二维码门票或优惠券作为索引卡片固定到手机桌面，并附带一键 `搜索截屏…` 搜索条。
- **快捷设置磁贴 (`SnapIndexTileService`)**：在 Android 系统快捷设置面板中添加 `索引并固定最新截屏`，单次点击即可索引并固定最新截图。
- **Android 分享目标 (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**：从相册、浏览器或聊天应用中分享单张或多张 `image/*` 图片到截屏索引，立即完成 OCR 识别、智能标签提取与归档。
- **静态应用快捷方式 (`shortcuts.xml`)**：长按桌面应用图标选择 `搜索截屏` 即可直达即时搜索。

---

## 从源码构建

需要 **JDK 17** 与 **Android SDK Platform 35**（`minSdk = 26`，`targetSdk = 35`）。

```bash
# 构建 100% 开源的 FOSS 调试版 APK（零 Play Services / Firebase）
./gradlew assembleFossDebug

# 运行本地 JVM 与 Robolectric/Compose 单元测试
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

运行完整的静态分析与测试检查：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## 开源许可

截屏索引基于 [Apache License, Version 2.0](../../LICENSE) 开源许可发布。
