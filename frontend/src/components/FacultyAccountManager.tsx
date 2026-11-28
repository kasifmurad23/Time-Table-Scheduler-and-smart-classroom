import {FormEvent, useEffect, useState} from 'react'
import {api} from '../lib/api'

interface FacultyOption {
    id: string
    name: string
    email: string
}

export default function FacultyAccountManager() {
    const [faculty, setFaculty] = useState<FacultyOption[]>([])
    const [facultyId, setFacultyId] = useState('')
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [busy, setBusy] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [success, setSuccess] = useState<string | null>(null)

    useEffect(() => {
        api<FacultyOption[]>('/api/admin/faculty')
            .then((rows) => setFaculty(rows))
            .catch((cause: Error) => setError(cause.message || 'Could not load faculty records.'))
    }, [])

    async function createFacultyAccount(event: FormEvent) {
        event.preventDefault()
        setError(null)
        setSuccess(null)
        setBusy(true)

        try {
            await api('/api/auth/register', {
                method: 'POST',
                body: JSON.stringify({
                    email: email.trim(),
                    password,
                    role: 'FACULTY',
                    faculty_id: facultyId,
                }),
            })
            setSuccess(`Faculty sign-in created for ${email.trim()}. Share the password with them through a secure channel.`)
            setEmail('')
            setPassword('')
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not create faculty sign-in.')
        } finally {
            setBusy(false)
        }
    }

    return (
        <section className="card" style={{marginTop: '2rem'}}>
            <div className="card-header">
                <h2 className="card-title">Create Faculty Sign-in</h2>
            </div>
            <p className="text-muted" style={{marginTop: 0}}>
                Add the faculty member under Institutional Data first. This creates their email/password login and links it to that faculty record.
            </p>
            {error && <div className="alert alert-danger" role="alert">{error}</div>}
            {success && <div className="alert alert-success" role="status">{success}</div>}
            <form onSubmit={createFacultyAccount} style={{display: 'grid', gap: '0.75rem', maxWidth: '520px'}}>
                <label className="form-label">
                    Faculty member
                    <select className="input" required value={facultyId} onChange={(event) => setFacultyId(event.target.value)}>
                        <option value="">Select a faculty record</option>
                        {faculty.map((person) => <option key={person.id} value={person.id}>{person.name} ({person.email})</option>)}
                    </select>
                </label>
                <label className="form-label">
                    Login email
                    <input className="input" type="email" required autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} />
                </label>
                <label className="form-label">
                    Initial password (12 or more characters)
                    <input className="input" type="password" required minLength={12} maxLength={128} autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} />
                </label>
                <button className="btn btn-primary" type="submit" disabled={busy || faculty.length === 0}>
                    {busy ? 'Creating sign-in…' : 'Create Faculty Sign-in'}
                </button>
            </form>
        </section>
    )
}
