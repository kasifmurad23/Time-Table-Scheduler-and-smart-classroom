import {describe, expect, it} from 'vitest'
import {emailsMatch, FacultyAccount, searchFacultyAccounts, selectableFacultyAccounts} from './facultyAccounts'

const records: FacultyAccount[] = [
    {
        faculty_id: 'faculty-cse-uuid',
        faculty_name: 'Rahul Sharma',
        department_name: 'Computer Science Engineering',
        official_email: 'rahul.sharma@college.edu',
        login_email: null,
        account_id: null,
        status: 'not_created',
        enabled: false,
        must_change_password: false,
        account_count: 0,
    },
    {
        faculty_id: 'faculty-it-uuid',
        faculty_name: 'Rahul Sharma',
        department_name: 'Information Technology',
        official_email: 'rahul2.sharma@college.edu',
        login_email: 'rahul2.sharma@college.edu',
        account_id: 'account-it',
        status: 'active',
        enabled: true,
        must_change_password: false,
        account_count: 1,
    },
]

describe('faculty account search and selection', () => {
    it('matches faculty names, emails, and departments case-insensitively with partial text', () => {
        expect(searchFacultyAccounts(records, 'RAHUL SH').map((record) => record.faculty_id))
            .toEqual(['faculty-cse-uuid', 'faculty-it-uuid'])
        expect(searchFacultyAccounts(records, '2.sharma@COLLEGE').map((record) => record.faculty_id))
            .toEqual(['faculty-it-uuid'])
        expect(searchFacultyAccounts(records, 'information tech').map((record) => record.faculty_id))
            .toEqual(['faculty-it-uuid'])
    })

    it('keeps same-name faculty separate by UUID and only selects records without accounts', () => {
        const sameName = searchFacultyAccounts(records, 'Rahul Sharma')
        expect(sameName).toHaveLength(2)
        expect(new Set(sameName.map((record) => record.faculty_id)).size).toBe(2)
        expect(selectableFacultyAccounts(records, '').map((record) => record.faculty_id))
            .toEqual(['faculty-cse-uuid'])
    })

    it('compares confirmed emails after trimming and ignoring case', () => {
        expect(emailsMatch('  RAHUL.SHARMA@COLLEGE.EDU ', 'rahul.sharma@college.edu')).toBe(true)
        expect(emailsMatch('', 'rahul.sharma@college.edu')).toBe(false)
    })
})
