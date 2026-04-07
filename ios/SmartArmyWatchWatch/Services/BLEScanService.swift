//
//  BLEScanService.swift
//  SmartArmyWatchWatch
//
//  BLE 스캔 (앱 활성 시에만) — Android BeaconScanMonitor 대응
//

import Foundation
import Combine
import CoreBluetooth

final class BLEScanService: NSObject, ObservableObject {
    private var central: CBCentralManager?
    private var isScanning = false

    @Published private(set) var discoveredBeaconId: String?
    @Published private(set) var beaconRssi: Int?
    @Published private(set) var isAvailable = false

    override init() {
        super.init()
        central = CBCentralManager(delegate: self, queue: nil)
    }

    func startScanning() {
        guard let central = central, central.state == .poweredOn, !isScanning else { return }
        isScanning = true
        central.scanForPeripherals(withServices: nil, options: [CBCentralManagerScanOptionAllowDuplicatesKey: false])
    }

    func stopScanning() {
        central?.stopScan()
        isScanning = false
    }
}

extension BLEScanService: CBCentralManagerDelegate {
    func centralManagerDidUpdateState(_ central: CBCentralManager) {
        DispatchQueue.main.async { [weak self] in
            self?.isAvailable = (central.state == .poweredOn)
        }
    }

    func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral, advertisementData: [String: Any], rssi RSSI: NSNumber) {
        let name = peripheral.name ?? advertisementData[CBAdvertisementDataLocalNameKey] as? String ?? ""
        let identifier = peripheral.identifier.uuidString
        let id = name.isEmpty ? identifier : name
        DispatchQueue.main.async { [weak self] in
            self?.discoveredBeaconId = id
            self?.beaconRssi = RSSI.intValue
        }
    }
}
