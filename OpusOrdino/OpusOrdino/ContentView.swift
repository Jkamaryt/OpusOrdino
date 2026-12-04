//
//  ContentView.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

enum SidebarDestination: Hashable {
    case dashboard
    case flow(UUID)
}

struct ContentView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: [SortDescriptor(\TaskFlow.sortOrder, order: .forward), SortDescriptor(\TaskFlow.updatedAt, order: .reverse)])
    private var allFlows: [TaskFlow]

    @State private var selection: SidebarDestination? = .dashboard
    @State private var showingNewFlowSheet = false

    private var sortedFlows: [TaskFlow] {
        allFlows.sorted { lhs, rhs in
            if lhs.isPinned != rhs.isPinned {
                return lhs.isPinned && !rhs.isPinned
            }
            if lhs.sortOrder != rhs.sortOrder {
                return lhs.sortOrder < rhs.sortOrder
            }
            return lhs.updatedAt > rhs.updatedAt
        }
    }

    private var pinnedFlows: [TaskFlow] {
        sortedFlows.filter(\.isPinned)
    }

    private var unpinnedFlows: [TaskFlow] {
        sortedFlows.filter { !$0.isPinned }
    }

    private var totalRemainingTasks: Int {
        allFlows.reduce(0) { $0 + $1.remainingTaskCount }
    }

    var body: some View {
        NavigationSplitView {
            List(selection: $selection) {
                Section("Overview") {
                    NavigationLink(value: SidebarDestination.dashboard) {
                        HStack {
                            Label("Dashboard", systemImage: "square.grid.2x2")
                            Spacer()
                            if totalRemainingTasks > 0 {
                                Text("\(totalRemainingTasks)")
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 7)
                                    .padding(.vertical, 2)
                                    .background(Color(hex: "#00506E").opacity(0.15), in: Capsule())
                                    .foregroundStyle(Color(hex: "#00506E"))
                            }
                        }
                    }
                }

                if !pinnedFlows.isEmpty {
                    Section("Pinned Flows") {
                        ForEach(pinnedFlows) { flow in
                            sidebarFlowRow(flow)
                        }
                    }
                }

                Section(pinnedFlows.isEmpty ? "Task Flows" : "Other Flows") {
                    if unpinnedFlows.isEmpty && pinnedFlows.isEmpty {
                        Text("No flows yet")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(unpinnedFlows) { flow in
                            sidebarFlowRow(flow)
                        }
                    }
                }

                Section {
                    HStack(spacing: 8) {
                        Image(systemName: "lock.shield.fill")
                            .foregroundStyle(Color(hex: "#1E6B52"))
                        VStack(alignment: .leading, spacing: 1) {
                            Text("Solo Local Mode")
                                .font(.caption.weight(.semibold))
                            Text("Saved only on this device")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .padding(.vertical, 2)
                }
            }
            .navigationTitle("OpusOrdino")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        showingNewFlowSheet = true
                    } label: {
                        Label("New Flow", systemImage: "plus")
                    }
                }
            }
        } detail: {
            detailContent
        }
        .sheet(isPresented: $showingNewFlowSheet) {
            FlowEditorSheet { created in
                selection = .flow(created.id)
            }
        }
    }

    @ViewBuilder
    private var detailContent: some View {
        switch selection {
        case .flow(let id):
            if let flow = allFlows.first(where: { $0.id == id }) {
                TaskFlowDetailView(flow: flow) {
                    selection = .dashboard
                }
            } else {
                DashboardView(
                    flows: sortedFlows,
                    onSelectFlow: { selection = .flow($0.id) },
                    onCreateFlow: { showingNewFlowSheet = true }
                )
            }
        case .dashboard, .none:
            DashboardView(
                flows: sortedFlows,
                onSelectFlow: { selection = .flow($0.id) },
                onCreateFlow: { showingNewFlowSheet = true }
            )
        }
    }

    private func sidebarFlowRow(_ flow: TaskFlow) -> some View {
        NavigationLink(value: SidebarDestination.flow(flow.id)) {
            HStack(spacing: 10) {
                Image(systemName: flow.symbolName)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.white)
                    .frame(width: 24, height: 24)
                    .background(flow.accentColor, in: RoundedRectangle(cornerRadius: 6, style: .continuous))

                Text(flow.title)
                    .lineLimit(1)

                Spacer(minLength: 4)

                Text("\(flow.completedTaskCount)/\(flow.totalTaskCount)")
                    .font(.caption2.monospacedDigit())
                    .foregroundStyle(.secondary)
            }
        }
    }
}

#Preview {
    if let container = try? LocalStore.makeModelContainer(inMemory: true) {
        let context = container.mainContext
        let _ = LocalStore.seedStarterFlowsIfNeeded(in: context, defaults: UserDefaults(suiteName: "PreviewDefaults") ?? .standard)
        ContentView()
            .modelContainer(container)
    } else {
        Text("Preview unavailable")
    }
}
