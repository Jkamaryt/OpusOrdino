//
//  DashboardView.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

enum DashboardFlowFilter: String, CaseIterable, Identifiable {
    case all = "All"
    case active = "Active"
    case completed = "Completed"

    var id: String { rawValue }
}

struct DashboardView: View {
    @Environment(\.modelContext) private var modelContext

    let flows: [TaskFlow]
    let onSelectFlow: (TaskFlow) -> Void
    let onCreateFlow: () -> Void

    @State private var searchText = ""
    @State private var selectedCategory = "All"
    @State private var statusFilter: DashboardFlowFilter = .all
    @State private var flowToEdit: TaskFlow?
    @State private var flowToDelete: TaskFlow?

    private var availableCategories: [String] {
        let unique = Set(flows.map(\.category).filter { !$0.isEmpty })
        return ["All"] + unique.sorted()
    }

    private var filteredFlows: [TaskFlow] {
        flows.filter { flow in
            if selectedCategory != "All" && flow.category != selectedCategory {
                return false
            }
            switch statusFilter {
            case .all:
                break
            case .active:
                if flow.isCompleted { return false }
            case .completed:
                if !flow.isCompleted { return false }
            }
            let query = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
            if query.isEmpty { return true }
            if flow.title.localizedCaseInsensitiveContains(query)
                || flow.category.localizedCaseInsensitiveContains(query)
                || flow.notes.localizedCaseInsensitiveContains(query)
            {
                return true
            }
            return flow.tasks.contains { $0.title.localizedCaseInsensitiveContains(query) }
        }
    }

    private var totalTasks: Int {
        flows.reduce(0) { $0 + $1.totalTaskCount }
    }

    private var completedTasks: Int {
        flows.reduce(0) { $0 + $1.completedTaskCount }
    }

    private var inProgressTasks: Int {
        flows.reduce(0) { $0 + $1.inProgressTaskCount }
    }

    private var activeTasks: Int {
        totalTasks - completedTasks
    }

    private var overdueTasks: Int {
        flows.reduce(0) { sum, flow in
            sum + flow.tasks.filter(\.isOverdue).count
        }
    }

    private var dueTodayTasks: Int {
        flows.reduce(0) { sum, flow in
            sum + flow.tasks.filter(\.isDueToday).count
        }
    }

    private var overallProgress: Double {
        guard totalTasks > 0 else { return 0 }
        return Double(completedTasks) / Double(totalTasks)
    }

