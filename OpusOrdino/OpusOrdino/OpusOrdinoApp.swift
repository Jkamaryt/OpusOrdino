//
//  OpusOrdinoApp.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

@main
struct OpusOrdinoApp: App {
    private let modelContainer: ModelContainer

    init() {
        do {
            let container = try LocalStore.makeModelContainer(inMemory: false)
            LocalStore.seedStarterFlowsIfNeeded(in: container.mainContext)
            self.modelContainer = container
        } catch {
            fatalError("Failed to initialize local OpusOrdino storage: \(error)")
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        .modelContainer(modelContainer)
        #if os(macOS)
        .defaultSize(width: 1120, height: 740)
        #endif
    }
}
