//
//  TaskEditorSheet.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

struct TaskEditorSheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext

    let flow: TaskFlow
    let editingTask: TaskItem?

    @State private var title: String
    @State private var details: String
    @State private var status: TaskStatus
    @State private var priority: TaskPriority
    @State private var hasDueDate: Bool
    @State private var dueDate: Date

    init(flow: TaskFlow, editingTask: TaskItem? = nil) {
        self.flow = flow
        self.editingTask = editingTask
        _title = State(initialValue: editingTask?.title ?? "")
        _details = State(initialValue: editingTask?.details ?? "")
        _status = State(initialValue: editingTask?.status ?? .todo)
        _priority = State(initialValue: editingTask?.priority ?? .medium)
        _hasDueDate = State(initialValue: editingTask?.dueDate != nil)
        _dueDate = State(initialValue: editingTask?.dueDate ?? Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date())
    }

    private var canSave: Bool {
        !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Step Details") {
                    TextField("Step title", text: $title)
                    TextField("Notes (optional)", text: $details, axis: .vertical)
                        .lineLimit(2...5)
                }

                Section("Workflow") {
                    Picker("Status", selection: $status) {
                        ForEach(TaskStatus.allCases) { item in
                            Label(item.label, systemImage: item.systemImage)
                                .tag(item)
                        }
                    }

                    Picker("Priority", selection: $priority) {
                        ForEach(TaskPriority.allCases) { item in
                            Label(item.label, systemImage: item.systemImage)
                                .tag(item)
                        }
                    }
                }

                Section("Schedule") {
                    Toggle("Set due date", isOn: $hasDueDate)
                    if hasDueDate {
                        HStack(spacing: 8) {
                            Button("Today") {
                                dueDate = Date()
                            }
                            .buttonStyle(.bordered)
                            .controlSize(.small)

                            Button("Tomorrow") {
                                dueDate = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
                            }
                            .buttonStyle(.bordered)
                            .controlSize(.small)

                            Button("Next Week") {
                                dueDate = Calendar.current.date(byAdding: .day, value: 7, to: Date()) ?? Date()
                            }
                            .buttonStyle(.bordered)
                            .controlSize(.small)
                        }

                        DatePicker(
                            "Due date",
                            selection: $dueDate,
                            displayedComponents: .date
                        )
                    }
                }
            }
            .formStyle(.grouped)
            .navigationTitle(editingTask == nil ? "New Step" : "Edit Step")
            #if !os(macOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(editingTask == nil ? "Add" : "Save") {
                        save()
                    }
                    .disabled(!canSave)
                }
            }
        }
        #if os(macOS)
        .frame(minWidth: 420, minHeight: 400)
        #endif
    }

    private func save() {
        let finalDueDate: Date? = hasDueDate ? dueDate : nil
        if let editingTask {
            LocalStore.updateTask(
                editingTask,
                in: modelContext,
                title: title,
                details: details,
                status: status,
                priority: priority,
                dueDate: finalDueDate
            )
        } else {
            LocalStore.addTask(
                to: flow,
                in: modelContext,
                title: title,
                details: details,
                status: status,
                priority: priority,
                dueDate: finalDueDate
            )
        }
        dismiss()
    }
}
