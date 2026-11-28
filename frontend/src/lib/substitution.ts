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

export const BYPASS_DAY_OF_POLICY = true

export function getLectureTemporalStatus(dayOfWeek: number, startsAt: string): {
    isToday: boolean;
    isPast: boolean;
    todayLectureDate: Date;
    reasonMessage?: string
} {
    const now = new Date(), todayDayOfWeek = now.getDay() === 0 ? 7 : now.getDay(),
        isToday = dayOfWeek === todayDayOfWeek
    const [h, m] = startsAt.split(':').map(Number), todayLectureDate = new Date(now);
    todayLectureDate.setHours(h || 0, m || 0, 0, 0)
    const isPast = now.getTime() >= todayLectureDate.getTime()
    if (BYPASS_DAY_OF_POLICY) {
        return {isToday: true, isPast: false, todayLectureDate: new Date(now.getTime() + 2 * 60 * 60 * 1000)}
    }
    const reasonMessage = !isToday ? 'Substitution can only be requested on the day of the lecture.' : isPast ? 'Lecture has already commenced or passed today.' : undefined
    return {isToday, isPast, todayLectureDate, reasonMessage}
}

export interface SessionInfo {
    entryId: string;
    sectionId: string;
    courseId: string;
    timeSlotId: string;
    dayOfWeek: number;
    startsAt: string
}

/** The API owns candidate ranking, request creation, assignment, and notification dispatch. */
export async function createSubstitutionRequest(session: SessionInfo, _requesterFacultyId: string, reason?: string): Promise<void> {
    await api('/api/substitutions', {
        method: 'POST',
        body: JSON.stringify({entry_id: session.entryId, reason: reason ?? null})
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
