# Google Play Console 출시 및 스토어 등록 가이드 (v2.3.0)

## 1. 포함된 설치 아이콘 & 스토어 그래픽 에셋
- `docs/store_graphics/app_icon_512x512.png`: Google Play Console 등록용 512×512 고해상도 아이콘
- `docs/store_graphics/feature_graphic_1024x500.png`: Google Play 스토어 상단 그래픽 배너 (1024×500)
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`: Android 8.0+ 적응형 설치 아이콘
- `app/src/main/res/drawable/ic_launcher_foreground_img.png`: 432×432 고해상도 아이콘 전경 레이어
- `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`: 전체 해상도 밀도별 설치 아이콘

## 2. 앱 기본 정보 (국문 / 영문)
- **국문 앱 이름 (30자 이내):** `TabRemote Pro: 태블릿 원격 리모컨`
- **국문 간단한 설명 (80자 이내):** `스마트폰을 태블릿·TV용 무선 에어마우스, 트랙패드, 페이지 터너로 사용하세요.`
- **영문 앱 이름 (30자 이내):** `TabRemote Pro: Wireless Remote`
- **영문 간단한 설명 (80자 이내):** `Turn your phone into a Bluetooth air mouse, trackpad & e-book page turner.`

## 3. Google Play 데이터 보안(Data Safety) 설문 답변 가이드
- **사용자 데이터를 수집하거나 공유하나요?** → `예` (Google AdMob 광고 ID 및 진단 데이터 기준)
- **전송 중 데이터 암호화 여부:** → `예`
- **수집 항목 체크:**
  - `기기 또는 기타 ID` (Google AdMob 광고 식별자 — 광고/마케팅 목적)
  - `앱 활동 및 진단` (비정상 종료 로그 및 성능 진단)
