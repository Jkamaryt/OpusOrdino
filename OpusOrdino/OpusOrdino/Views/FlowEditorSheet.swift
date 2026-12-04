//
//  FlowEditorSheet.swift
//  OpusOrdino
//

import Foundation
import SwiftData
import SwiftUI

struct FlowEditorSheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext

    let editingFlow: TaskFlow?
    var onSaved: ((TaskFlow) -> Void)?

    @State private var title: String
    @State private var category: String
    @State private var colorHex: String
    @State private var iconKey: String
    @State private var notes: String
    @State private var isPinned: Bool

    init(editingFlow: TaskFlow? = nil, onSaved: ((TaskFlow) -> Void)? = nil) {
        self.editingFlow = editingFlow
        self.onSaved = onSaved
        _title = State(initialValue: editingFlow?.title ?? "")
        _category = State(initialValue: editingFlow?.category ?? "Personal")
        _colorHex = State(initialValue: editingFlow?.colorHex ?? FlowColorOption.all[0].hex)
        _iconKey = State(initialValue: editingFlow?.iconKey ?? FlowIconOption.all[0].key)
        _notes = State(initialValue: editingFlow?.notes ?? "")
        _isPinned = State(initialValue: editingFlow?.isPinned ?? false)
    }

    private var canSave: Bool {
        !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Flow Details") {
                    TextField("Flow title (e.g., Morning Routine)", text: $title)
                    TextField("Category", text: $category)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(FlowCategoryPresets.all, id: \.self) { preset in
                                Button {
                                    category = preset
                                } label: {
                                    Text(preset)
                                        .font(.caption.weight(.medium))
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .background(
                                            category == preset
                                                ? Color(hex: colorHex).opacity(0.2)
                                                : Color.secondary.opacity(0.12),
                                            in: Capsule()
                                        )
                                        .foregroundStyle(category == preset ? Color(hex: colorHex) : .primary)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.vertical, 2)
                    }

                    TextField("Notes or purpose (optional)", text: $notes, axis: .vertical)
                        .lineLimit(2...5)

                    Toggle("Pin to top of dashboard", isOn: $isPinned)
                }

                Section("Accent Color") {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 48))], spacing: 12) {
                        ForEach(FlowColorOption.all) { option in
                            Button {
                                colorHex = option.hex
                            } label: {
                                ZStack {
                                    Circle()
                                        .fill(option.color)
                                        .frame(width: 36, height: 36)
                                    if colorHex == option.hex {
                                        Circle()
                                            .strokeBorder(.white, lineWidth: 2.5)
                                            .frame(width: 30, height: 30)
                                        Image(systemName: "checkmark")
                                            .font(.caption.bold())
                                            .foregroundStyle(.white)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(option.name)
                        }
                    }
                    .padding(.vertical, 4)
                }

                Section("Icon") {
                    LazyVGrid(columns: [GridItem(.adaptive(minimum: 52))], spacing: 12) {
                        ForEach(FlowIconOption.all) { option in
                            let selected = iconKey == option.key
                            Button {
                                iconKey = option.key
                            } label: {
                                VStack(spacing: 4) {
                                    Image(systemName: option.symbolName)
                                        .font(.title3)
                                        .frame(width: 42, height: 42)
                                        .background(
                                            selected
                                                ? Color(hex: colorHex).opacity(0.2)
                                                : Color.secondary.opacity(0.1),
                                            in: RoundedRectangle(cornerRadius: 10, style: .continuous)
                                        )
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                                .strokeBorder(selected ? Color(hex: colorHex) : .clear, lineWidth: 2)
                                        )
                                        .foregroundStyle(selected ? Color(hex: colorHex) : .primary)
                                }
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(option.label)
                        }
                    }
                    .padding(.vertical, 4)
                }
            }
            .formStyle(.grouped)
            .navigationTitle(editingFlow == nil ? "New Task Flow" : "Edit Task Flow")
            #if !os(macOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(editingFlow == nil ? "Create" : "Save") {
                        save()
                    }
                    .disabled(!canSave)
                }
            }
        }
        #if os(macOS)
        .frame(minWidth: 460, minHeight: 500)
        #endif
    }

    private func save() {
        if let editingFlow {
            LocalStore.updateFlow(
                editingFlow,
                in: modelContext,
                title: title,
                category: category,
                colorHex: colorHex,
                iconKey: iconKey,
                notes: notes,
                isPinned: isPinned
            )
            onSaved?(editingFlow)
        } else {
            let created = LocalStore.createFlow(
                in: modelContext,
                title: title,
                category: category,
                colorHex: colorHex,
                iconKey: iconKey,
                notes: notes,
                isPinned: isPinned
            )
            onSaved?(created)
        }
        dismiss()
    }
}
