# SmartArmyWatch (Wear OS/Kotlin) → Apple Watch (watchOS) 데모 전환 검토/단계 문서

작성일: 2026-03-12  
목표: **소스 수정 없이** 현재까지 논의/분석된 내용을 문서화하고, 내일부터 진행할 **watchOS 데모 전환 단계**를 정리한다.

---

## 1) 현재 소스(안드로이드 워치) 핵심 요약

이 프로젝트는 단일 모듈 `app` 기반의 **Wear OS(안드로이드) 워치 앱**이며, 다음 특징이 코드/설정에서 확인되었다.

- **Wear OS 전용 의존성/구성**
  - `useLibrary("wear-sdk")`
  - `androidx.wear.*`, Horologist, Tiles/Watchface 관련 의존성
  - 매니페스트: `<uses-feature android.hardware.type.watch />`, `com.google.android.wearable.standalone=true`

- **백그라운드 상시 동작 전제**
  - `Service` 기반 상시 실행:
    - `BeaconScanService`: BLE 스캔을 `startForeground()` + `START_STICKY`로 유지
    - `MonitoringService`: 위치/GPS, 심박 센서, BLE 스캔/광고, 배터리 모니터링, MQTT 전송 등 통합
  - `AlarmManager.setExactAndAllowWhileIdle()` + `PARTIAL_WAKE_LOCK`로 **Doze에서도 주기 전송을 강제** (`MqttTransmissionReceiver`)

- **통신/데이터 처리**
  - HTTP: Retrofit/OkHttp 사용
  - MQTT: Eclipse Paho 기반 의존성 포함 및 전송 로직 존재
  - WebSocket URL 상수 존재
  - 암호화/보안 저장소/데이터스토어 사용 흔적

- **하드웨어 기능**
  - BLE 스캔/연속 감지 + 상황에 따라 **Advertising 모드 전환**
  - GPS/위치
  - 심박/신체 센서

---

## 2) 결론: “그대로 포팅”은 불가, “재구현”은 가능

- Kotlin/Wear OS 코드를 **그대로** Apple Watch에서 빌드하는 것은 불가능하다.
- watchOS 앱은 일반적으로 **Swift/SwiftUI로 재구현**해야 한다.
- 다만, **재사용 가능한 것**도 많다:
  - 화면/플로우/비즈니스 규칙(개념)
  - 서버 API 계약(엔드포인트/DTO/토픽/페이로드 규격)
  - 암호화/인증 정책(개념)

---

## 3) watchOS에서 특히 제약이 큰 부분(리스크)

### 3.1 백그라운드 상시 실행/정확 주기 보장
안드로이드는 포그라운드 서비스/정확 알람/WAKE_LOCK로 “항상 실행 + 정확 주기”를 강하게 보장할 수 있다.  
watchOS는 동일한 보장을 **같은 방식으로 제공하지 않는다**.

- “30초마다 반드시 전송” 같은 요구는 watchOS에서 **동등 보장**이 어렵다.
- 해결책은 보통 “세션 기반 실행(사용자가 켠 상태)” 또는 “허용되는 백그라운드 트리거”로 재설계한다.

### 3.2 BLE 상시 스캔/상시 감지 + Advertising 전환
watchOS에서도 BLE 자체는 가능하지만,
- 앱 비활성/백그라운드에서 **상시 스캔/감지**를 보장하기 어렵고
- “서버 명령 수신 즉시 Advertising 시작” 같은 **즉응형 백그라운드 동작**은 더 어렵다.

### 3.3 GPS/심박(연속 모니터링)
watchOS에서 위치/심박은 가능하지만,
- “상시 백그라운드 수집”보다는 **명시적 세션(예: 운동/측정 세션)** 기반이 현실적이다.

---

## 4) 옵션 B(아이폰 동반) vs 워치 단독(데모)

### 4.1 옵션 B의 의미
옵션 B는 기본적으로 **워치 앱 + 아이폰 앱(동반 앱)** 2개가 존재하며,
- 아이폰이 백그라운드 통신/스케줄링/무거운 BLE 등을 담당하고
- 워치는 UI/센서/표시 중심
- `WatchConnectivity`로 연동한다.

### 4.2 데모 전제라면 “워치 단독”도 가능
사용자 요구(데모용, 워치가 계속 켜져 있음 전제)를 반영하면:
- **워치 앱이 활성(전면)으로 구동 중일 때**를 전제로,
- 통신(MQTT/WS/HTTP)과 표시(UI)까지 **워치 단독 데모**가 현실적으로 가능하다.

단, “백그라운드에서도 반드시 유지”가 아니라 “앱이 켜져 있는 동안 유지”로 요구를 조정해야 한다.

---

## 5) 질문 정리: “MQTT 상시 통신 + 예외는 토스트로만”

### 5.1 가능한가?
가능하다(데모 전제로는 특히 가능).
- watchOS에서도 앱이 활성 상태라면 MQTT 연결 유지/구독/수신/송신 구현 자체는 가능하다.
- 예외 발생 시 UI에 “짧게 표시되는 메시지(토스트 유사)”를 띄우는 것도 가능하다.