    private var timeGreeting: String {
        let hour = Calendar.current.component(.hour, from: Date())
        if hour < 12 { return "Good morning" }
        if hour < 17 { return "Good afternoon" }
        return "Good evening"
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                summaryBanner
                filterControls

                if filteredFlows.isEmpty {
                    emptyState
                } else {
                    LazyVGrid(
                        columns: [GridItem(.adaptive(minimum: 290, maximum: 420), spacing: 16)],
                        spacing: 16
                    ) {
                        ForEach(filteredFlows) { flow in
                            TaskFlowCard(
                                flow: flow,
                                onOpen: { onSelectFlow(flow) },
                                onTogglePin: { LocalStore.togglePin(flow, in: modelContext) },
                                onDuplicate: {
                                    let _ = LocalStore.duplicateFlow(flow, in: modelContext)
                                },
                                onEdit: { flowToEdit = flow },
                                onReset: { LocalStore.resetFlowProgress(flow, in: modelContext) },
                                onDelete: { flowToDelete = flow },
                                onQuickComplete: { nextStep in
                                    withAnimation(.easeInOut(duration: 0.25)) {
                                        LocalStore.toggleTaskCompletion(nextStep, in: modelContext)
                                    }
                                }
                            )
                        }
                    }
                }
            }
            .padding(20)
        }
        .navigationTitle("Dashboard")
        .searchable(text: $searchText, prompt: "Search flows or steps")
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button(action: onCreateFlow) {
                    Label("New Flow", systemImage: "plus")
                }
            }
        }
        .sheet(item: $flowToEdit) { flow in
            FlowEditorSheet(editingFlow: flow)
        }
        .confirmationDialog(
            "Delete Task Flow?",
            isPresented: Binding(
                get: { flowToDelete != nil },
                set: { if !$0 { flowToDelete = nil } }
            ),
            titleVisibility: .visible
        ) {
            Button("Delete Flow & All Steps", role: .destructive) {
                if let flowToDelete {
                    LocalStore.deleteFlow(flowToDelete, in: modelContext)
                }
                flowToDelete = nil
            }
            Button("Cancel", role: .cancel) {
                flowToDelete = nil
            }
        } message: {
            if let flowToDelete {
                Text("“\(flowToDelete.title)” and its \(flowToDelete.totalTaskCount) local step(s) will be permanently deleted from this device.")
            }
        }
    }

    private var summaryBanner: some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack(alignment: .top, spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    HStack(spacing: 8) {
                        Text("\(timeGreeting) · OpusOrdino")
                            .font(.title2.bold())
                        Label("On-Device Only", systemImage: "internaldrive.fill")
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 10)
                            .padding(.vertical, 4)
                            .background(Color(hex: "#00506E").opacity(0.14), in: Capsule())
                            .foregroundStyle(Color(hex: "#00506E"))
                    }

                    Text("Solo task-flow organizer stored locally on this device with zero cloud sync.")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)

                    if overdueTasks > 0 || dueTodayTasks > 0 {
                        HStack(spacing: 8) {
                            if overdueTasks > 0 {
                                Label("\(overdueTasks) overdue", systemImage: "exclamationmark.triangle.fill")
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 9)
                                    .padding(.vertical, 3)
                                    .background(Color.red.opacity(0.14), in: Capsule())
                                    .foregroundStyle(.red)
                            }
                            if dueTodayTasks > 0 {
                                Label("\(dueTodayTasks) due today", systemImage: "calendar")
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 9)
                                    .padding(.vertical, 3)
                                    .background(Color(hex: "#B56B15").opacity(0.14), in: Capsule())
                                    .foregroundStyle(Color(hex: "#B56B15"))
                            }
                        }
                    }
                }

                Spacer()

                ZStack {
                    Circle()
                        .stroke(Color.secondary.opacity(0.18), lineWidth: 7)
                    Circle()
                        .trim(from: 0, to: overallProgress)
                        .stroke(
                            Color(hex: "#00506E"),
                            style: StrokeStyle(lineWidth: 7, lineCap: .round)
                        )
                        .rotationEffect(.degrees(-90))
                        .animation(.easeInOut(duration: 0.35), value: overallProgress)
                    Text("\(Int((overallProgress * 100).rounded()))%")
                        .font(.caption.bold())
                        .monospacedDigit()
                }
                .frame(width: 58, height: 58)
            }

            LazyVGrid(columns: [GridItem(.adaptive(minimum: 115), spacing: 10)], spacing: 10) {
                MetricTile(title: "Task Flows", value: "\(flows.count)", icon: "square.grid.2x2.fill", tint: Color(hex: "#00506E"))
                MetricTile(title: "Active Steps", value: "\(activeTasks)", icon: "list.bullet.circle.fill", tint: Color(hex: "#23759B"))
                MetricTile(title: "In Progress", value: "\(inProgressTasks)", icon: "clock.arrow.circlepath", tint: Color(hex: "#B56B15"))
                MetricTile(title: "Completed", value: "\(completedTasks)", icon: "checkmark.circle.fill", tint: Color(hex: "#1E6B52"))
            }
        }
        .padding(18)
        .background(.regularMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .strokeBorder(Color.primary.opacity(0.08), lineWidth: 1)
        )
    }

    private var filterControls: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Picker("Status", selection: $statusFilter) {
                    ForEach(DashboardFlowFilter.allCases) { filter in
                        Text(filter.rawValue).tag(filter)
                    }
                }
                .pickerStyle(.segmented)
                .frame(maxWidth: 320)

                Spacer()
            }

            if availableCategories.count > 1 {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(availableCategories, id: \.self) { category in
                            let selected = selectedCategory == category
                            Button {
                                selectedCategory = category
                            } label: {
                                Text(category)
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 6)
                                    .background(
                                        selected ? Color(hex: "#00506E") : Color.secondary.opacity(0.14),
                                        in: Capsule()
                                    )
                                    .foregroundStyle(selected ? .white : .primary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
    }

    private var emptyState: some View {
        ContentUnavailableView {
            Label(
                flows.isEmpty ? "No Task Flows Yet" : "No Matching Flows",
                systemImage: flows.isEmpty ? "tray" : "magnifyingglass"
            )
        } description: {
            Text(
                flows.isEmpty
                    ? "Create your first task flow to organize steps locally on this device."
                    : "Try clearing your search or switching category filters."
            )
        } actions: {
            if flows.isEmpty {
                Button("Create Task Flow", action: onCreateFlow)
                    .buttonStyle(.borderedProminent)
            } else {
                Button("Reset Filters") {
                    searchText = ""
                    selectedCategory = "All"
                    statusFilter = .all
                }
                .buttonStyle(.bordered)
            }
        }
        .frame(maxWidth: .infinity, minHeight: 260)
    }
}

private struct MetricTile: View {
    let title: String
    let value: String
    let icon: String
    let tint: Color

    var body: some View {
        HStack(spacing: 10) {
            Image(systemName: icon)
                .font(.title3)
                .foregroundStyle(tint)
                .frame(width: 28)

            VStack(alignment: .leading, spacing: 2) {
                Text(value)
                    .font(.headline.bold())
                    .monospacedDigit()
                Text(title)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .background(Color.primary.opacity(0.04), in: RoundedRectangle(cornerRadius: 12, style: .continuous))
    }
}

private struct TaskFlowCard: View {
    let flow: TaskFlow
    let onOpen: () -> Void
    let onTogglePin: () -> Void
    let onDuplicate: () -> Void
    let onEdit: () -> Void
    let onReset: () -> Void
    let onDelete: () -> Void
    let onQuickComplete: (TaskItem) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: flow.symbolName)
                    .font(.headline)
                    .foregroundStyle(.white)
                    .frame(width: 38, height: 38)
                    .background(flow.accentColor, in: RoundedRectangle(cornerRadius: 11, style: .continuous))

                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 6) {
                        Text(flow.title)
                            .font(.headline)
                            .lineLimit(1)
                        if flow.isPinned {
                            Image(systemName: "pin.fill")
                                .font(.caption2)
                                .foregroundStyle(flow.accentColor)
                        }
                    }

                    Text(flow.category)
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.secondary)
                }

                Spacer(minLength: 4)

                Menu {
                    Button(action: onOpen) {
                        Label("Open Flow", systemImage: "arrow.right.circle")
                    }
                    Button(action: onTogglePin) {
                        Label(flow.isPinned ? "Unpin" : "Pin to Top", systemImage: flow.isPinned ? "pin.slash" : "pin")
                    }
                    Button(action: onEdit) {
                        Label("Edit Flow", systemImage: "pencil")
                    }
                    Button(action: onDuplicate) {
                        Label("Duplicate Flow", systemImage: "doc.on.doc")
                    }
                    if flow.completedTaskCount > 0 || flow.inProgressTaskCount > 0 {
                        Button(action: onReset) {
                            Label("Reset All Steps", systemImage: "arrow.counterclockwise")
                        }
                    }
                    Divider()
                    Button(role: .destructive, action: onDelete) {
                        Label("Delete Flow", systemImage: "trash")
                    }
                } label: {
                    Image(systemName: "ellipsis.circle")
                        .font(.title3)
                        .foregroundStyle(.secondary)
                }
                .menuStyle(.borderlessButton)
            }

            if !flow.notes.isEmpty {
                Text(flow.notes)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }

            if let nextStep = flow.nextActionableTask {
                HStack(spacing: 6) {
                    Image(systemName: nextStep.status.systemImage)
                        .font(.caption)
                        .foregroundStyle(nextStep.status.tintColor)
                    Text("Next: \(nextStep.title)")
                        .font(.caption)
                        .foregroundStyle(.primary)
                        .lineLimit(1)
                    Spacer(minLength: 4)
                    Button {
                        onQuickComplete(nextStep)
                    } label: {
                        Image(systemName: "checkmark")
                            .font(.caption2.bold())
                            .foregroundStyle(flow.accentColor)
                            .frame(width: 22, height: 22)
                            .background(flow.accentColor.opacity(0.15), in: Circle())
                    }
                    .buttonStyle(.plain)
                    .help("Mark next step complete")
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.primary.opacity(0.045), in: RoundedRectangle(cornerRadius: 8, style: .continuous))
            } else if flow.totalTaskCount > 0 {
                HStack(spacing: 6) {
                    Image(systemName: "checkmark.seal.fill")
                        .font(.caption)
                        .foregroundStyle(Color(hex: "#1E6B52"))
                    Text("All steps completed")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(Color(hex: "#1E6B52"))
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color(hex: "#1E6B52").opacity(0.1), in: RoundedRectangle(cornerRadius: 8, style: .continuous))
            } else {
                Text("No steps added yet")
                    .font(.caption)
                    .foregroundStyle(.tertiary)
            }

            VStack(alignment: .leading, spacing: 6) {
                ProgressView(value: flow.completionProgress)
                    .tint(flow.accentColor)

                HStack {
                    Text("\(flow.completedTaskCount) of \(flow.totalTaskCount) done")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                    Spacer()
                    if flow.inProgressTaskCount > 0 {
                        Text("\(flow.inProgressTaskCount) in progress")
                            .font(.caption2.weight(.semibold))
                            .foregroundStyle(Color(hex: "#B56B15"))
                    }
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(.background, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(flow.accentColor.opacity(0.24), lineWidth: 1.2)
        )
        .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        .onTapGesture(perform: onOpen)
    }
}
