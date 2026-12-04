//
//  TaskFlowDetailView.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

enum StepStatusFilter: String, CaseIterable, Identifiable {
    case all = "All"
    case todo = "To Do"
    case inProgress = "In Progress"
    case done = "Done"

    var id: String { rawValue }

    func matches(_ status: TaskStatus) -> Bool {
        switch self {
        case .all: true
        case .todo: status == .todo
        case .inProgress: status == .inProgress
        case .done: status == .done
        }
    }
}

struct TaskFlowDetailView: View {
    @Environment(\.modelContext) private var modelContext

    let flow: TaskFlow
    let onDeleted: () -> Void

    @State private var quickStepTitle = ""
    @State private var statusFilter: StepStatusFilter = .all
    @State private var showingEditFlow = false
    @State private var showingAddTask = false
    @State private var taskToEdit: TaskItem?
    @State private var showingDeleteConfirm = false

    private var orderedTasks: [TaskItem] {
        flow.orderedTasks
    }

    private var visibleTasks: [TaskItem] {
        orderedTasks.filter { statusFilter.matches($0.status) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                headerCard
                if flow.isCompleted {
                    HStack(spacing: 12) {
                        Image(systemName: "checkmark.seal.fill")
                            .font(.title2)
                            .foregroundStyle(Color(hex: "#1E6B52"))
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Flow Complete!")
                                .font(.subheadline.bold())
                                .foregroundStyle(Color(hex: "#1E6B52"))
                            Text("All \(flow.totalTaskCount) steps finished.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Button {
                            withAnimation(.easeInOut(duration: 0.25)) {
                                LocalStore.resetFlowProgress(flow, in: modelContext)
                            }
                        } label: {
                            Label("Run Again", systemImage: "arrow.counterclockwise")
                                .font(.caption.weight(.semibold))
                        }
                        .buttonStyle(.bordered)
                    }
                    .padding(14)
                    .background(Color(hex: "#1E6B52").opacity(0.12), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                }
                quickAddBar
                filterBar

                if visibleTasks.isEmpty {
                    emptyStepsState
                } else {
                    LazyVStack(spacing: 10) {
                        ForEach(visibleTasks) { task in
                            let indexInFullOrder = orderedTasks.firstIndex(where: { $0.id == task.id }) ?? 0
                            TaskStepRow(
                                task: task,
                                accentColor: flow.accentColor,
                                canMoveUp: statusFilter == .all && indexInFullOrder > 0,
                                canMoveDown: statusFilter == .all && indexInFullOrder < orderedTasks.count - 1,
                                onToggleDone: { LocalStore.toggleTaskCompletion(task, in: modelContext) },
                                onCycleStatus: { LocalStore.cycleTaskStatus(task, in: modelContext) },
                                onMoveUp: { LocalStore.moveTask(task, offset: -1, in: modelContext) },
                                onMoveDown: { LocalStore.moveTask(task, offset: 1, in: modelContext) },
                                onEdit: { taskToEdit = task },
                                onDelete: { LocalStore.deleteTask(task, in: modelContext) }
                            )
                        }
                    }
                }
            }
            .padding(20)
        }
        .navigationTitle(flow.title)
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button {
                    showingAddTask = true
                } label: {
                    Label("Add Step", systemImage: "plus")
                }

                Menu {
                    Button {
                        showingEditFlow = true
                    } label: {
                        Label("Edit Flow", systemImage: "pencil")
                    }

                    Button {
                        LocalStore.togglePin(flow, in: modelContext)
                    } label: {
                        Label(flow.isPinned ? "Unpin Flow" : "Pin Flow", systemImage: flow.isPinned ? "pin.slash" : "pin")
                    }

                    Button {
                        let _ = LocalStore.duplicateFlow(flow, in: modelContext)
                    } label: {
                        Label("Duplicate Flow", systemImage: "doc.on.doc")
                    }

                    if flow.completedTaskCount > 0 || flow.inProgressTaskCount > 0 {
                        Button {
                            LocalStore.resetFlowProgress(flow, in: modelContext)
                        } label: {
                            Label("Reset All Steps to To Do", systemImage: "arrow.counterclockwise")
                        }
                    }

                    if flow.completedTaskCount > 0 {
                        Button {
                            LocalStore.clearCompletedTasks(in: flow, context: modelContext)
                        } label: {
                            Label("Clear Completed Steps", systemImage: "trash.slash")
                        }
                    }

                    Divider()

                    Button(role: .destructive) {
                        showingDeleteConfirm = true
                    } label: {
                        Label("Delete Flow", systemImage: "trash")
                    }
                } label: {
                    Label("Flow Actions", systemImage: "ellipsis.circle")
                }
            }
        }
        .sheet(isPresented: $showingEditFlow) {
            FlowEditorSheet(editingFlow: flow)
        }
        .sheet(isPresented: $showingAddTask) {
            TaskEditorSheet(flow: flow)
        }
        .sheet(item: $taskToEdit) { task in
            TaskEditorSheet(flow: flow, editingTask: task)
        }
        .confirmationDialog(
            "Delete “\(flow.title)”?",
            isPresented: $showingDeleteConfirm,
            titleVisibility: .visible
        ) {
            Button("Delete Flow & All Steps", role: .destructive) {
                LocalStore.deleteFlow(flow, in: modelContext)
                onDeleted()
            }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("All \(flow.totalTaskCount) local step(s) in this flow will be permanently deleted from this device.")
        }
    }

    private var headerCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .top, spacing: 14) {
                Image(systemName: flow.symbolName)
                    .font(.title2)
                    .foregroundStyle(.white)
                    .frame(width: 48, height: 48)
                    .background(flow.accentColor, in: RoundedRectangle(cornerRadius: 14, style: .continuous))

                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 8) {
                        Text(flow.title)
                            .font(.title2.bold())
                        if flow.isPinned {
                            Image(systemName: "pin.fill")
                                .font(.caption)
                                .foregroundStyle(flow.accentColor)
                        }
                    }

                    HStack(spacing: 8) {
                        Text(flow.category)
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 9)
                            .padding(.vertical, 3)
                            .background(flow.accentColor.opacity(0.15), in: Capsule())
                            .foregroundStyle(flow.accentColor)

                        Label("Stored Locally", systemImage: "internaldrive")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }

                Spacer()
            }

            if !flow.notes.isEmpty {
                Text(flow.notes)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }

            VStack(alignment: .leading, spacing: 6) {
                ProgressView(value: flow.completionProgress)
                    .tint(flow.accentColor)
                HStack {
                    Text("\(flow.completedTaskCount) of \(flow.totalTaskCount) steps completed")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                    Spacer()
                    Text("\(Int((flow.completionProgress * 100).rounded()))%")
                        .font(.caption.bold())
                        .foregroundStyle(flow.accentColor)
                        .monospacedDigit()
                }
            }
        }
        .padding(18)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .strokeBorder(flow.accentColor.opacity(0.22), lineWidth: 1)
        )
    }

    private var quickAddBar: some View {
        HStack(spacing: 10) {
            TextField("Quick add a step to this flow...", text: $quickStepTitle)
                .textFieldStyle(.plain)
                .onSubmit(addQuickStep)

            Button(action: addQuickStep) {
                Label("Add", systemImage: "plus.circle.fill")
                    .font(.subheadline.weight(.semibold))
            }
            .buttonStyle(.borderedProminent)
            .tint(flow.accentColor)
            .disabled(quickStepTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(.background, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(Color.primary.opacity(0.12), lineWidth: 1)
        )
    }

    private var filterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(StepStatusFilter.allCases) { filter in
                    let count = orderedTasks.filter { filter.matches($0.status) }.count
                    let selected = statusFilter == filter
                    Button {
                        statusFilter = filter
                    } label: {
                        Text("\(filter.rawValue) (\(count))")
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 12)
                            .padding(.vertical, 6)
                            .background(
                                selected ? flow.accentColor : Color.secondary.opacity(0.14),
                                in: Capsule()
                            )
                            .foregroundStyle(selected ? .white : .primary)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var emptyStepsState: some View {
        ContentUnavailableView {
            Label(
                orderedTasks.isEmpty ? "No Steps Yet" : "No \(statusFilter.rawValue) Steps",
                systemImage: orderedTasks.isEmpty ? "checklist" : "line.3.horizontal.decrease.circle"
            )
        } description: {
            Text(
                orderedTasks.isEmpty
                    ? "Use the quick-add box above or tap + to add your first step."
                    : "Switch filter to see the other steps in this flow."
            )
        } actions: {
            if orderedTasks.isEmpty {
                Button("Add Detailed Step") {
                    showingAddTask = true
                }
                .buttonStyle(.borderedProminent)
                .tint(flow.accentColor)
            } else {
                Button("Show All Steps") {
                    statusFilter = .all
                }
                .buttonStyle(.bordered)
            }
        }
        .frame(maxWidth: .infinity, minHeight: 220)
    }

    private func addQuickStep() {
        let trimmed = quickStepTitle.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        LocalStore.addTask(to: flow, in: modelContext, title: trimmed)
        quickStepTitle = ""
    }
}

private struct TaskStepRow: View {
    let task: TaskItem
    let accentColor: Color
    let canMoveUp: Bool
    let canMoveDown: Bool
    let onToggleDone: () -> Void
    let onCycleStatus: () -> Void
    let onMoveUp: () -> Void
    let onMoveDown: () -> Void
    let onEdit: () -> Void
    let onDelete: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Button(action: onToggleDone) {
                Image(systemName: task.status == .done ? "checkmark.circle.fill" : "circle")
                    .font(.title3)
                    .foregroundStyle(task.status == .done ? Color(hex: "#1E6B52") : accentColor)
            }
            .buttonStyle(.plain)
            .padding(.top, 2)
            .accessibilityLabel(task.status == .done ? "Mark incomplete" : "Mark complete")

            VStack(alignment: .leading, spacing: 6) {
                Text(task.title)
                    .font(.body.weight(.medium))
                    .strikethrough(task.status == .done, color: .secondary)
                    .foregroundStyle(task.status == .done ? .secondary : .primary)

                if !task.details.isEmpty {
                    Text(task.details)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(3)
                }

                HStack(spacing: 8) {
                    Button(action: onCycleStatus) {
                        Label(task.status.label, systemImage: task.status.systemImage)
                            .font(.caption2.weight(.semibold))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(task.status.tintColor.opacity(0.14), in: Capsule())
                            .foregroundStyle(task.status.tintColor)
                    }
                    .buttonStyle(.plain)
                    .help("Tap to advance status")

                    Label(task.priority.label, systemImage: task.priority.systemImage)
                        .font(.caption2.weight(.medium))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(task.priority.tintColor.opacity(0.12), in: Capsule())
                        .foregroundStyle(task.priority.tintColor)

                    if let dueDate = task.dueDate {
                        Label(
                            dueDate.formatted(date: .abbreviated, time: .omitted),
                            systemImage: "calendar"
                        )
                        .font(.caption2.weight(.medium))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(
                            (task.isOverdue ? Color.red : Color.secondary).opacity(0.14),
                            in: Capsule()
                        )
                        .foregroundStyle(task.isOverdue ? .red : .secondary)
                    }
                }
            }

            Spacer(minLength: 4)

            HStack(spacing: 4) {
                if canMoveUp {
                    Button(action: onMoveUp) {
                        Image(systemName: "chevron.up")
                            .font(.caption.weight(.semibold))
                            .frame(width: 26, height: 26)
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel("Move step up")
                }

                if canMoveDown {
                    Button(action: onMoveDown) {
                        Image(systemName: "chevron.down")
                            .font(.caption.weight(.semibold))
                            .frame(width: 26, height: 26)
                    }
                    .buttonStyle(.borderless)
                    .accessibilityLabel("Move step down")
                }

                Menu {
                    Button(action: onEdit) {
                        Label("Edit Step", systemImage: "pencil")
                    }
                    Button(action: onCycleStatus) {
                        Label("Advance to \(task.status.next.label)", systemImage: task.status.next.systemImage)
                    }
                    if canMoveUp {
                        Button(action: onMoveUp) {
                            Label("Move Up", systemImage: "arrow.up")
                        }
                    }
                    if canMoveDown {
                        Button(action: onMoveDown) {
                            Label("Move Down", systemImage: "arrow.down")
                        }
                    }
                    Divider()
                    Button(role: .destructive, action: onDelete) {
                        Label("Delete Step", systemImage: "trash")
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .font(.subheadline)
                        .frame(width: 28, height: 28)
                        .foregroundStyle(.secondary)
                }
                .menuStyle(.borderlessButton)
            }
        }
        .padding(14)
        .background(.background, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(Color.primary.opacity(0.08), lineWidth: 1)
        )
    }
}
