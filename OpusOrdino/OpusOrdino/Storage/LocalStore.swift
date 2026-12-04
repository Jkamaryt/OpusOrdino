//
//  LocalStore.swift
//  OpusOrdino
//
//  Strictly on-device SwiftData store with CloudKit and App Group sharing disabled.
//

import Foundation
import SwiftData

enum LocalStore {
    static let seededDefaultsKey = "com.jackkamaryt.opusordino.local.hasSeededStarterFlows"

    static func makeModelContainer(inMemory: Bool = false) throws -> ModelContainer {
        let schema = Schema([
            TaskFlow.self,
            TaskItem.self,
        ])
        let configuration = ModelConfiguration(
            "OpusOrdinoLocal",
            schema: schema,
            isStoredInMemoryOnly: inMemory,
            allowsSave: true,
            groupContainer: .none,
            cloudKitDatabase: .none
        )
        return try ModelContainer(for: schema, configurations: [configuration])
    }

    static func seedStarterFlowsIfNeeded(
        in context: ModelContext,
        defaults: UserDefaults = .standard
    ) {
        guard !defaults.bool(forKey: seededDefaultsKey) else { return }

        let existingCount = (try? context.fetchCount(FetchDescriptor<TaskFlow>())) ?? 0
        guard existingCount == 0 else {
            defaults.set(true, forKey: seededDefaultsKey)
            return
        }

        let now = Date()
        let dailyFlow = TaskFlow(
            title: "Daily Focus Flow",
            category: "Personal",
            colorHex: "#00506E",
            iconKey: "bolt",
            notes: "A repeatable solo routine saved locally on this device.",
            isPinned: true,
            sortOrder: 0,
            createdAt: now,
            updatedAt: now
        )
        context.insert(dailyFlow)

        let dailySteps: [(String, String, TaskStatus, TaskPriority)] = [
            ("Pick top 3 priorities for today", "Keep the list realistic and focused.", .done, .high),
            ("Complete first deep-work block", "Silence notifications for 60 minutes.", .inProgress, .high),
            ("Clear inbox and quick follow-ups", "Handle anything under two minutes.", .todo, .medium),
            ("End-of-day wrap-up & tomorrow's prep", "Reset workspace and review progress.", .todo, .low),
        ]

        for (index, step) in dailySteps.enumerated() {
            let item = TaskItem(
                title: step.0,
                details: step.1,
                status: step.2,
                priority: step.3,
                sortOrder: index,
                createdAt: now,
                updatedAt: now,
                flow: dailyFlow
            )
            context.insert(item)
        }

        let projectFlow = TaskFlow(
            title: "Project Launch Checklist",
            category: "Work",
            colorHex: "#1E6B52",
            iconKey: "hammer",
            notes: "Track milestones from planning through final release.",
            isPinned: false,
            sortOrder: 1,
            createdAt: now,
            updatedAt: now
        )
        context.insert(projectFlow)

        let projectSteps: [(String, String, TaskStatus, TaskPriority)] = [
            ("Define core scope and deliverables", "Capture acceptance criteria.", .done, .high),
            ("Build core features and local tests", "Verify key workflows offline.", .todo, .high),
            ("Final polish & release review", "Check edge cases before shipping.", .todo, .medium),
        ]

        for (index, step) in projectSteps.enumerated() {
            let item = TaskItem(
                title: step.0,
                details: step.1,
                status: step.2,
                priority: step.3,
                sortOrder: index,
                createdAt: now,
                updatedAt: now,
                flow: projectFlow
            )
            context.insert(item)
        }

        try? context.save()
        defaults.set(true, forKey: seededDefaultsKey)
    }

    @discardableResult
    static func createFlow(
        in context: ModelContext,
        title: String,
        category: String,
        colorHex: String,
        iconKey: String,
        notes: String,
        isPinned: Bool
    ) -> TaskFlow {
        let trimmedTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedCategory = category.trimmingCharacters(in: .whitespacesAndNewlines)
        let existingCount = (try? context.fetchCount(FetchDescriptor<TaskFlow>())) ?? 0
        let now = Date()

        let flow = TaskFlow(
            title: trimmedTitle.isEmpty ? "Untitled Flow" : trimmedTitle,
            category: trimmedCategory.isEmpty ? "Personal" : trimmedCategory,
            colorHex: colorHex,
            iconKey: iconKey,
            notes: notes.trimmingCharacters(in: .whitespacesAndNewlines),
            isPinned: isPinned,
            sortOrder: existingCount,
            createdAt: now,
            updatedAt: now
        )
        context.insert(flow)
        try? context.save()
        return flow
    }

    static func updateFlow(
        _ flow: TaskFlow,
        in context: ModelContext,
        title: String,
        category: String,
        colorHex: String,
        iconKey: String,
        notes: String,
        isPinned: Bool
    ) {
        let trimmedTitle = title.trimmingCharacters(in: .whitespacesAndNewlines)
        let trimmedCategory = category.trimmingCharacters(in: .whitespacesAndNewlines)
        flow.title = trimmedTitle.isEmpty ? flow.title : trimmedTitle
        flow.category = trimmedCategory.isEmpty ? "Personal" : trimmedCategory
        flow.colorHex = colorHex
        flow.iconKey = iconKey
        flow.notes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        flow.isPinned = isPinned
        flow.updatedAt = Date()
        try? context.save()
    }

