# 🏋️ 운동메이트 (WorkoutMate) — v2.0.0 Blue Renewal

> **오늘의 땀이 파랗게 쌓이는 시간**  
> **Deep Ocean & Electric Cobalt** 블루 감성으로 전면 리뉴얼된 올인원 운동 · 체중 · 인바디 트래커 Android 앱

<p align="center">
  <img src="store_assets/feature_graphic_1024x500.png" alt="WorkoutMate Feature Graphic" width="100%"/>
</p>

[![Platform](https://img.shields.io/badge/Platform-Android-1D4ED8?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-2563EB?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![MinSDK](https://img.shields.io/badge/MinSDK-24-0EA5E9?style=flat-square)](#)
[![TargetSDK](https://img.shields.io/badge/TargetSDK-36-0B1E4B?style=flat-square)](#)
[![Version](https://img.shields.io/badge/Version-2.0.1%20(10)-38BDF8?style=flat-square)](#)

---

## ✨ v2.0.0 리뉴얼 변경 전후 비교 (Before → After)

### 1. 앱 아이콘 리뉴얼
기존 5개 오브젝트 과밀·워터마크 아이콘에서 **코발트~시안 3단 딥블루 그라데이션 + 덤벨·M펄스 단일 미니멀 벡터 심볼**로 전면 개편했습니다.

<p align="center">
  <img src="docs/before_after/before_after_icon.png" alt="App Icon Before and After" width="90%"/>
</p>

### 2. 전체 UI 무드 & 기능 개편
무채색 흰색 폼 구조에서 **Frost & Cobalt Blue (라이트 블루)** + **Midnight Ocean (다크 블루)** 듀얼 블루 테마 시스템으로 리뉴얼했습니다.

<p align="center">
  <img src="docs/before_after/before_after_ui.png" alt="UI Renewal Before and After" width="100%"/>
</p>

<details>
<summary>🎨 리뉴얼 컨셉 목업 보드 더 보기 (클릭)</summary>
<br>
<img src="docs/before_after/concept_light_blue_3screens.jpg" alt="Frost & Cobalt Blue 3-Screen Concept" width="100%"/>
<br><br>
<img src="docs/before_after/concept_brand_midnight_dark.jpg" alt="Brand Identity & Midnight Dark Concept" width="100%"/>
</details>

---

## 📱 Google Play 스토어 소개 이미지 (5종)

| 1. 딥블루 홈 히어로 | 2. 세트 체크 & 휴식 타이머 | 3. 운동 캘린더 & 타임라인 | 4. 체중·인바디 성장 분석 | 5. 다크 블루 & 백업 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="store_assets/01_home_hero_blue.png" width="190"/> | <img src="store_assets/02_sets_rest_timer.png" width="190"/> | <img src="store_assets/03_calendar_records.png" width="190"/> | <img src="store_assets/04_analysis_inbody.png" width="190"/> | <img src="store_assets/05_dark_blue_backup.png" width="190"/> |

---

## 🚀 주요 리뉴얼 기능 (v2.0.0)

### 🔵 블루 감성 디자인 시스템
- **듀얼 블루 테마 지원**: 설정에서 `Frost Blue (라이트)` · `Midnight Ocean (다크 블루)` · `시스템 따르기` 실시간 전환
- **딥 블루 히어로 카드**: 주간 목표 달성 원형 프로그레스 링, 연속 운동 스트릭(`🔥 N일 연속`), 일별 종목·세트·총 볼륨 요약

### 💪 스마트 운동 & 체성분 트래킹
- **세트별 기록 & 체크리스트**: 세트마다 중량·횟수를 개별 입력/체크하고, 직전 동일 종목 기록을 자동 프리필
- **내장 원형 휴식 타이머**: `60s / 90s / 120s / +30s` 원터치 제어, 세트 체크 시 자동 카운트다운 및 종료 진동 알림
- **최근 루틴 원터치 불러오기**: 직전 운동일의 전체 종목을 한 번에 불러와 빠르게 기록
- **체중 · 인바디 통합 관리**: 체중, 전일 대비 증감 뱃지, 목표 체중 달성률 바, 인바디(점수·골격근량·체지방량) 및 일일 메모 통합 수정/삭제

### 📊 데이터 & 인바디 성장 분석
- **기간별 필터 (`1주 / 1개월 / 3개월 / 전체`)** 및 **4모드 추이 그래프** (`체중` / `근육량` / `체지방` / `체중+근육 듀얼 차트`)
- **부위별 운동 밸런스 바** & **종목별 최고 기록(PR · 추정 1RM)** 자동 집계 및 `NEW PR` 배지
- **스마트 블루 코치 리포트**: 체중·근육·체지방 변화와 부위 편중을 분석해 다음 추천 부위 제안

### 🛠️ 기반 구조 개선 & 버그 수정
- **데이터 모델 정규화 & 무손실 자동 마이그레이션**: 기존 v1 단일 `WeightRecord` 데이터를 `DailyBodyLog` + `WorkoutEntry`로 자동 변환(기존 사용자 기록 100% 보존)
- **실제 작동하는 JSON 백업/복원**: Android SAF(`CreateDocument`/`OpenDocument`) 파일 백업·복원 + 클립보드 복사/복원 지원 (구버전 v1 백업 호환)
- **5개국어 완전 대응**: 한국어 · English · 日本語 · 中文 · Tiếng Việt (운동 종목명 및 분석/캘린더 UI 하드코딩 제거)

---

## 🏗️ 기술 스택 & 프로젝트 구조

- **Language / UI**: Kotlin, Android ViewBinding, Material Components 3 (`DayNight`)
- **Architecture**: MVVM (`AndroidViewModel` + `LiveData`), 순수 도메인 연산 엔진 (`WorkoutDataEngine`)
- **Chart / Ads / Storage**: MPAndroidChart, Google Mobile Ads (AdMob), Gson + SharedPreferences (SAF JSON Backup)
- **Unit Testing**: JUnit 4 (`WorkoutMigrationAndStatsTest`)

```text
E:\DietApp2\
├── app/src/main/
│   ├── java/com/dietapp_1/dietapp2/
│   │   ├── MainActivity.kt              # 다국어 로케일 & 블루 테마 적용
│   │   ├── ThemeManager.kt              # Frost Light / Midnight Dark 테마 매니저
│   │   ├── WorkoutModels.kt             # 정규화 모델, v1→v2 마이그레이션, 스트릭/PR/1RM 엔진
│   │   ├── ExerciseCatalog.kt           # 5개국어 부위/운동 카탈로그
│   │   ├── WorkoutViewModel.kt          # 상태 관리 및 SAF 백업/복원
│   │   └── fragments/                   # Today / Records / Analysis / Settings
│   └── res/
│       ├── values/ & values-night/      # Frost Blue & Midnight Ocean 디자인 토큰
│       └── values-{en,ja,zh,vi}/        # 5개국어 리소스
├── store_assets/                        # 512px 아이콘, 1024x500 피처, 1080x1920 소개 이미지 5종
└── docs/before_after/                   # 리뉴얼 변경 전후 비교 이미지
```

---

## ⚙️ 로컬 빌드 방법

보안을 위해 서명 키스토어 및 프로덕션 AdMob ID는 저장소에 포함되지 않습니다.  
클론 후 별도 설정 없이도 Google 공식 테스트 AdMob ID로 바로 빌드·실행할 수 있습니다.

프로덕션 AdMob ID를 적용하려면 프로젝트 루트의 `local.properties`에 아래 항목을 추가하세요:

```properties
ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
ADMOB_BANNER_UNIT_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz
```

```bash
./gradlew testDebugUnitTest assembleDebug
```
