export interface FacultyAccount {
    faculty_id: string
    faculty_name: string
    department_name: string
    official_email: string | null
    login_email: string | null
    account_id: string | null
    status: 'not_created' | 'active' | 'deactivated' | 'duplicate_conflict' | string
    enabled: boolean
    must_change_password: boolean
    account_count: number
}

const normalize = (value: string | null | undefined) => (value ?? '').trim().toLocaleLowerCase()

export function searchFacultyAccounts(accounts: FacultyAccount[], query: string) {
    const normalizedQuery = normalize(query)
    if (!normalizedQuery) return accounts
    return accounts.filter((account) =>
        [account.faculty_name, account.official_email, account.department_name]
            .some((value) => normalize(value).includes(normalizedQuery)))
}

export function selectableFacultyAccounts(accounts: FacultyAccount[], query: string) {
    return searchFacultyAccounts(accounts.filter((account) =>
        account.status === 'not_created' && Boolean(account.official_email)), query)
}

export function emailsMatch(first: string | null | undefined, second: string | null | undefined) {
    return normalize(first) !== '' && normalize(first) === normalize(second)
}
