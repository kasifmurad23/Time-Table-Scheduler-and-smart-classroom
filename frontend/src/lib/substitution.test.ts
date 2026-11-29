import {describe, expect, it} from 'vitest'
import {getNextLectureDate} from './substitution'

describe('getNextLectureDate', () => {
    it('chooses the next weekday occurrence for a future lecture', () => {
        expect(getNextLectureDate(1, '09:00:00', new Date(2026, 10, 29, 12, 0)))
            .toBe('2026-11-30')
    })

    it('moves to the following week when today’s lecture has passed', () => {
        expect(getNextLectureDate(1, '09:00:00', new Date(2026, 10, 30, 10, 0)))
            .toBe('2026-12-07')
    })
})