### 5.2 단, watchOS에는 안드로이드 `Toast`가 그대로 없음
따라서 다음 중 하나로 “토스트 유사 UI”를 **직접 구현**하는 형태가 된다.
- SwiftUI 인앱 배너(잠깐 뜨고 자동 사라짐)
- 화면 내 상태 텍스트(예: “MQTT 재연결 중…”, “전송 실패”)
- Alert/Confirmation(상황에 따라)

또한 네트워크 끊김은 흔하므로 **재연결(backoff) 전제**로 설계해야 한다.

---

## 6) 내일부터 진행할 “watchOS 데모 전환” 단계(권장)

아래 단계는 “코드를 바로 바꾸기”가 아니라, **결정/설계 → 최소 기능 구현 → 데모 완성** 순으로 진행하도록 구성했다.

### 6.1 요구사항 확정(가장 중요)
- **데모 필수 기능 Top 3** 확정
  - 예: (1) MQTT 연결/수신 (2) 심박 표시 (3) 30초 내외 주기 전송
- **주기 요구** 확정
  - “정확히 30초”인지, “대략 30초 내”인지
- **워치 네트워크 조건** 확정
  - 셀룰러 모델/와이파이/아이폰 테더링 의존 여부
- **BLE 데모 범위** 확정
  - “앱 켜져 있을 때만 스캔” 허용 여부
  - Advertising 데모가 필수인지 여부

### 6.2 프로토콜/데이터 스펙 추출
- MQTT:
  - 브로커 주소/토픽 규칙/인증 방식
  - 수신 메시지 타입(예: CONFIG 등) 및 처리 요구
  - 송신 페이로드(전송 데이터 필드) 정의
- HTTP/WS:
  - 호출 엔드포인트 목록 및 응답 스키마
- 암호화/저장:
  - “데모에서 꼭 필요한 보안 요구” 여부 판단(간소화 가능성)

### 6.3 watchOS 아키텍처 초안 결정(데모 최적화)
- 앱 활성 상태에서만 동작:
  - 화면 진입 시 MQTT connect/subscribe
  - 화면 이탈/종료 시 disconnect(또는 유예 후 disconnect)
- 오류 처리:
  - “토스트 유사 배너”로 표시(로그는 내부)
- 끊김 처리:
  - 자동 재연결 + 지수 백오프 + 최대 재시도 정책

### 6.4 watchOS 프로젝트 골격 생성(내일 작업)
- watchOS 앱(SwiftUI) 생성
- 최소 화면 1개:
  - 연결 상태(Connected/Disconnected/Reconnecting)
  - 최근 수신 메시지/에러 표시
  - (선택) 수동 전송 버튼

### 6.5 통신 기능 최소 구현(데모 우선순위)
- 1순위: HTTP 또는 WebSocket(단순)로 먼저 end-to-end 확인
- 2순위: MQTT 연결/구독/송신 구현
- 3순위: 센서(심박/위치) 연동(필요한 경우에만)

### 6.6 BLE(필요 시) “앱 활성 중 스캔”으로 한정
- 상시 백그라운드 감지가 아니라, 데모에서는 “켜진 동안 스캔”로 목표를 낮추는 것이 현실적이다.
- Advertising은 watchOS 제약이 크므로 “데모 필수”일 때만 범위/가능성 재검토.

### 6.7 데모 시나리오 작성
- 켜기 → 연결됨 → 메시지 수신 → (예외) 끊김 → 재연결 → 정상 복귀
- 화면에 “토스트 유사 배너”가 언제 어떤 문구로 뜨는지 정의

---

## 7) 빠른 체크리스트(내일 시작 전)

- [ ] 데모 필수 기능 Top 3 확정
- [ ] 전송 주기 정확도 요구 확정(정확/대략)
- [ ] 워치 네트워크 조건 확정(셀룰러/와이파이/아이폰 의존)
- [ ] MQTT 토픽/페이로드/인증 스펙 확보
- [ ] BLE 데모 포함 여부 확정(스캔만/광고 포함/미포함)

---

## 8) 참고: 현재 안드로이드 소스에서 확인된 구성 요소(키워드)

- 서비스:
  - `com.platformforge.tiger.service.BeaconScanService`
  - `com.platformforge.tiger.service.MonitoringService`
- 알람/전송:
  - `com.platformforge.tiger.receiver.MqttTransmissionReceiver`
- 매니페스트 권한/기능:
  - BLE scan/connect/advertise, background location, foreground service types, wake lock, exact alarm, sensors/health 등

---

## 9) 개발 언어(애플워치로 전환 시)

- **watchOS 앱(권장/정석)**: **Swift + SwiftUI**
- **iOS 동반 앱(옵션 B 선택 시)**: **Swift + SwiftUI**(또는 필요 시 UIKit 혼용)
- **예외**
  - **Objective‑C**: 레거시 iOS 코드가 이미 있을 때만 제한적으로 고려(신규 개발 비권장)
  - **크로스플랫폼(Flutter/React Native 등)**: 워치의 BLE/센서/백그라운드 제약 대응 때문에 네이티브 비중이 커지기 쉬워, 본 프로젝트 성격에서는 보통 비효율

