export interface GeneratedEntry {
    section_id: string
    course_id: string
    faculty_id: string
    room_id: string
    time_slot_id: string
    is_elective: boolean
    batch?: number | null
}

export interface GenerateResponse {
    status: string
    message?: string | null
    entries: GeneratedEntry[]
    causes: string[]
    version_id?: string | null
}

export type GenerationOutcome =
    | {kind: 'success'; versionId: string; entries: GeneratedEntry[]}
    | {kind: 'missing_input' | 'infeasible' | 'solver_error' | 'persistence_error'; message: string; causes: string[]}

export function generationOutcome(data: GenerateResponse): GenerationOutcome {
    if (data.status !== 'ok') {
        const kind = data.status === 'missing_input' || data.status === 'infeasible'
            || data.status === 'persistence_error' || data.status === 'solver_error'
            ? data.status
            : 'solver_error'
        return {
            kind,
            message: data.message ?? 'Timetable generation could not be completed.',
            causes: data.causes ?? [],
        }
    }

    if (!data.entries?.length) {
        return {
            kind: 'missing_input',
            message: 'No sessions were scheduled. Add eligible sections and section-course assignments before generating.',
            causes: ['section_courses'],
        }
    }

    if (!data.version_id) {
        return {
            kind: 'persistence_error',
            message: 'The timetable was generated but the backend did not confirm that it was saved.',
            causes: [],
        }
    }

    return {kind: 'success', versionId: data.version_id, entries: data.entries}
}
