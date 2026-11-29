import {FormEvent, useState} from 'react'
import {useNavigate} from 'react-router-dom'
import {api, setAccessToken} from '../lib/api'
import {useAuth} from '../lib/auth'
import {isPasswordValid, passwordRequirements, passwordStrength} from '../lib/passwordPolicy'

interface ChangedPasswordResponse {
    access_token: string
    user: {
        id: string
        email: string
        role: 'faculty'
        faculty_id: string | null
        section_id: string | null
        must_change_password: boolean
    }
}

interface PasswordSecuritySectionProps {
    forcedChange?: boolean
}

export default function PasswordSecuritySection({forcedChange = false}: PasswordSecuritySectionProps) {
    const [currentPassword, setCurrentPassword] = useState('')
    const [newPassword, setNewPassword] = useState('')
    const [confirmation, setConfirmation] = useState('')
    const [visible, setVisible] = useState({current: false, next: false, confirmation: false})
    const [error, setError] = useState<string | null>(null)
    const [success, setSuccess] = useState<string | null>(null)
    const [busy, setBusy] = useState(false)
    const {acceptLogin} = useAuth()
    const navigate = useNavigate()
    const requirements = passwordRequirements(newPassword)
    const strength = passwordStrength(newPassword)

    async function changePassword(event: FormEvent) {
        event.preventDefault()
        setError(null)
        setSuccess(null)
        if (!isPasswordValid(newPassword)) {
            setError('Your new password does not meet all the requirements.')
            return
        }
        if (newPassword !== confirmation) {
            setError('The new password and confirmation do not match.')
            return
        }
        setBusy(true)
        try {
            const result = await api<ChangedPasswordResponse>('/api/auth/change-password', {
                method: 'POST',
                body: JSON.stringify({current_password: currentPassword, new_password: newPassword}),
            })
            setAccessToken(result.access_token)
            acceptLogin(result.user)
            setCurrentPassword('')
            setNewPassword('')
            setConfirmation('')
            setSuccess('Your password has been updated. Other active sessions have been signed out.')
            if (forcedChange) navigate('/faculty', {replace: true})
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not change your password.')
        } finally {
            setBusy(false)
        }
    }

    return (
        <section className={`card password-security-section${forcedChange ? ' forced-password-change' : ''}`}>
            <div className="card-header">
                <div>
                    <h2 className="card-title">{forcedChange ? 'Change your password' : 'Password & Security'}</h2>
                    <p className="text-muted">
                        {forcedChange
                            ? 'Set a password for your faculty account to continue.'
                            : 'Change your password and sign out any other active sessions.'}
                    </p>
                </div>
            </div>
            {error && <div className="alert alert-danger" role="alert">{error}</div>}
            {success && <div className="alert alert-success" role="status">{success}</div>}
            <form onSubmit={changePassword} className="password-security-form">
                <label className="form-label">Current password
                    <div className="password-security-field">
                        <input className="input" type={visible.current ? 'text' : 'password'}
                               autoComplete="current-password" required value={currentPassword}
                               onChange={(event) => setCurrentPassword(event.target.value)}/>
                        <button className="btn btn-secondary btn-sm" type="button"
                                onClick={() => setVisible((state) => ({...state, current: !state.current}))}>
                            {visible.current ? 'Hide' : 'Show'}
                        </button>
                    </div>
                </label>
                <label className="form-label">New password
                    <div className="password-security-field">
                        <input className="input" type={visible.next ? 'text' : 'password'}
                               autoComplete="new-password" minLength={12} maxLength={128} required value={newPassword}
                               onChange={(event) => setNewPassword(event.target.value)}/>
                        <button className="btn btn-secondary btn-sm" type="button"
                                onClick={() => setVisible((state) => ({...state, next: !state.next}))}>
                            {visible.next ? 'Hide' : 'Show'}
                        </button>
                    </div>
                </label>
                <label className="form-label">Confirm new password
                    <div className="password-security-field">
                        <input className="input" type={visible.confirmation ? 'text' : 'password'}
                               autoComplete="new-password" minLength={12} maxLength={128} required value={confirmation}
                               onChange={(event) => setConfirmation(event.target.value)}/>
                        <button className="btn btn-secondary btn-sm" type="button"
                                onClick={() => setVisible((state) => ({...state, confirmation: !state.confirmation}))}>
                            {visible.confirmation ? 'Hide' : 'Show'}
                        </button>
                    </div>
                </label>
                <div className="faculty-password-policy" aria-live="polite">
                    <strong>Password requirements</strong>
                    <span className={`password-strength strength-${strength.score}`}>Strength: {newPassword ? strength.label : 'Not entered'}</span>
                    <span className={requirements.length ? 'valid' : ''}>12–128 characters</span>
                    <span className={requirements.uppercase ? 'valid' : ''}>Uppercase letter</span>
                    <span className={requirements.lowercase ? 'valid' : ''}>Lowercase letter</span>
                    <span className={requirements.number ? 'valid' : ''}>Number</span>
                    <span className={requirements.symbol ? 'valid' : ''}>Symbol</span>
                    {confirmation && confirmation !== newPassword && <span className="invalid">Passwords do not match</span>}
                </div>
                <button className="btn btn-primary" type="submit"
                        disabled={busy || !currentPassword || !isPasswordValid(newPassword) || confirmation !== newPassword}>
                    {busy ? 'Saving password…' : 'Update Password'}
                </button>
            </form>
        </section>
    )
}
