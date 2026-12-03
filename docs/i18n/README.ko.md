# 스냅인덱스 (SnapIndex): 스크린샷 검색

> **스크린샷을 위한 즉각적인 오프라인 OCR 검색, 실행 가능한 스마트 칩, 에디토리얼 정리 — 광고 제로, 무거운 LLM 없음, 로그인 장벽 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

스냅인덱스(SnapIndex, `io.appfactory.snapindex`)는 **에디토리얼 인덱스 카드 덱(Editorial Index Card Deck)** 디자인 정체성을 중심으로 설계된 네이티브 Kotlin + Jetpack Compose Android 앱입니다. 따뜻한 뉴스프린트 라이트 및 프레스룸 다크 테마, 하이라이터 민트 & 일렉트릭 인디고 엔티티 필, 촉각적인 스와이프 보관 물리 효과, 내장 오픈소스 타이포그래피(Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono)를 갖추고 있으며, 실행 즉시 스크린샷 덱과 검색 바로 연결됩니다. 스캔 범위는 Screenshots 폴더로 엄격히 제한되어 카메라 롤이 어지럽혀지지 않습니다.

---

## 주요 기능: Free vs. 기기 내 Pro

스냅인덱스는 무료 등급에서도 스크린샷을 로컬로 색인하며, **설정**의 간편한 런타임 `Free <-> Pro 미리보기` 스위치를 통해 결제 장벽 없이 모든 기능을 체험할 수 있습니다.

| 기능 | Free 등급 | 기기 내 Pro 등급 |
| :--- | :--- | :--- |
| **증분 오프라인 OCR 및 QR 색인** | 빠른 로컬 색인기(`foss`는 Tesseract 5 + ZXing, `play`는 내장 ML Kit) | 포함 |
| **전체 텍스트 검색 및 자동 버킷** | **영수증**, **코드 및 티켓**, **채팅**, **링크**, **밈**, **기타** 대상 Room **FTS5** 즉시 검색 | 포함 + **기기 내 시맨틱 검색** (일치 이유를 표시하는 경량 128차원 개념/트라이그램 코사인 색인) |
| **실행 가능한 스마트 엔티티 칩** | OTP, 프로모션 및 송장번호 원탭 복사; Wi-Fi QR 연결; URL, 전화, 이메일, 일정 열기 | 포함 |
| **덱 정리 및 보관함** | 스와이프로 보관하고 접근성 높은 복원/삭제 제어 제공 (원본 이미지 보존) | **만료 자동 정리 규칙** (일회용 2FA, 송장, 주차권 항목을 7일 또는 30일 후 자동 보관) |
| **영수증 및 지출 추출** | 필터링된 `영수증` 버킷 보기 | 구조화된 **상호, 날짜, 세액, 합계, 통화** 파서 + 원탭 **CSV** 및 **Markdown** 내보내기 |
| **민감한 스크린샷 보호** | 엄격한 기기 내 저장 | **생체 인식 잠금 비공개 금고** (잠긴 카드를 덱, 검색, 위젯, 내보내기에서 숨김) |

---

## 개인정보 보호 보장 및 플레이버 격리

스냅인덱스는 `foss` 및 `play` 제품 플레이버 간에 엄격한 컴파일 타임 분리를 적용합니다:

| 보장 항목 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **인터넷 / 네트워크 접근** | 병합된 매니페스트에 `INTERNET` 또는 `ACCESS_NETWORK_STATE` 권한 제로; 100% 오프라인 | 선택적 클라우드 동기화 전용으로 Identity Platform Auth Tenant 및 격리된 Named Firestore 데이터베이스(`snapindex-screenshot-vault`)를 통해 `INTERNET` 병합 |
| **분석, 광고 및 추적기** | 광고 제로, 분석 제로, 원격 측정 제로 | 광고 제로, 서드파티 광고 SDK 제로 |
| **독점 바이너리 / GMS** | Play Services 제로, Firebase 제로, ML Kit 제로 (Apache-2.0 Tesseract 5 + ZXing 사용) | 내장 ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager, Firebase Auth를 `src/play/` 하위에 엄격 격리 |
| **백업 및 복원** | 휴대용 JSON 백업 및 복원 (`foss`와 `play` 모두 지원) | 휴대용 JSON 백업 및 복원 + 선택적 암호화 클라우드 백업 |

---

## Android 네이티브 기능

- **Jetpack Glance 홈 화면 위젯 (`SnapIndexWidget`)**: 사용 중인 탑승권, QR 티켓 또는 쿠폰을 원탭 `스크린샷 검색…` 바와 함께 홈 화면 인덱스 카드로 고정합니다.
- **빠른 설정 타일 (`SnapIndexTileService`)**: Android 빠른 설정 패널에 `최신 스크린샷 색인 및 고정` 타일을 추가하여 탭 한 번으로 최신 스크린샷을 색인하고 고정합니다.
- **Android 공유 대상 (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: 갤러리, 브라우저 또는 메시징 앱에서 하나 이상의 `image/*` 캡처를 스냅인덱스로 바로 공유하여 즉시 OCR, 스마트 칩 추출 및 분류를 실행합니다.
- **정적 앱 단축키 (`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 `스크린샷 검색`으로 바로 이동할 수 있습니다.

---

## 소스에서 빌드하기

**JDK 17** 및 **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`)가 필요합니다.

```bash
# 100% 오픈소스 FOSS 디버그 APK 빌드 (Play Services / Firebase 제로)
./gradlew assembleFossDebug

# 로컬 JVM 및 Robolectric/Compose 단위 테스트 실행
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

전체 정적 분석 및 테스트 게이트를 실행하려면:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## 라이선스

스냅인덱스는 [Apache License, Version 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.
