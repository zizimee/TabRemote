# Google Play Console 출시 및 스토어 등록 가이드

## 1. 앱 기본 정보 (국문 / 영문)
- **국문 앱 이름 (30자 이내):** `TabRemote Pro: 태블릿 원격 리모컨`
- **국문 간단한 설명 (80자 이내):** `스마트폰을 태블릿·TV용 무선 에어마우스, 트랙패드, 페이지 터너로 사용하세요.`
- **영문 앱 이름 (30자 이내):** `TabRemote Pro: Wireless Remote`
- **영문 간단한 설명 (80자 이내):** `Turn your phone into a Bluetooth air mouse, trackpad & e-book page turner.`

## 2. Google Play 데이터 보안(Data Safety) 설문 답변 가이드
- **사용자 데이터를 수집하거나 공유하나요?** → `예` (Google AdMob 광고 ID 및 진단 데이터 기준)
- **전송 중 데이터 암호화 여부:** → `예`
- **데이터 삭제 요청 방법 제공:** → AdMob 광고 ID 재설정 안내 및 계정 미사용 명시
- **수집 항목 체크:**
  - `기기 또는 기타 ID` (Google AdMob 광고 식별자 — 광고/마케팅 목적)
  - `앱 활동 및 진단` (비정상 종료 로그 및 성능 진단)
  - *참고: 블루투스 입력(키보드·마우스) 및 자이로 센서 데이터는 기기 외부로 전혀 전송되지 않으므로 수집 항목에 해당하지 않습니다.*

## 3. GitHub Secrets 서명 키 등록 명령어 (로컬 터미널 1회 실행)
```bash
keytool -genkey -v -keystore release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tabremote
base64 -w 0 release-key.jks
```
위 출력값을 GitHub Repository → `Settings` → `Secrets and variables` → `Actions`에 등록하세요:
1. `SIGNING_KEY_BASE64`: base64 인코딩 문자열
2. `SIGNING_KEY_ALIAS`: `tabremote`
3. `SIGNING_STORE_PASSWORD`: 키스토어 비밀번호
4. `SIGNING_KEY_PASSWORD`: 키 비밀번호 (저장소 비밀번호와 동일하게 설정)
