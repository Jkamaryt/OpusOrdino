//
//  TaskModels.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

enum TaskStatus: String, CaseIterable, Codable, Sendable, Identifiable {
    case todo = "todo"
    case inProgress = "in_progress"
    case done = "done"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .todo: "To Do"
        case .inProgress: "In Progress"
        case .done: "Done"
        }
    }

    var systemImage: String {
        switch self {
        case .todo: "circle"
        case .inProgress: "clock.arrow.circlepath"
        case .done: "checkmark.circle.fill"
        }
    }

    var next: TaskStatus {
        switch self {
        case .todo: .inProgress
        case .inProgress: .done
        case .done: .todo
        }
    }

    var tintColor: Color {
        switch self {
        case .todo: .secondary
        case .inProgress: Color(hex: "#B56B15")
        case .done: Color(hex: "#1E6B52")
        }
    }
}

enum TaskPriority: Int, CaseIterable, Codable, Sendable, Identifiable {
    case low = 0
    case medium = 1
    case high = 2

    var id: Int { rawValue }

    var label: String {
        switch self {
        case .low: "Low"
        case .medium: "Medium"
        case .high: "High"
        }
    }

    var systemImage: String {
        switch self {
        case .low: "arrow.down"
        case .medium: "minus"
        case .high: "exclamationmark.2"
        }
    }

    var tintColor: Color {
        switch self {
        case .low: .secondary
        case .medium: Color(hex: "#23759B")
        case .high: Color(hex: "#A84432")
        }
    }
}

struct FlowIconOption: Identifiable, Hashable, Sendable {
    let key: String
    let symbolName: String
    let label: String

    var id: String { key }

    static let all: [FlowIconOption] = [
        FlowIconOption(key: "checklist", symbolName: "checklist", label: "Checklist"),
        FlowIconOption(key: "bolt", symbolName: "bolt.fill", label: "Focus"),
        FlowIconOption(key: "briefcase", symbolName: "briefcase.fill", label: "Work"),
        FlowIconOption(key: "book", symbolName: "book.fill", label: "Study"),
        FlowIconOption(key: "sparkles", symbolName: "sparkles", label: "Creative"),
        FlowIconOption(key: "leaf", symbolName: "leaf.fill", label: "Wellness"),
        FlowIconOption(key: "hammer", symbolName: "hammer.fill", label: "Build"),
        FlowIconOption(key: "target", symbolName: "target", label: "Goal"),
    ]

    static func symbol(for key: String) -> String {
        all.first(where: { $0.key == key })?.symbolName ?? "checklist"
    }
}

struct FlowColorOption: Identifiable, Hashable, Sendable {
    let hex: String
    let name: String

    var id: String { hex }

    var color: Color { Color(hex: hex) }

    static let all: [FlowColorOption] = [
        FlowColorOption(hex: "#00506E", name: "Deep Teal"),
        FlowColorOption(hex: "#23759B", name: "Ocean"),
        FlowColorOption(hex: "#613A73", name: "Plum"),
        FlowColorOption(hex: "#1E6B52", name: "Forest"),
        FlowColorOption(hex: "#B56B15", name: "Amber"),
        FlowColorOption(hex: "#A84432", name: "Terracotta"),
    ]
}

enum FlowCategoryPresets {
    static let all: [String] = [
        "Work",
        "Personal",
        "Study",
        "Creative",
        "Health",
        "Home",
    ]
}

@Model
final class TaskFlow {
    @Attribute(.unique) var id: UUID
    var title: String
    var category: String
    var colorHex: String
    var iconKey: String
    var notes: String
    var isPinned: Bool
    var sortOrder: Int
    var createdAt: Date
    var updatedAt: Date

    @Relationship(deleteRule: .cascade, inverse: \TaskItem.flow)
    var tasks: [TaskItem] = []

