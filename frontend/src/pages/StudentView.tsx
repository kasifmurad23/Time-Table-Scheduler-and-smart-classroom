import {useEffect, useState} from 'react'
import {useNavigate} from 'react-router-dom'
import {api} from '../lib/api'
import WeeklyGrid, {GridEntry} from '../components/WeeklyGrid'
import {
    AlertCircleIcon,
    BookOpenIcon,
    CalendarIcon,
    CheckCircleIcon,
    ClockIcon,
    LayersIcon,
    RefreshIcon,
    UsersIcon,
} from '../components/Icons'

interface SectionInfo {
    id: string
    name: string
    code: string
    semester: number
    strength: number
    batch_count: number
    program_name: string
}

interface RawEntry {
    id: string
    batch: number | null
    is_elective: boolean
    course_code: string
    course_name: string
    room_name: string
    room_type: string
    faculty_name: string
    faculty_id: string
    day_of_week: number
    period: number
    start_time: string
    end_time: string
}

interface TodaySubstitution {
    id: string
    entry_id?: string
    date: string
    status: 'open' | 'assigned' | 'unfilled' | 'expired' | 'pending_admin'
    period: number
    day_of_week: number
    start_time: string
    end_time: string
    course_name: string
    course_code: string
    requester_name: string
    substitute_name: string | null
    deadline: string
}

const STORAGE_KEY = 'ts_sc_student_access'