    static func togglePin(_ flow: TaskFlow, in context: ModelContext) {
        flow.isPinned.toggle()
        flow.updatedAt = Date()
        try? context.save()
    }

    static func resetFlowProgress(_ flow: TaskFlow, in context: ModelContext) {
        let now = Date()
        for task in flow.tasks {
            task.statusRaw = TaskStatus.todo.rawValue
            task.updatedAt = now
        }
        flow.updatedAt = now
        try? context.save()
    }

    static func deleteFlow(_ flow: TaskFlow, in context: ModelContext) {
        context.delete(flow)
        try? context.save()
    }

    @discardableResult
    static func duplicateFlow(_ flow: TaskFlow, in context: ModelContext) -> TaskFlow {
        let copy = createFlow(
            in: context,
            title: "\(flow.title) (Copy)",
            category: flow.category,
            colorHex: flow.colorHex,
            iconKey: flow.iconKey,
            notes: flow.notes,
            isPinned: false
        )
        for step in flow.orderedTasks {
            addTask(
                to: copy,
                in: context,
                title: step.title,
                details: step.details,
                status: .todo,
                priority: step.priority,
                dueDate: step.dueDate
            )
        }
        return copy
    }

    static func clearCompletedTasks(in flow: TaskFlow, context: ModelContext) {
        let completed = flow.tasks.filter { $0.status == .done }
        for item in completed {
            context.delete(item)
        }
        flow.updatedAt = Date()
        reindexTasks(in: flow)
        try? context.save()
    }

    @discardableResult
    static func addTask(
        to flow: TaskFlow,
        in context: ModelContext,
        title: String,
        details: String = "",
        status: TaskStatus = .todo,
        priority: TaskPriority = .medium,
        dueDate: Date? = nil
    ) -> TaskItem {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        let nextOrder = (flow.tasks.map(\.sortOrder).max() ?? -1) + 1
        let now = Date()

        let item = TaskItem(
            title: trimmed.isEmpty ? "Untitled Step" : trimmed,
            details: details.trimmingCharacters(in: .whitespacesAndNewlines),
            status: status,
            priority: priority,
            dueDate: dueDate,
            sortOrder: nextOrder,
            createdAt: now,
            updatedAt: now,
            flow: flow
        )
        context.insert(item)
        flow.updatedAt = now
        try? context.save()
        return item
    }

    static func updateTask(
        _ task: TaskItem,
        in context: ModelContext,
        title: String,
        details: String,
        status: TaskStatus,
        priority: TaskPriority,
        dueDate: Date?
    ) {
        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmed.isEmpty {
            task.title = trimmed
        }
        task.details = details.trimmingCharacters(in: .whitespacesAndNewlines)
        task.statusRaw = status.rawValue
        task.priorityRaw = priority.rawValue
        task.dueDate = dueDate
        let now = Date()
        task.updatedAt = now
        task.flow?.updatedAt = now
        try? context.save()
    }

    static func toggleTaskCompletion(_ task: TaskItem, in context: ModelContext) {
        let nextStatus: TaskStatus = (task.status == .done) ? .todo : .done
        task.statusRaw = nextStatus.rawValue
        let now = Date()
        task.updatedAt = now
        task.flow?.updatedAt = now
        try? context.save()
    }

    static func cycleTaskStatus(_ task: TaskItem, in context: ModelContext) {
        task.statusRaw = task.status.next.rawValue
        let now = Date()
        task.updatedAt = now
        task.flow?.updatedAt = now
        try? context.save()
    }

    static func deleteTask(_ task: TaskItem, in context: ModelContext) {
        let parentFlow = task.flow
        context.delete(task)
        parentFlow?.updatedAt = Date()
        if let parentFlow {
            reindexTasks(in: parentFlow)
        }
        try? context.save()
    }

    static func moveTask(_ task: TaskItem, offset: Int, in context: ModelContext) {
        guard let flow = task.flow else { return }
        var ordered = flow.orderedTasks
        guard let currentIndex = ordered.firstIndex(where: { $0.id == task.id }) else { return }
        let targetIndex = currentIndex + offset
        guard targetIndex >= 0 && targetIndex < ordered.count else { return }

        let moved = ordered.remove(at: currentIndex)
        ordered.insert(moved, at: targetIndex)
        let now = Date()
        for (idx, item) in ordered.enumerated() {
            item.sortOrder = idx
            item.updatedAt = now
        }
        flow.updatedAt = now
        try? context.save()
    }

    private static func reindexTasks(in flow: TaskFlow) {
        let ordered = flow.orderedTasks
        for (idx, item) in ordered.enumerated() {
            item.sortOrder = idx
        }
    }
}
