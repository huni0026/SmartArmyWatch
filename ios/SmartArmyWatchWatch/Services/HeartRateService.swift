//
//  HeartRateService.swift
//  SmartArmyWatchWatch
//
//  HealthKit 심박수 조회 (watchOS)
//

import Foundation
import Combine
import HealthKit

final class HeartRateService: ObservableObject {
    private let store = HKHealthStore()
    private var query: HKAnchoredObjectQuery?

    @Published private(set) var lastHeartRate: Int = 0
    @Published private(set) var errorMessage: String?

    var currentBPM: Int { lastHeartRate }

    func requestAuthorization() {
        guard HKHealthStore.isHealthDataAvailable() else {
            errorMessage = "HealthKit 사용 불가"
            return
        }
        let types: Set<HKObjectType> = [HKObjectType.quantityType(forIdentifier: .heartRate)!]
        store.requestAuthorization(toShare: [], read: types) { [weak self] success, error in
            DispatchQueue.main.async {
                if !success {
                    self?.errorMessage = error?.localizedDescription ?? "심박 권한 거부"
                }
            }
        }
    }

    func startObserving() {
        guard let type = HKQuantityType.quantityType(forIdentifier: .heartRate) else { return }
        let predicate = HKQuery.predicateForSamples(withStart: Date().addingTimeInterval(-60), end: nil, options: .strictStartDate)

        query = HKAnchoredObjectQuery(
            type: type,
            predicate: predicate,
            anchor: nil,
            limit: HKObjectQueryNoLimit
        ) { [weak self] _, samples, _, _, error in
            self?.processSamples(samples)
        }
        query?.updateHandler = { [weak self] _, samples, _, _, _ in
            self?.processSamples(samples)
        }
        store.execute(query!)
    }

    func stopObserving() {
        guard let q = query else { return }
        store.stop(q)
        query = nil
    }

    private func processSamples(_ samples: [HKSample]?) {
        guard let samples = samples as? [HKQuantitySample],
              let last = samples.sorted(by: { $0.startDate > $1.startDate }).first else { return }
        let bpm = Int(last.quantity.doubleValue(for: HKUnit(from: "count/min")))
        DispatchQueue.main.async { [weak self] in
            self?.lastHeartRate = bpm
        }
    }
}
