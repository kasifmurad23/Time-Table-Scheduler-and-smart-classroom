import {describe, expect, it} from 'vitest'
import {generationOutcome, GenerateResponse} from './generation'

describe('generationOutcome', () => {
    it('rejects an empty response even if the backend claims success', () => {
        const response: GenerateResponse = {
            status: 'ok',
            entries: [],
            causes: [],
            version_id: 'draft-id',
        }

        expect(generationOutcome(response)).toMatchObject({
            kind: 'missing_input',
            message: expect.stringContaining('No sessions were scheduled'),
        })
    })

    it('accepts success only when sessions and a persisted version are returned', () => {
        const response: GenerateResponse = {
            status: 'ok',
            entries: [{
                section_id: 'section-1',
                course_id: 'course-1',
                faculty_id: 'faculty-1',
                room_id: 'room-1',
                time_slot_id: 'slot-1',
                is_elective: false,
            }],
            causes: [],
            version_id: 'persisted-version-id',
        }

        expect(generationOutcome(response)).toMatchObject({
            kind: 'success',
            versionId: 'persisted-version-id',
            entries: [{section_id: 'section-1'}],
        })
    })

    it('does not report success when entries are not confirmed as persisted', () => {
        const response: GenerateResponse = {
            status: 'ok',
            entries: [{
                section_id: 'section-1',
                course_id: 'course-1',
                faculty_id: 'faculty-1',
                room_id: 'room-1',
                time_slot_id: 'slot-1',
                is_elective: false,
            }],
            causes: [],
        }

        expect(generationOutcome(response).kind).toBe('persistence_error')
    })
})
