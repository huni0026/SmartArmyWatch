//
//  ToastBanner.swift
//  SmartArmyWatchWatch
//
//  토스트 유사 배너 (잠깐 표시 후 자동 사라짐)
//

import SwiftUI

struct ToastBanner: View {
    let message: String
    let isError: Bool
    var body: some View {
        Text(message)
            .font(.caption2)
            .lineLimit(2)
            .padding(.horizontal, 8)
            .padding(.vertical, 6)
            .background(isError ? Color.red.opacity(0.9) : Color.primary.opacity(0.8))
            .foregroundColor(isError ? .white : Color(.systemBackground))
            .cornerRadius(8)
    }
}
