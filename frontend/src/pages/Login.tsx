import {useEffect, useState} from 'react'
import {useLocation, useNavigate, useSearchParams} from 'react-router-dom'
import {api, login, setAccessToken} from '../lib/api'
import {useAuth} from '../lib/auth'
import {AlertCircleIcon, CalendarIcon, KeyIcon, RefreshIcon, ShieldIcon, UsersIcon,} from '../components/Icons'

type LoginMode = 'student' | 'faculty' | 'admin'

const STORAGE_KEY = 'ts_sc_student_access'

export default function Login() {
    const [searchParams] = useSearchParams()
    const requestedMode = searchParams.get('mode')
    const [mode, setMode] = useState<LoginMode>(
        requestedMode === 'faculty' || requestedMode === 'admin' ? requestedMode : 'student',
    )

    // Faculty & Admin Auth State
    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')

    // Student Passkey State
    const [sectionCode, setSectionCode] = useState('')
    const [passkey, setPasskey] = useState('')

    const location = useLocation()
    const [error, setError] = useState<string | null>((location.state as {error?: string} | null)?.error ?? null)
    const [busy, setBusy] = useState(false)
    const [showForgotHelp, setShowForgotHelp] = useState(false)
    const navigate = useNavigate()
    const {acceptLogin, profile, loading: authInitializing} = useAuth()

    useEffect(() => {
        if (authInitializing || !profile) return
        if (profile.role === 'admin') navigate('/admin', {replace: true})
        else if (profile.role === 'faculty') {
            navigate(profile.must_change_password ? '/faculty/change-password' : '/faculty', {replace: true})
        } else navigate('/student', {replace: true})
    }, [authInitializing, navigate, profile])

    // Authenticate faculty or administrators through the backend API.
    async function handleUserAuth(e: React.FormEvent) {
        e.preventDefault()
        setError(null)
        setBusy(true)

        try {
            const requestedMode = mode
            const profile = await login(email.trim(), password)
            if (profile?.role !== requestedMode) {
                try {
                    await api('/api/auth/logout', {method: 'POST'})
                } finally {
                    setAccessToken(null)
                }
                throw new Error(`This account does not have ${requestedMode} access. Choose the matching sign-in option.`)
            }
            acceptLogin(profile)

            if (profile?.role === 'admin') {
                navigate('/admin')
            } else if (profile?.role === 'faculty') {
                navigate(profile.must_change_password ? '/faculty/change-password' : '/faculty')
            } else {
                navigate('/')
            }
        } catch (err: any) {
            setError(err.message || 'Authentication failed. Please verify credentials.')
        } finally {
            setBusy(false)
        }
    }

    function selectMode(nextMode: LoginMode) {
        setMode(nextMode)
        setError(null)
        setShowForgotHelp(false)
    }

    // Handle Direct Student Passkey Access
    async function handleStudentAccess(e: React.FormEvent) {
        e.preventDefault()
        if (!sectionCode.trim() || !passkey.trim()) {
            setError('Please provide both your Section Code and Passkey.')
            return
        }

        setError(null)
        setBusy(true)

        try {
            const data = await api<any>('/api/sections/access', {
                method: 'POST',
                body: JSON.stringify({code: sectionCode.trim(), passkey: passkey.trim()})
            })

            if (!data || !data.success) {
                setError(data?.error || 'Invalid section code or passkey.')
                return
            }

            // Store verified credentials for the session
            localStorage.setItem(
                STORAGE_KEY,
                JSON.stringify({code: sectionCode.trim().toUpperCase(), key: passkey.trim()}),
            )

            navigate('/student')
        } catch (err: any) {
            setError(err.message || 'Failed to authenticate section credentials.')
        } finally {
            setBusy(false)
        }
    }

    if (authInitializing || profile) {
        return <div className="public-entry-loading">Preparing your campus portal…</div>
    }

    return (
        <div className="auth-wrapper public-entry">
            <header className="public-portal-header">
                <div className="public-brand-mark"><CalendarIcon size={22}/></div>
                <div>
                    <strong>TS-SC Campus Portal</strong>
                    <span>Smart Classroom &amp; Timetable</span>
                </div>
            </header>
            <div className="auth-card public-auth-card">
                {/* Portal Header */}
                <div className="auth-header public-auth-heading">
                    <span className="public-access-kicker">SECURE CAMPUS ACCESS</span>
                    <h1 className="auth-title">Welcome to TS-SC</h1>
                    <p className="auth-subtitle">Choose your portal to continue.</p>
                </div>

                <div className="public-role-tabs" role="tablist" aria-label="Choose portal">
                        <button
                            type="button"
                            role="tab"
                            aria-selected={mode === 'student'}
                            className={`public-role-tab${mode === 'student' ? ' active' : ''}`}
                            onClick={() => selectMode('student')}
                        >
                            <KeyIcon size={15}/>
                            <span>Student Access</span>
                        </button>

                        <button
                            type="button"
                            role="tab"
                            aria-selected={mode === 'faculty'}
                            className={`public-role-tab${mode === 'faculty' ? ' active' : ''}`}
                            onClick={() => selectMode('faculty')}
                        >
                            <UsersIcon size={15}/>
                            <span>Faculty Sign In</span>
                        </button>
                </div>

                {/* Error Notification */}
                {error && (
                    <div className="alert alert-danger"
                         style={{marginBottom: '1.25rem', display: 'flex', alignItems: 'center', gap: '0.6rem'}}>
                        <AlertCircleIcon size={18} style={{flexShrink: 0}}/>
                        <div style={{fontSize: '0.85rem'}}>{error}</div>
                    </div>
                )}

                {/* ------------------------------------------ */}
                {/* FORM 1: STUDENT PASSKEY ACCESS             */}
                {/* ------------------------------------------ */}
                {mode === 'student' && (
                    <form onSubmit={handleStudentAccess}
                          style={{display: 'flex', flexDirection: 'column', gap: '1.1rem'}}>
                        <div>
                            <label className="form-label"
                                   style={{fontSize: '0.85rem', fontWeight: 600, color: '#334155'}}>
                                Section Code
                            </label>
                            <input
                                type="text"
                                required
                                className="input"
                                placeholder="e.g. BTCS27H, BTCS27A"
                                value={sectionCode}
                                onChange={(e) => setSectionCode(e.target.value.toUpperCase())}
                                style={{
                                    width: '100%',
                                    textTransform: 'uppercase',
                                    letterSpacing: '0.04em',
                                    fontWeight: 600
                                }}
                                autoFocus
                            />
                            <span className="text-muted"
                                  style={{fontSize: '0.75rem', display: 'block', marginTop: '0.25rem'}}>
                Assigned batch section code
              </span>
                        </div>

                        <div>
                            <label className="form-label"
                                   style={{fontSize: '0.85rem', fontWeight: 600, color: '#334155'}}>
                                Section Passkey
                            </label>
                            <input
                                type="text"
                                required
                                className="input"
                                placeholder="e.g. H-9382"
                                value={passkey}
                                onChange={(e) => setPasskey(e.target.value)}
                                style={{width: '100%', letterSpacing: '0.05em', fontWeight: 600}}
                            />
                            <span className="text-muted"
                                  style={{fontSize: '0.75rem', display: 'block', marginTop: '0.25rem'}}>
                Offline security passkey provided by Class Coordinator
              </span>
                        </div>

                        <button
                            type="submit"
                            disabled={busy}
                            className="btn btn-primary"
                            style={{
                                width: '100%',
                                padding: '0.75rem',
                                fontSize: '0.95rem',
                                fontWeight: 600,
                                justifyContent: 'center',
                                marginTop: '0.25rem'
                            }}
                        >
                            {busy ? (
                                <>
                                    <RefreshIcon size={16} className="spin"/>
                                    <span>Verifying Section…</span>
                                </>
                            ) : (
                                <span>Access Timetable</span>
                            )}
                        </button>
                    </form>
                )}

                {/* ------------------------------------------ */}
                {/* FORM 2: FACULTY SIGN IN                    */}
                {/* ------------------------------------------ */}
                {mode === 'faculty' && (
                    <>
                    <form onSubmit={handleUserAuth} style={{display: 'flex', flexDirection: 'column', gap: '1.1rem'}}>
                        <div>
                            <label className="form-label"
                                   style={{fontSize: '0.85rem', fontWeight: 600, color: '#334155'}}>
                                Official College Email
                            </label>
                            <input
                                type="email"
                                required
                                className="input"
                                placeholder="e.g. faculty@college.edu"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                autoComplete="email"
                                autoFocus
                            />
                        </div>

                        <div>
                            <label className="form-label"
                                   style={{fontSize: '0.85rem', fontWeight: 600, color: '#334155'}}>
                                Password
                            </label>
                            <input
                                type="password"
                                required
                                className="input"
                                placeholder="••••••••••••"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                autoComplete="current-password"
                            />
                        </div>

                        <button
                            type="submit"
                            disabled={busy}
                            className="btn btn-primary"
                            style={{
                                width: '100%',
                                padding: '0.75rem',
                                fontSize: '0.95rem',
                                fontWeight: 600,
                                justifyContent: 'center',
                                marginTop: '0.25rem'
                            }}
                        >
                            {busy ? <span>Signing in…</span> : <span>Sign In</span>}
                        </button>
                    </form>
                    <div className="forgot-password">
                        <button type="button" className="forgot-password-link"
                                onClick={() => setShowForgotHelp((visible) => !visible)}>
                            Forgot Password?
                        </button>
                        {showForgotHelp && (
                            <p className="forgot-password-note" role="status">
                                Ask your campus administrator to reset your faculty password. They will securely share the new password with you directly.
                            </p>
                        )}
                    </div>
                    </>
                )}

                {/* ------------------------------------------ */}
                {/* FORM 3: ADMIN SIGN IN                      */}
                {/* ------------------------------------------ */}
                {mode === 'admin' && (
                    <div>
                        <div className="public-security-note">
                            <ShieldIcon size={16}/>
                            <span>Restricted access for authorized campus administrators.</span>
                        </div>

                        <form onSubmit={handleUserAuth}
                              style={{display: 'flex', flexDirection: 'column', gap: '1.1rem'}}>
                            <div>
                                <label className="form-label" style={{fontSize: '0.85rem', fontWeight: 600}}>
                                    Administrator Email
                                </label>
                                <input
                                    type="email"
                                    required
                                    className="input"
                                    placeholder="admin@college.edu"
                                    value={email}
                                    onChange={(e) => setEmail(e.target.value)}
                                    autoComplete="email"
                                    autoFocus
                                />
                            </div>

                            <div>
                                <label className="form-label" style={{fontSize: '0.85rem', fontWeight: 600}}>
                                    Password
                                </label>
                                <input
                                    type="password"
                                    required
                                    className="input"
                                    placeholder="••••••••••••"
                                    value={password}
                                    onChange={(e) => setPassword(e.target.value)}
                                    autoComplete="current-password"
                                />
                            </div>

                            <button
                                type="submit"
                                disabled={busy}
                                className="btn btn-primary"
                                style={{
                                    width: '100%',
                                    padding: '0.75rem',
                                    fontSize: '0.95rem',
                                    fontWeight: 600,
                                    justifyContent: 'center'
                                }}
                            >
                                {busy ? <span>Signing in…</span> : <span>Sign In</span>}
                            </button>
                        </form>
                        <div className="public-entry-footer">
                            <button type="button" className="forgot-password-link" onClick={() => selectMode('student')}>
                                Return to Student or Faculty access
                            </button>
                        </div>
                    </div>
                )}

                {mode !== 'admin' && (
                    <div className="public-entry-footer">
                        <span>Student access uses a shared section code and passkey. Faculty accounts are provisioned by campus administrators.</span>
                        <div className="public-admin-entry">
                            <span>Institutional staff?</span>{' '}
                            <button type="button" className="public-admin-link" onClick={() => selectMode('admin')}>
                                Administrative access
                            </button>
                        </div>
                    </div>
                )}
            </div>
        </div>
    )
}
