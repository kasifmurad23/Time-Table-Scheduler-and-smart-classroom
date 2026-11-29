import {describe, expect, it} from 'vitest'
import {generateSecurePassword, isPasswordValid, passwordRequirements, passwordStrength} from './passwordPolicy'

describe('shared password policy', () => {
    it('matches the backend 12-128 character mixed-character policy', () => {
        expect(isPasswordValid('Valid-Password-94')).toBe(true)
        expect(isPasswordValid('short1A!')).toBe(false)
        expect(isPasswordValid('lowercase-only-123!')).toBe(false)
        expect(passwordRequirements('Valid-Password-94').length).toBe(true)
        expect(passwordStrength('Valid-Password-94').label).toBe('Strong')
    })

    it('generates secure passwords with at least 16 characters and all character classes', () => {
        const password = generateSecurePassword()
        expect(password).toHaveLength(20)
        expect(isPasswordValid(password)).toBe(true)
    })

    it('rejects generated password lengths outside the supported bounds', () => {
        expect(() => generateSecurePassword(15)).toThrow()
        expect(() => generateSecurePassword(129)).toThrow()
    })
})
