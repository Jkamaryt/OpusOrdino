//
//  OpusOrdinoTests.swift
//  OpusOrdinoTests
//

import Foundation
import SwiftData
import Testing
@testable import OpusOrdino

@MainActor
struct OpusOrdinoTests {

    @Test func createFlowAndStepsUpdatesProgress() throws {
        let container = try LocalStore.makeModelContainer(inMemory: true)
        let context = container.mainContext

        let flow = LocalStore.createFlow(
            in: context,
            title: "Evening Routine",
            category: "Personal",
            colorHex: "#00506E",
            iconKey: "bolt",
            notes: "Wind down locally",
            isPinned: true
        )

        let step1 = LocalStore.addTask(to: flow, in: context, title: "Stretch", priority: .medium)
        let step2 = LocalStore.addTask(to: flow, in: context, title: "Read 20 pages", priority: .high)

        #expect(flow.totalTaskCount == 2)
        #expect(flow.completedTaskCount == 0)
        #expect(flow.completionProgress == 0.0)
        #expect(flow.nextActionableTask?.id == step1.id)

        LocalStore.toggleTaskCompletion(step1, in: context)
        #expect(flow.completedTaskCount == 1)
        #expect(flow.completionProgress == 0.5)
        #expect(flow.nextActionableTask?.id == step2.id)

        LocalStore.cycleTaskStatus(step2, in: context)
        #expect(step2.status == .inProgress)
        #expect(flow.inProgressTaskCount == 1)

        LocalStore.cycleTaskStatus(step2, in: context)
        #expect(step2.status == .done)
        #expect(flow.isCompleted)
    }

    @Test func reorderAndResetStepsWorks() throws {
        let container = try LocalStore.makeModelContainer(inMemory: true)
        let context = container.mainContext

        let flow = LocalStore.createFlow(
            in: context,
            title: "Build Release",
            category: "Work",
            colorHex: "#1E6B52",
            iconKey: "hammer",
            notes: "",
            isPinned: false
        )

        let first = LocalStore.addTask(to: flow, in: context, title: "Step A", status: .done)
        let second = LocalStore.addTask(to: flow, in: context, title: "Step B", status: .inProgress)
        let third = LocalStore.addTask(to: flow, in: context, title: "Step C", status: .todo)

        LocalStore.moveTask(third, offset: -1, in: context)
        #expect(flow.orderedTasks.map(\.id) == [first.id, third.id, second.id])

        LocalStore.resetFlowProgress(flow, in: context)
        #expect(flow.completedTaskCount == 0)
        #expect(flow.inProgressTaskCount == 0)
        #expect(flow.orderedTasks.allSatisfy { $0.status == .todo })
    }

    @Test func deleteFlowCascadesLocalSteps() throws {
        let container = try LocalStore.makeModelContainer(inMemory: true)
        let context = container.mainContext

        let flow = LocalStore.createFlow(
            in: context,
            title: "Temporary Flow",
            category: "Home",
            colorHex: "#613A73",
            iconKey: "checklist",
            notes: "",
            isPinned: false
        )
        LocalStore.addTask(to: flow, in: context, title: "Step 1")
        LocalStore.addTask(to: flow, in: context, title: "Step 2")

        LocalStore.deleteFlow(flow, in: context)

        let remainingFlows = try context.fetch(FetchDescriptor<TaskFlow>())
        let remainingTasks = try context.fetch(FetchDescriptor<TaskItem>())
        #expect(remainingFlows.isEmpty)
        #expect(remainingTasks.isEmpty)
    }

    @Test func starterSeedRunsOnlyOnce() throws {
        let container = try LocalStore.makeModelContainer(inMemory: true)
        let context = container.mainContext
        let suiteName = "OpusOrdinoTests.\(UUID().uuidString)"
        let defaults = try #require(UserDefaults(suiteName: suiteName))
        defer { defaults.removePersistentDomain(forName: suiteName) }

        LocalStore.seedStarterFlowsIfNeeded(in: context, defaults: defaults)
        let initialFlows = try context.fetch(FetchDescriptor<TaskFlow>())
        #expect(initialFlows.count == 2)

        for flow in initialFlows {
            LocalStore.deleteFlow(flow, in: context)
        }
        #expect(try context.fetchCount(FetchDescriptor<TaskFlow>()) == 0)

        // Calling seed again should NOT recreate deleted starter flows
        LocalStore.seedStarterFlowsIfNeeded(in: context, defaults: defaults)
        #expect(try context.fetchCount(FetchDescriptor<TaskFlow>()) == 0)
    }

    @Test func duplicateFlowAndClearCompletedWorks() throws {
        let container = try LocalStore.makeModelContainer(inMemory: true)
        let context = container.mainContext

        let original = LocalStore.createFlow(
            in: context,
            title: "Weekly Review",
            category: "Work",
            colorHex: "#00506E",
            iconKey: "checklist",
            notes: "Friday cadence",
            isPinned: true
        )
        LocalStore.addTask(to: original, in: context, title: "Clear notes", status: .done)
        LocalStore.addTask(to: original, in: context, title: "Plan next week", status: .todo)

        let copy = LocalStore.duplicateFlow(original, in: context)
        #expect(copy.title == "Weekly Review (Copy)")
        #expect(!copy.isPinned)
        #expect(copy.totalTaskCount == 2)
        #expect(copy.completedTaskCount == 0)

        LocalStore.clearCompletedTasks(in: original, context: context)
        #expect(original.totalTaskCount == 1)
        #expect(original.orderedTasks.first?.title == "Plan next week")
    }
}
