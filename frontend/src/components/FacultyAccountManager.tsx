import {FormEvent, useEffect, useMemo, useState} from 'react'
import {api} from '../lib/api'
import {FacultyAccount, searchFacultyAccounts} from '../lib/facultyAccounts'
import {generateSecurePassword, isPasswordValid, passwordRequirements, passwordStrength} from '../lib/passwordPolicy'
import {RefreshIcon} from './Icons'

interface ActionResult {
    login_email: string
    password: string
    message: string
}

type ModalMode = 'create' | 'reset'

function statusLabel(status: string) {
    if (status === 'active') return 'Active Login'
    if (status === 'not_created') return 'No Auth Account'
    if (status === 'deactivated') return 'Disabled Login'
    if (status === 'duplicate_conflict') return 'Account Conflict'
    return status.replace(/_/g, ' ')
}

function statusBadgeClass(status: string) {
    if (status === 'active') return 'badge-success'
    if (status === 'not_created') return 'badge-primary'
    if (status === 'duplicate_conflict') return 'badge-danger'
    return 'badge-warning'
}

export default function FacultyAccountManager() {
    const [accounts, setAccounts] = useState<FacultyAccount[]>([])
    const [search, setSearch] = useState('')
    const [loading, setLoading] = useState(true)
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [modal, setModal] = useState<{account: FacultyAccount; mode: ModalMode} | null>(null)
    const [password, setPassword] = useState('')
    const [confirmation, setConfirmation] = useState('')
    const [showPassword, setShowPassword] = useState(false)
    const [showConfirmation, setShowConfirmation] = useState(false)
    const [copied, setCopied] = useState(false)
    const [credentials, setCredentials] = useState<{email: string; password: string} | null>(null)

    async function loadAccounts() {
        setLoading(true)
        try {
            setAccounts(await api<FacultyAccount[]>('/api/admin/faculty-accounts'))
            setError(null)
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not load faculty accounts.')
        } finally {
            setLoading(false)
        }
    }

    useEffect(() => {
        void loadAccounts()
    }, [])

    const filteredAccounts = useMemo(() => searchFacultyAccounts(accounts, search), [accounts, search])
    const activeCount = accounts.filter((account) => account.status === 'active').length
    const requirements = passwordRequirements(password)
    const strength = passwordStrength(password)
    const validPassword = isPasswordValid(password)
    const matchingConfirmation = confirmation === password

    function openModal(account: FacultyAccount, mode: ModalMode) {
        setModal({account, mode})
        setPassword('')
        setConfirmation('')
        setShowPassword(false)
        setShowConfirmation(false)
        setCopied(false)
        setCredentials(null)
        setError(null)
    }

    function closeModal() {
        if (busy) return
        setModal(null)
        setPassword('')
        setConfirmation('')
        setCredentials(null)
        setShowPassword(false)
        setShowConfirmation(false)
        setCopied(false)
        setError(null)
    }

    function generatePassword() {
        try {
            setPassword(generateSecurePassword())
            setConfirmation('')
            setError(null)
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not generate a secure password.')
        }
    }

    async function copyPassword(value = credentials?.password ?? password) {
        try {
            await navigator.clipboard.writeText(value)
            setCopied(true)
            window.setTimeout(() => setCopied(false), 1800)
        } catch {
            setError('Clipboard access failed. Select and copy the password manually.')
        }
    }

    async function submitCredential(event: FormEvent) {
        event.preventDefault()
        if (!modal || !validPassword || !matchingConfirmation) return
        setBusy(true)
        setError(null)
        try {
            const path = modal.mode === 'create'
                ? `/api/admin/faculty-accounts/${modal.account.faculty_id}`
                : `/api/admin/faculty-accounts/${modal.account.faculty_id}/reset-password`
            const body = modal.mode === 'create'
                ? {official_email: modal.account.official_email, password}
                : {password}
            const result = await api<ActionResult>(path, {method: 'POST', body: JSON.stringify(body)})
            setCredentials({email: result.login_email, password: result.password})
            setPassword('')
            setConfirmation('')
            await loadAccounts()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'The faculty account request failed.')
        } finally {
            setBusy(false)
        }
    }

    async function toggleActive(account: FacultyAccount) {
        const active = !account.enabled
        setBusy(true)
        setError(null)
        try {
            await api(`/api/admin/faculty-accounts/${account.faculty_id}/active`, {
                method: 'PATCH',
                body: JSON.stringify({active}),
            })
            await loadAccounts()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not update the login status.')
        } finally {
            setBusy(false)
        }
    }

    return (
        <section id="faculty-logins" className="card faculty-account-manager">
            <div className="faculty-account-heading">
                <div>
                    <h2 className="card-title">Faculty User Authentication Manager</h2>
                    <p className="text-muted">Create and manage faculty login credentials. Credentials are shared with Admin once only; no email is sent.</p>
                </div>
                <div className="faculty-account-summary">
                    <div className="admin-data-metric">
                        <strong>{activeCount} / {accounts.length}</strong><span>Active logins</span>
                    </div>
                    <button className="btn btn-secondary btn-sm" type="button" onClick={() => void loadAccounts()} disabled={loading || busy}>
                        <RefreshIcon size={14} className={loading ? 'spin' : ''}/><span>Refresh</span>
                    </button>
                </div>
            </div>

            {error && !modal && <div className="alert alert-danger" role="alert">{error}</div>}

            <div className="faculty-account-search">
                <label className="form-label" htmlFor="faculty-account-search">Find a faculty member</label>
                <input id="faculty-account-search" className="input" type="search"
                       placeholder="Search name, login email, or department" value={search}
                       onChange={(event) => setSearch(event.target.value)}/>
            </div>

            {loading ? <div className="faculty-account-empty" role="status">Loading faculty login records…</div>
                : accounts.length === 0 ? <div className="faculty-account-empty">No faculty master records found.</div>
                    : filteredAccounts.length === 0 ? <div className="faculty-account-empty">No faculty records match “{search}”.</div>
                        : <div className="table-responsive">
                            <table className="table faculty-account-table">
                                <thead>
                                <tr>
                                    <th>Faculty Member</th><th>Login Email</th><th>Department</th>
                                    <th>Authentication Status</th><th>Last Activity</th><th>Actions</th>
                                </tr>
                                </thead>
                                <tbody>{filteredAccounts.map((account) => (
                                    <tr key={account.faculty_id}>
                                        <td className="faculty-account-name">{account.faculty_name || 'Unnamed faculty'}</td>
                                        <td className="faculty-account-email">{account.login_email || account.official_email || <span className="text-muted">Email not provided</span>}</td>
                                        <td className="faculty-account-department">{account.department_name || <span className="text-muted">Not assigned</span>}</td>
                                        <td><span className={`badge ${statusBadgeClass(account.status)}`}>{statusLabel(account.status)}</span></td>
                                        <td className="text-muted">Not tracked</td>
                                        <td>
                                            <div className="faculty-account-actions">
                                                {account.status === 'not_created' && (
                                                    <button className="btn btn-primary btn-sm" type="button"
                                                            disabled={busy || !account.official_email}
                                                            onClick={() => openModal(account, 'create')}>Create Login</button>
                                                )}
                                                {account.account_id && account.status !== 'duplicate_conflict' && (
                                                    <>
                                                        <button className="btn btn-secondary btn-sm" type="button" disabled={busy}
                                                                onClick={() => openModal(account, 'reset')}>Reset Password</button>
                                                        <button className="btn btn-secondary btn-sm" type="button" disabled={busy}
                                                                onClick={() => void toggleActive(account)}>
                                                            {account.enabled ? 'Disable Login' : 'Enable Login'}
                                                        </button>
                                                    </>
                                                )}
                                                {account.status === 'duplicate_conflict' && <span className="text-muted">Resolve account conflict</span>}
                                            </div>
                                        </td>
                                    </tr>
                                ))}</tbody>
                            </table>
                        </div>}

            <p className="text-muted faculty-account-footnote">
                Last activity is not currently recorded. Passwords and stored password hashes are never shown in this table.
            </p>

            {modal && (
                <div className="modal-overlay" onMouseDown={(event) => {
                    if (event.target === event.currentTarget) closeModal()
                }}>
                    <section className="modal-content faculty-credential-modal" role="dialog" aria-modal="true"
                             aria-labelledby="faculty-credential-title">
                        <header className="faculty-modal-header">
                            <div>
                                <h2 id="faculty-credential-title">
                                    {credentials ? 'Credentials ready to share' : modal.mode === 'create' ? 'Create faculty login' : 'Reset faculty password'}
                                </h2>
                                <p className="text-muted">{modal.account.faculty_name}</p>
                            </div>
                            <button className="btn btn-secondary btn-sm" type="button" onClick={closeModal} disabled={busy}>Close</button>
                        </header>

                        <div className="faculty-credential-person">
                            <div><span>Department</span><strong>{modal.account.department_name || 'Not assigned'}</strong></div>
                            <div><span>Login email</span><strong>{modal.account.login_email || modal.account.official_email}</strong></div>
                        </div>

                        {error && <div className="alert alert-danger" role="alert">{error}</div>}

                        {credentials ? (
                            <div className="faculty-credential-confirmation">
                                <div className="alert alert-success" role="status">
                                    {modal.mode === 'create' ? 'Faculty login created successfully.' : 'Faculty password reset successfully.'}
                                </div>
                                <label className="form-label">Login email
                                    <input className="input" readOnly value={credentials.email}/>
                                </label>
                                <label className="form-label">Password
                                    <input className="input credential-display" readOnly value={credentials.password}/>
                                </label>
                                <div className="faculty-modal-actions">
                                    <button className="btn btn-primary" type="button" onClick={() => void copyPassword(credentials.password)}>
                                        {copied ? 'Copied' : 'Copy Password'}
                                    </button>
                                    <button className="btn btn-secondary" type="button" onClick={closeModal}>Done</button>
                                </div>
                                <p className="alert alert-warning">Copy the password before closing. It is shown only once and will be cleared from this page when you close this dialog.</p>
                            </div>
                        ) : (
                            <form onSubmit={submitCredential} className="faculty-credential-form">
                                <div className="faculty-password-input">
                                    <label className="form-label" htmlFor="faculty-new-password">New password</label>
                                    <input id="faculty-new-password" className="input" type={showPassword ? 'text' : 'password'}
                                           autoComplete="new-password" minLength={12} maxLength={128} required
                                           value={password} onChange={(event) => setPassword(event.target.value)}/>
                                    <div className="faculty-modal-actions">
                                        <button className="btn btn-secondary btn-sm" type="button" onClick={() => setShowPassword((shown) => !shown)}>
                                            {showPassword ? 'Hide' : 'Show'} password
                                        </button>
                                        <button className="btn btn-secondary btn-sm" type="button" onClick={generatePassword}>Generate Random</button>
                                        <button className="btn btn-secondary btn-sm" type="button" onClick={() => void copyPassword()}>
                                            {copied ? 'Copied' : 'Copy Password'}
                                        </button>
                                    </div>
                                </div>
                                <label className="form-label" htmlFor="faculty-password-confirmation">Confirm password</label>
                                <div className="faculty-password-input">
                                    <input id="faculty-password-confirmation" className="input" type={showConfirmation ? 'text' : 'password'}
                                           autoComplete="new-password" minLength={12} maxLength={128} required
                                           value={confirmation} onChange={(event) => setConfirmation(event.target.value)}/>
                                    <button className="btn btn-secondary btn-sm" type="button" onClick={() => setShowConfirmation((shown) => !shown)}>
                                        {showConfirmation ? 'Hide' : 'Show'} confirmation
                                    </button>
                                </div>
                                <div className="faculty-password-policy" aria-live="polite">
                                    <strong>Password requirements</strong>
                                    <span className={`password-strength strength-${strength.score}`}>Strength: {password ? strength.label : 'Not entered'}</span>
                                    <span className={requirements.length ? 'valid' : ''}>12–128 characters</span>
                                    <span className={requirements.uppercase ? 'valid' : ''}>Uppercase letter</span>
                                    <span className={requirements.lowercase ? 'valid' : ''}>Lowercase letter</span>
                                    <span className={requirements.number ? 'valid' : ''}>Number</span>
                                    <span className={requirements.symbol ? 'valid' : ''}>Symbol</span>
                                    {confirmation && !matchingConfirmation && <span className="invalid">Passwords do not match</span>}
                                </div>
                                <p className="alert alert-warning">The password is never emailed. Copy it before closing this dialog so you can share it with the faculty member.</p>
                                <div className="faculty-modal-actions faculty-modal-actions-end">
                                    <button className="btn btn-secondary" type="button" onClick={closeModal} disabled={busy}>Cancel</button>
                                    <button className="btn btn-primary" type="submit"
                                            disabled={busy || !validPassword || !matchingConfirmation}>
                                        {busy ? 'Saving…' : modal.mode === 'create' ? 'Create Account' : 'Confirm Password Reset'}
                                    </button>
                                </div>
                            </form>
                        )}
                    </section>
                </div>
            )}
        </section>
    )
}
