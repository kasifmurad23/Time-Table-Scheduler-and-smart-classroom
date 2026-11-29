import {api} from './api'

export interface GenerateRequest {
    institution_id: string
    sections: { id: string; strength: number; batch_count?: number; shift?: string }[]
    courses: { id: string; sessions_per_week: number; lab_required: boolean; is_elective: boolean }[]
    section_courses: { section_id: string; course_id: string; sessions_per_week: number | null }[]
    faculty: { id: string; max_weekly_load: number }[]
    rooms: { id: string; room_type: string; capacity: number }[]
    time_slots: { id: string; day_of_week: number; period: number; shift?: string }[]
    qualifications: { faculty_id: string; course_id: string }[]
    elective_blocks: string[]
    weights: { gap: number; spread: number; load: number }
    time_limit_seconds: number
}

export async function buildSnapshot(institutionId?: string, programId?: string, semester?: number): Promise<GenerateRequest> {
    const params = new URLSearchParams()
    if (institutionId) params.set('institutionId', institutionId)
    if (programId) params.set('programId', programId)
    if (semester) params.set('semester', String(semester))
    const query = params.size ? `?${params.toString()}` : ''
    return api<GenerateRequest>(`/api/admin/timetable/snapshot${query}`)
}

export const API_URL =
    (import.meta.env.VITE_API_URL as string | undefined) || 'http://localhost:8000'