export default function StudentView({onAuthenticationChange = () => {}}: {
    onAuthenticationChange?: (authenticated: boolean) => void
}) {
    const [sectionCode, setSectionCode] = useState('')
    const [passkey, setPasskey] = useState('')
    const [authError, setAuthError] = useState<string | null>(null)
    const [checkingAccess, setCheckingAccess] = useState(true)

    const [section, setSection] = useState<SectionInfo | null>(null)
    const [entries, setEntries] = useState<GridEntry[]>([])
    const [todaySubstitutions, setTodaySubstitutions] = useState<TodaySubstitution[]>([])
    const [hasPublishedTimetable, setHasPublishedTimetable] = useState(true)
    const [loadingSchedule, setLoadingSchedule] = useState(false)
    const [selectedBatch, setSelectedBatch] = useState<number | 'all'>('all')
    const navigate = useNavigate()

    // Check saved credentials on mount
    useEffect(() => {
        const saved = localStorage.getItem(STORAGE_KEY)
        if (saved) {
            try {
                const {code, key} = JSON.parse(saved)
                if (code && key) {
                    setSectionCode(code)
                    setPasskey(key)
                    fetchSchedule(code, key)
                    return
                }
            } catch {
                localStorage.removeItem(STORAGE_KEY)
            }
        }
        setCheckingAccess(false)
        navigate('/login?mode=student', {replace: true})
    }, [])

    // Auto-refresh schedule periodically (every 15s) when a section is active
    useEffect(() => {
        if (!sectionCode || !passkey) return
        const interval = setInterval(() => {
            fetchSchedule(sectionCode, passkey, true)
        }, 15000)
        return () => clearInterval(interval)
    }, [sectionCode, passkey])

    async function fetchSchedule(code: string, key: string, isSilent = false) {
        setLoadingSchedule(true)
        setAuthError(null)

        try {
            const data = await api<any>('/api/sections/access', {
                method: 'POST',
                body: JSON.stringify({code: code.trim(), passkey: key.trim()})
            })

            if (!data || !data.success) {
                const message = data?.error || 'Failed to authenticate section credentials.'
                localStorage.removeItem(STORAGE_KEY)
                setSection(null)
                onAuthenticationChange(false)
                navigate('/login?mode=student', {replace: true, state: {error: message}})
                return
            }

            // Success
            setSection(data.section)
            onAuthenticationChange(true)
            setHasPublishedTimetable(data.has_published_timetable)
            const todaySubs: TodaySubstitution[] = data.today_substitutions || []
            setTodaySubstitutions(todaySubs)

            // Map today's substitutions strictly by exact timetable_entry_id
            // to ensure a substitution ONLY highlights its specific scheduled lecture slot
            const subByEntryId = new Map<string, TodaySubstitution>()
            for (const sub of todaySubs) {
                if (sub.entry_id) subByEntryId.set(sub.entry_id, sub)
            }

            const gridEntries: GridEntry[] = (data.entries || []).map((e: RawEntry) => {
                // Strictly match by exact entry ID
                const sub = subByEntryId.get(e.id) || null

                return {
                    id: e.id,
                    day_of_week: e.day_of_week,
                    period: e.period,
                    course_code: e.course_code,
                    course_name: e.course_name,
                    room_name: e.room_name,
                    faculty_name: e.faculty_name,
                    is_elective: e.is_elective,
                    batch: e.batch,
                    substitution: sub
                        ? {
                            status: sub.status,
                            substitute_name: sub.substitute_name,
                            requester_name: sub.requester_name,
                        }
                        : null,
                }
            })
            setEntries(gridEntries)

            // Save to localStorage
            localStorage.setItem(STORAGE_KEY, JSON.stringify({code: code.trim().toUpperCase(), key: key.trim()}))
        } catch (err: any) {
            const message = err.message || 'Network error fetching section timetable.'
            setAuthError(message)
            if (!isSilent) {
                onAuthenticationChange(false)
                navigate('/login?mode=student', {replace: true, state: {error: message}})
            }
        } finally {
            setLoadingSchedule(false)
            setCheckingAccess(false)
        }
    }

    function handleSwitchSection() {
        localStorage.removeItem(STORAGE_KEY)
        setSection(null)
        onAuthenticationChange(false)
        setEntries([])
        setTodaySubstitutions([])
        setPasskey('')
        setAuthError(null)
        navigate('/login?mode=student')
    }

    // Filter entries by batch if selected
    const displayedEntries =
        selectedBatch === 'all'
            ? entries
            : entries.filter((e) => e.batch === null || e.batch === selectedBatch)

    const electiveCount = displayedEntries.filter((e) => e.is_elective).length

    // ==========================================
    // VIEW A: Passkey Access Gate
    // ==========================================
    if (!section) {
        return <div className="card" style={{maxWidth: 480, margin: '3rem auto', textAlign: 'center'}}>
            <p className="text-muted">{checkingAccess || loadingSchedule ? 'Verifying saved section access…' : 'Returning to the campus portal…'}</p>
        </div>
    }

    // ==========================================
    // VIEW B: Authenticated Section Timetable View
    // ==========================================
    return (
        <div>
            {/* Top Header */}
            <div className="page-header" style={{alignItems: 'flex-start'}}>
                <div>
                    <div className="flex items-center gap-2" style={{marginBottom: '0.4rem'}}>
                        <span className="badge badge-success">Official Campus Schedule</span>
                        <span className="badge badge-primary">{section.code}</span>
                        <span className="badge" style={{background: '#f1f5f9', color: '#334155'}}>
              {section.program_name} (Sem {section.semester})
            </span>
                    </div>

                    {authError && <div className="alert alert-warning">{authError}</div>}
                    <h1 className="page-title" style={{display: 'flex', alignItems: 'center', gap: '0.6rem'}}>
                        <CalendarIcon size={26} style={{color: 'var(--primary-600, #2563eb)'}}/>
                        <span>Section {section.name} Timetable</span>
                    </h1>
                    <p className="page-subtitle">
                        Live schedule for Section <strong>{section.name}</strong> ({section.code}). Real-time
                        substitutions and classroom assignments update automatically.
                    </p>
                </div>

                <div className="page-header-actions">
                    <button
                        onClick={() => fetchSchedule(section.code, passkey, false)}
                        className="btn btn-secondary btn-sm"
                        disabled={loadingSchedule}
                        title="Refresh schedule"
                    >
                        <RefreshIcon size={14} className={loadingSchedule ? 'spin' : ''}/>
                        <span>Refresh</span>
                    </button>
                    <button
                        onClick={() => window.print()}
                        className="btn btn-secondary btn-sm"
                        title="Print or save PDF of schedule"
                    >
                        <span>Print Timetable</span>
                    </button>
                    <button
                        onClick={handleSwitchSection}
                        className="btn btn-secondary btn-sm"
                        style={{color: '#dc2626'}}
                        title="Switch Section"
                    >
                        <span>Switch Section</span>
                    </button>
                </div>
            </div>

            {/* Batch Selector Bar */}
            {section.batch_count > 1 && (
                <div
                    className="card"
                    style={{
                        padding: '0.75rem 1.25rem',
                        marginBottom: '1.25rem',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        flexWrap: 'wrap',
                        gap: '0.75rem',
                        background: 'var(--bg-secondary, #f8fafc)',
                    }}
                >
                    <div style={{display: 'flex', alignItems: 'center', gap: '0.5rem'}}>
                        <UsersIcon size={16} className="text-muted"/>
                        <span style={{fontSize: '0.875rem', fontWeight: 600}}>Filter Practical Batches:</span>
                    </div>
                    <div style={{display: 'inline-flex', gap: '0.4rem'}}>
                        <button
                            onClick={() => setSelectedBatch('all')}
                            className={`btn btn-sm ${selectedBatch === 'all' ? 'btn-primary' : 'btn-secondary'}`}
                            style={{fontSize: '0.825rem', padding: '0.25rem 0.75rem'}}
                        >
                            All Batches
                        </button>
                        {Array.from({length: section.batch_count}, (_, i) => i + 1).map((b) => (
                            <button
                                key={b}
                                onClick={() => setSelectedBatch(b)}
                                className={`btn btn-sm ${selectedBatch === b ? 'btn-primary' : 'btn-secondary'}`}
                                style={{fontSize: '0.825rem', padding: '0.25rem 0.75rem'}}
                            >
                                Batch {b} (B{b})
                            </button>
                        ))}
                    </div>
                </div>
            )}

            {/* Realtime Substitution Live Broadcast Banner */}
            {todaySubstitutions.length > 0 && (
                <div
                    className="card"
                    style={{
                        marginBottom: '1.5rem',
                        borderLeft: '4px solid #3b82f6',
                        background: '#eff6ff',
                    }}
                >
                    <h3
                        style={{
                            fontSize: '1rem',
                            fontWeight: 700,
                            color: '#1e3a8a',
                            display: 'flex',
                            alignItems: 'center',
                            gap: '0.5rem',
                            margin: '0 0 0.75rem',
                        }}
                    >
                        <ClockIcon size={18}/>
                        <span>Today's Substitution &amp; Lecture Status Updates</span>
                    </h3>
                    <div style={{display: 'flex', flexDirection: 'column', gap: '0.5rem'}}>
                        {todaySubstitutions.map((sub) => {
                            const isAssigned = sub.status === 'assigned' && sub.substitute_name
                            const isUnfilled = sub.status === 'unfilled' || sub.status === 'expired'
                            const isPending = sub.status === 'open'

                            return (
                                <div
                                    key={sub.id}
                                    style={{
                                        display: 'flex',
                                        alignItems: 'center',
                                        justifyContent: 'space-between',
                                        padding: '0.6rem 0.85rem',
                                        borderRadius: '8px',
                                        background: '#ffffff',
                                        border: '1px solid #bfdbfe',
                                        flexWrap: 'wrap',
                                        gap: '0.5rem',
                                    }}
                                >
                                    <div>
                    <span style={{fontWeight: 700, color: '#0f172a', marginRight: '0.5rem'}}>
                      Period {sub.period} ({sub.start_time?.slice(0, 5)} - {sub.end_time?.slice(0, 5)})
                    </span>
                                        <span style={{color: '#475569'}}>
                      {sub.course_name} ({sub.course_code})
                    </span>
                                    </div>

                                    <div>
                                        {isAssigned && (
                                            <span
                                                className="badge"
                                                style={{
                                                    background: '#dcfce7',
                                                    color: '#15803d',
                                                    fontWeight: 600,
                                                    display: 'inline-flex',
                                                    alignItems: 'center',
                                                    gap: '0.35rem',
                                                }}
                                            >
                        <CheckCircleIcon size={13}/>
                        Substitute: {sub.substitute_name} (Original: {sub.requester_name})
                      </span>
                                        )}
                                        {isUnfilled && (
                                            <span
                                                className="badge"
                                                style={{
                                                    background: '#fee2e2',
                                                    color: '#b91c1c',
                                                    fontWeight: 600,
                                                    display: 'inline-flex',
                                                    alignItems: 'center',
                                                    gap: '0.35rem',
                                                }}
                                            >
                        <AlertCircleIcon size={13}/>
                        Period Free / Self Study (Faculty Unavailable)
                      </span>
                                        )}
                                        {isPending && (
                                            <span
                                                className="badge"
                                                style={{
                                                    background: '#fef3c7',
                                                    color: '#92400e',
                                                    fontWeight: 600,
                                                    display: 'inline-flex',
                                                    alignItems: 'center',
                                                    gap: '0.35rem',
                                                }}
                                            >
                        <ClockIcon size={13}/>
                        Substitute Confirmation In Progress
                      </span>
                                        )}
                                    </div>
                                </div>
                            )
                        })}
                    </div>
                </div>
            )}

            {/* Summary KPI Badges */}
            {displayedEntries.length > 0 && (
                <div className="grid-3" style={{marginBottom: '1.5rem'}}>
                    <div className="stat-card" style={{padding: '0.85rem 1.25rem'}}>
                        <div className="stat-icon indigo" style={{width: 38, height: 38}}>
                            <BookOpenIcon size={18}/>
                        </div>
                        <div>
                            <div className="stat-value" style={{fontSize: '1.25rem'}}>
                                {displayedEntries.length}
                            </div>
                            <div className="stat-label">Scheduled Lectures</div>
                        </div>
                    </div>

                    <div className="stat-card" style={{padding: '0.85rem 1.25rem'}}>
                        <div className="stat-icon purple" style={{width: 38, height: 38}}>
                            <LayersIcon size={18}/>
                        </div>
                        <div>
                            <div className="stat-value" style={{fontSize: '1.25rem'}}>
                                {electiveCount}
                            </div>
                            <div className="stat-label">Elective Sessions</div>
                        </div>
                    </div>

                    <div className="stat-card" style={{padding: '0.85rem 1.25rem'}}>
                        <div className="stat-icon emerald" style={{width: 38, height: 38}}>
                            <CalendarIcon size={18}/>
                        </div>
                        <div>
                            <div className="stat-value" style={{fontSize: '1.25rem'}}>5 Days</div>
                            <div className="stat-label">Monday – Friday</div>
                        </div>
                    </div>
                </div>
            )}

            {!hasPublishedTimetable ? (
                <div className="card" style={{textAlign: 'center', padding: '3.5rem 1rem'}}>
                    <AlertCircleIcon size={36} style={{color: '#f59e0b', margin: '0 auto 1rem'}}/>
                    <h3 style={{fontSize: '1.15rem', fontWeight: 600, marginBottom: '0.5rem'}}>
                        No Published Timetable
                    </h3>
                    <p className="text-muted" style={{maxWidth: '450px', margin: '0 auto'}}>
                        The timetable for Section {section.name} is currently being scheduled or reviewed by the
                        administration. Please check back later.
                    </p>
                </div>
            ) : (
                /* Timetable Grid with Live Substitution Color Legend */
                <div style={{marginBottom: '2rem'}}>
                    <div
                        style={{
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            flexWrap: 'wrap',
                            gap: '0.75rem',
                            padding: '0.65rem 1rem',
                            marginBottom: '0.85rem',
                            background: '#f8fafc',
                            border: '1px solid #e2e8f0',
                            borderRadius: '8px',
                            fontSize: '0.825rem',
                        }}
                    >
            <span style={{fontWeight: 700, color: '#334155'}}>
              Today's Substitution Color Guide:
            </span>
                        <div style={{display: 'flex', alignItems: 'center', gap: '1.25rem', flexWrap: 'wrap'}}>
              <span
                  style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: '0.4rem',
                      fontWeight: 600,
                      color: '#854d0e',
                  }}
              >
                <span
                    style={{
                        width: 14,
                        height: 14,
                        borderRadius: '4px',
                        background: '#fef08a',
                        border: '1.5px solid #eab308',
                        display: 'inline-block',
                    }}
                />
                <span>Yellow: Request Dispatched (Pending)</span>
              </span>

                            <span
                                style={{
                                    display: 'inline-flex',
                                    alignItems: 'center',
                                    gap: '0.4rem',
                                    fontWeight: 600,
                                    color: '#166534',
                                }}
                            >
                <span
                    style={{
                        width: 14,
                        height: 14,
                        borderRadius: '4px',
                        background: '#bbf7d0',
                        border: '1.5px solid #22c55e',
                        display: 'inline-block',
                    }}
                />
                <span>Green: Faculty Assigned</span>
              </span>

                            <span
                                style={{
                                    display: 'inline-flex',
                                    alignItems: 'center',
                                    gap: '0.4rem',
                                    fontWeight: 600,
                                    color: '#991b1b',
                                }}
                            >
                <span
                    style={{
                        width: 14,
                        height: 14,
                        borderRadius: '4px',
                        background: '#fecaca',
                        border: '1.5px solid #ef4444',
                        display: 'inline-block',
                    }}
                />
                <span>Red: Expired / No Assignment (Free Period)</span>
              </span>
                        </div>
                    </div>

                    <WeeklyGrid entries={displayedEntries} viewMode="section"/>
                </div>
            )}
        </div>
    )
}
