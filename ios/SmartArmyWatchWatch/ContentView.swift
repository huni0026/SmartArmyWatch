//
//  ContentView.swift
//  SmartArmyWatchWatch
//
//  메인 UI: 연결 상태, 심박, 최근 메시지, 토스트 배너
//

import SwiftUI

struct ContentView: View {
    @StateObject private var state = DemoAppState()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                // 연결 상태
                HStack {
                    Circle()
                        .fill(state.connectionStatus.hasPrefix("Connected") ? Color.green : Color.orange)
                        .frame(width: 8, height: 8)
                    Text(state.connectionStatus)
                        .font(.caption)
                }

                // 심박
                HStack {
                    Text("심박")
                        .font(.caption)
                    Text("\(state.heartRateBPM) BPM")
                        .font(.caption.bold())
                }

                // 최근 수신 메시지
                if !state.lastMessage.isEmpty {
                    Text("수신")
                        .font(.caption2)
                    Text(state.lastMessage)
                        .font(.caption2)
                        .lineLimit(3)
                }

                // 마지막 전송
                if let sent = state.lastSentAt {
                    Text("마지막 전송: \(sent, style: .time)")
                        .font(.caption2)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding()
        }
        .overlay(alignment: .top) {
            if let msg = state.toastMessage {
                ToastBanner(message: msg, isError: state.isToastError)
                    .padding(.top, 4)
            }
        }
        .onAppear { state.onAppear() }
        .onDisappear { state.onDisappear() }
    }
}

#Preview {
    ContentView()
}
