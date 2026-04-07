# SmartArmyWatch — watchOS 데모 (워치 단독)

Wear OS(Kotlin) 데모를 watchOS(Swift/SwiftUI)로 재구성한 워치 단독 데모입니다.

## 요구사항
- **데모**: ① MQTT 연결/수신 + 심박 표시 + 주기 전송  
- **전송 주기**: 대략 30초  
- **BLE**: 앱 활성 시 스캔 포함  
- **네트워크**: 와이파이 전제  

## 열기 및 빌드
1. `SmartArmyWatchWatch.xcodeproj`를 Xcode에서 연다.
2. 대상: **SmartArmyWatchWatch** (watchOS), 시뮬레이터 또는 실제 기기 선택.
3. **Product > Run** (⌘R).

## 폴더 구조
- `SmartArmyWatchWatch/` — watchOS 앱 소스
  - `SmartArmyWatchWatchApp.swift` — 앱 진입점
  - `ContentView.swift` — 메인 UI (연결 상태, 심박, 메시지, 토스트)
  - `Config/` — 서버/MQTT 상수
  - `Models/` — 전송/수신 데이터 모델
  - `Services/` — MQTT, HealthKit, BLE
  - `Views/` — 서브 뷰

## MQTT / 서버
- 브로커: `tcp://106.241.31.17:21883` (빌드 설정에서 변경 가능)
- 토픽 규칙: Android 앱의 `MqttConstants`와 동일 (smartarmy/data, smartarmy/push/device 등)
- 데모용 `watchId`는 설정 또는 기본값 `SW-DEMO-001` 사용

## 의존성 (MQTT)
1. Xcode에서 **File > Add Package Dependencies...**
2. URL 입력: `https://github.com/emqx/CocoaMQTT`
3. **Add Package** 후 **SmartArmyWatchWatch** 타겟에 **CocoaMQTT** 라이브러리 추가.
4. 패키지를 추가하지 않으면 앱은 빌드되지만 MQTT 연결은 되지 않고, "CocoaMQTT 패키지를 추가해 주세요" 토스트가 표시됩니다.

CocoaMQTT가 watchOS 타겟에서 빌드되지 않으면, [emqx/swift-mqtt](https://github.com/emqx/swift-mqtt) 등 watchOS 지원 MQTT 라이브러리로 `MQTTService.swift` 구현을 교체할 수 있습니다.
