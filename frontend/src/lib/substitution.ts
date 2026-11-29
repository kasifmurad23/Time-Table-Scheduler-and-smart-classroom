import {api} from './api'

export interface RankedCandidate {
    faculty_id: string;
    priority: number;
    weekly_load: number
}

export interface CandidateState {
    faculty_id: string;
    priority: number;
    response: string;
    responded_at: string | null;
    weekly_load: number
}

export interface SendEmailPayload {
    to_email: string;
    to_name: string;
    subject: string;
    body_html: string;
    body_text?: string
}

export async function sendEmailNotification(payload: SendEmailPayload): Promise<boolean> {
    try {
        await api('/api/notifications/email', {method: 'POST', body: JSON.stringify(payload)});
        return true
    } catch (err) {
        console.warn('Failed to dispatch notification email:', err);
        return false
    }
}

export interface SessionInfo {
    entryId: string;
    dayOfWeek: number;
    startsAt: string
}

export function getLocalDateString(date = new Date()): string {
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
}

export function getNextLectureDate(dayOfWeek: number, startsAt: string, now = new Date()): string {
    const [hours, minutes] = startsAt.split(':').map(Number)
    const currentDay = now.getDay() === 0 ? 7 : now.getDay()
    const daysUntil = (dayOfWeek - currentDay + 7) % 7
    const occurrence = new Date(now.getFullYear(), now.getMonth(), now.getDate() + daysUntil)
    occurrence.setHours(hours || 0, minutes || 0, 0, 0)
    if (occurrence.getTime() <= now.getTime()) occurrence.setDate(occurrence.getDate() + 7)
    return getLocalDateString(occurrence)
}

/** The API validates the target lecture, candidate eligibility, request deadline, and assignment. */
export async function createSubstitutionRequest(session: SessionInfo, lectureDate: string, reason?: string): Promise<void> {
    await api('/api/substitutions', {
        method: 'POST',
        body: JSON.stringify({entry_id: session.entryId, lecture_date: lectureDate, reason: reason ?? null})
    })
}

export async function sweepAllExpiredRequests(): Promise<number> {
    const result = await api<{ resolved_count: number }>('/api/substitutions/sweep', {method: 'POST'})
    return result.resolved_count
}

export async function tryFinaliseRequest(requestId: string): Promise<boolean> {
    const result = await api<{ resolved: boolean }>(`/api/substitutions/${requestId}/resolve`, {method: 'POST'})
    return result.resolved
}