    init(
        id: UUID = UUID(),
        title: String,
        category: String = "Personal",
        colorHex: String = "#00506E",
        iconKey: String = "checklist",
        notes: String = "",
        isPinned: Bool = false,
        sortOrder: Int = 0,
        createdAt: Date = Date(),
        updatedAt: Date = Date()
    ) {
        self.id = id
        self.title = title
        self.category = category
        self.colorHex = colorHex
        self.iconKey = iconKey
        self.notes = notes
        self.isPinned = isPinned
        self.sortOrder = sortOrder
        self.createdAt = createdAt
        self.updatedAt = updatedAt
    }

    var orderedTasks: [TaskItem] {
        tasks.sorted { lhs, rhs in
            if lhs.sortOrder != rhs.sortOrder {
                return lhs.sortOrder < rhs.sortOrder
            }
            return lhs.createdAt < rhs.createdAt
        }
    }

    var totalTaskCount: Int { tasks.count }

    var completedTaskCount: Int {
        tasks.filter { $0.status == .done }.count
    }

    var inProgressTaskCount: Int {
        tasks.filter { $0.status == .inProgress }.count
    }

    var remainingTaskCount: Int {
        totalTaskCount - completedTaskCount
    }

    var completionProgress: Double {
        guard totalTaskCount > 0 else { return 0 }
        return Double(completedTaskCount) / Double(totalTaskCount)
    }

    var isCompleted: Bool {
        totalTaskCount > 0 && completedTaskCount == totalTaskCount
    }

    var accentColor: Color {
        Color(hex: colorHex)
    }

    var symbolName: String {
        FlowIconOption.symbol(for: iconKey)
    }

    var nextActionableTask: TaskItem? {
        if let active = orderedTasks.first(where: { $0.status == .inProgress }) {
            return active
        }
        return orderedTasks.first(where: { $0.status == .todo })
    }
}

@Model
final class TaskItem {
    @Attribute(.unique) var id: UUID
    var title: String
    var details: String
    var statusRaw: String
    var priorityRaw: Int
    var dueDate: Date?
    var sortOrder: Int
    var createdAt: Date
    var updatedAt: Date
    var flow: TaskFlow?

    init(
        id: UUID = UUID(),
        title: String,
        details: String = "",
        status: TaskStatus = .todo,
        priority: TaskPriority = .medium,
        dueDate: Date? = nil,
        sortOrder: Int = 0,
        createdAt: Date = Date(),
        updatedAt: Date = Date(),
        flow: TaskFlow? = nil
    ) {
        self.id = id
        self.title = title
        self.details = details
        self.statusRaw = status.rawValue
        self.priorityRaw = priority.rawValue
        self.dueDate = dueDate
        self.sortOrder = sortOrder
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.flow = flow
    }

    var status: TaskStatus {
        get { TaskStatus(rawValue: statusRaw) ?? .todo }
        set {
            statusRaw = newValue.rawValue
            updatedAt = Date()
        }
    }

    var priority: TaskPriority {
        get { TaskPriority(rawValue: priorityRaw) ?? .medium }
        set {
            priorityRaw = newValue.rawValue
            updatedAt = Date()
        }
    }

    var isOverdue: Bool {
        guard let dueDate, status != .done else { return false }
        return Calendar.current.startOfDay(for: dueDate) < Calendar.current.startOfDay(for: Date())
    }

    var isDueToday: Bool {
        guard let dueDate, status != .done else { return false }
        return Calendar.current.isDateInToday(dueDate)
    }
}

extension Color {
    init(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&int)
        let r, g, b: Double
        if cleaned.count == 6 {
            r = Double((int >> 16) & 0xFF) / 255.0
            g = Double((int >> 8) & 0xFF) / 255.0
            b = Double(int & 0xFF) / 255.0
        } else {
            r = 0.0
            g = 0.31
            b = 0.43
        }
        self.init(.sRGB, red: r, green: g, blue: b, opacity: 1.0)
    }
}
