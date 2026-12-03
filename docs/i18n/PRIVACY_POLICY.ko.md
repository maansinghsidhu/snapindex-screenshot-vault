# 스냅인덱스 (SnapIndex) — 개인정보 처리방침

**최종 업데이트:** 2026-12-03 · **패키지 ID:** `io.appfactory.snapindex`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 기기 내 스크린샷 처리
모든 OCR 텍스트 추출, QR 디코딩, 시맨틱 개념 색인, 영수증 분석 및 스마트 엔티티 칩 감지는 **기기에서 100% 로컬로 실행**됩니다. 원본 스크린샷 이미지 파일은 절대 업로드되지 않습니다.

## 2. 엄격히 제한된 미디어 접근
스냅인덱스는 **Screenshots** 컬렉션(또는 앱으로 명시적으로 공유한 이미지)만 읽습니다. 개인 카메라 롤이나 관련 없는 폴더는 절대 스캔하지 않습니다.

## 3. 광고 제로 및 추적기 제로
스냅인덱스에는 **광고 SDK**, **행동 분석**, **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 4. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid, GitHub Releases에서 배포)는 **`INTERNET` 권한을 전혀 선언하지 않습니다**. 색인된 카드, OCR 텍스트, 비공개 금고 상태 및 휴대용 JSON 백업은 기기 로컬 저장소에만 독점 저장됩니다.

## 5. 선택적 클라우드 동기화 (`play` 플레이버)
계정 로그인은 엄격히 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일/비밀번호로 로그인하고 **지금 동기화**를 탭한 경우에만 OCR 색인 메타데이터, 스마트 태그, 고정 항목 및 환경설정이 테넌트 격리된 개인 Firestore 데이터베이스(`snapindex-screenshot-vault`)에 저장됩니다. **설정**에서 언제든 탭 한 번으로 로그아웃하거나 클라우드 계정 및 동기화된 데이터를 영구 삭제할 수 있습니다.

## 6. 로컬 금고 보안 및 데이터 이동성
- **비공개 금고**에 넣은 스크린샷은 보려면 생체 인증 또는 기기 자격 증명 인증이 필요하며, 잠금 해제 중에는 Android 화면 캡처 보호(`FLAG_SECURE`)가 자동으로 활성화됩니다.
- **설정**에서 언제든 색인을 휴대용 JSON으로 직접 내보내거나 복원할 수 있습니다.
- 원본 이미지나 색인된 텍스트에 영향을 주지 않고 탭 한 번으로 캐시된 썸네일을 지울 수 있습니다.
- 문의 또는 개인정보 보호 요청: `maanindersinghsidhu@gmail.com`
