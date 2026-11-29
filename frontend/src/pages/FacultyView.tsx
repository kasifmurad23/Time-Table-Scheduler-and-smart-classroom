import {useCallback, useEffect, useState} from 'react'
import {api} from '../lib/api'
import {useAuth} from '../lib/auth'
import WeeklyGrid, {GridEntry, IncomingRequestInfo} from '../components/WeeklyGrid'
import SubstitutionInbox from '../components/SubstitutionInbox'
import PasswordSecuritySection from '../components/PasswordSecuritySection'
import {
    createSubstitutionRequest,
    getLocalDateString,
    getNextLectureDate,
    SessionInfo,
    sweepAllExpiredRequests,
    tryFinaliseRequest,
} from '../lib/substitution'
import {
    AlertCircleIcon,
    CalendarIcon,
    CheckCircleIcon,
    ClockIcon,
    InboxIcon,
    MapPinIcon,
    UsersIcon,
    XIcon,
} from '../components/Icons'

interface Row {
    id: string
    is_elective: boolean
    batch?: number | null
    section_id: string
    course_id: string
    time_slot_id: string
    courses: { code: string; name: string } | null
    rooms: { name: string } | null
    sections: { name: string } | null
    time_slots: { day_of_week: number; period: number; starts_at: string; ends_at?: string } | null
}

interface DispatchedSub {
    id: string
    timetable_entry_id: string
    status: 'open' | 'assigned' | 'unfilled' | 'expired' | 'pending_admin'
    assigned_name?: string | null
    lecture_date: string | null
}

interface CoveringSub {
    id: string
    day_of_week: number
    period: number
    course_code: string
    course_name: string
    room_name: string
    section_name: string
    is_elective: boolean
    batch?: number | null
    requester_name: string
}

interface AvailabilityCandidate {
    faculty_id: string
    name: string
    department_name: string
    priority: number
    weekly_load: number
}

const DAYS = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday']

export default function FacultyView() {
    const {profile} = useAuth()
    const [rows, setRows] = useState<Row[]>([])
    const [dispatchedSubs, setDispatchedSubs] = useState<Map<string, DispatchedSub>>(new Map())
    const [coveringSubs, setCoveringSubs] = useState<CoveringSub[]>([])
    const [incomingRequests, setIncomingRequests] = useState<IncomingRequestInfo[]>([])
    const [error, setError] = useState<string | null>(null)
    const [notice, setNotice] = useState<string | null>(null)
    const [busy, setBusy] = useState<string | null>(null)
    const [busyIncomingId, setBusyIncomingId] = useState<string | null>(null)
    const [activeTab, setActiveTab] = useState<'schedule' | 'request' | 'inbox' | 'security'>('schedule')
    const [requestModalSession, setRequestModalSession] = useState<Row | null>(null)
    const [requestReason, setRequestReason] = useState('')
    const [requestLectureDate, setRequestLectureDate] = useState('')
    const [availabilityCandidates, setAvailabilityCandidates] = useState<AvailabilityCandidate[]>([])
    const [availabilityLoading, setAvailabilityLoading] = useState(false)
    const [availabilityError, setAvailabilityError] = useState<string | null>(null)
    const [candidateSearch, setCandidateSearch] = useState('')
    const [candidateDepartment, setCandidateDepartment] = useState('')

    const loadData = useCallback(async () => {
        if (!profile?.faculty_id) return
        // Sweep open requests
        sweepAllExpiredRequests().catch((err) => console.warn('Automatic sweep error:', err))

        try {
            // 1. Fetch own teaching sessions
            const rawData = await api<any[]>('/api/faculty/timetable')
            // Sort rows chronologically (Monday Period 1 -> Friday Period 6)
            rawData.sort((a, b) => {
                const dayDiff = (a.time_slots?.day_of_week ?? 0) - (b.time_slots?.day_of_week ?? 0)
                if (dayDiff !== 0) return dayDiff
                return (a.time_slots?.period ?? 0) - (b.time_slots?.period ?? 0)
            })
            setRows(rawData as Row[])

            // 2. Fetch dispatched substitution requests by this faculty
            const mySubs = await api<any[]>('/api/substitutions/mine')

            const subMap = new Map<string, DispatchedSub>()
            for (const s of mySubs) {
                if (s.timetable_entry_id && !subMap.has(s.timetable_entry_id)
                    && (!s.lecture_date || s.lecture_date >= getLocalDateString())) {
                    subMap.set(s.timetable_entry_id, {
                        id: s.id,
                        timetable_entry_id: s.timetable_entry_id,
                        status: s.status,
                        assigned_name: s.assigned_name ?? null,
                        lecture_date: s.lecture_date ?? null,
                    })
                }
            }
            setDispatchedSubs(subMap)

            // 3. Fetch substitutions this faculty has accepted to cover for colleagues
            const coveringData = await api<CoveringSub[]>('/api/substitutions/covering')
            setCoveringSubs(coveringData)

            // 4. Fetch incoming coverage requests (open candidate invitations)
            setIncomingRequests(await api<IncomingRequestInfo[]>('/api/substitutions/inbox'))
        } catch (err) {
            console.error('Failed to load faculty schedule:', err)
            setError(err instanceof Error ? err.message : String(err))
        }
    }, [profile])

    useEffect(() => {
        loadData()
        // Polling every 15 seconds to keep substitutions live
        const interval = setInterval(loadData, 15000)
        return () => clearInterval(interval)
    }, [loadData])

    useEffect(() => {
        if (!requestModalSession || !requestLectureDate) {
            setAvailabilityCandidates([])
            return
        }
        let cancelled = false
        setAvailabilityLoading(true)
        setAvailabilityError(null)
        const query = new URLSearchParams({
            entryId: requestModalSession.id,
            lectureDate: requestLectureDate,
        })
        api<AvailabilityCandidate[]>(`/api/faculty/availability?${query}`)
            .then((candidates) => {
                if (!cancelled) setAvailabilityCandidates(candidates)
            })
            .catch((err) => {
                if (!cancelled) setAvailabilityError(err instanceof Error ? err.message : String(err))
            })
            .finally(() => {
                if (!cancelled) setAvailabilityLoading(false)
            })
        return () => {
            cancelled = true
        }
    }, [requestModalSession, requestLectureDate])

    async function handleConfirmRequest(e: React.FormEvent) {
        e.preventDefault()
        if (!profile?.faculty_id || !requestModalSession || !requestModalSession.time_slots || !requestLectureDate) return

        setBusy(requestModalSession.id)
        setError(null)
        setNotice(null)
        try {
            const session: SessionInfo = {
                entryId: requestModalSession.id,
                dayOfWeek: requestModalSession.time_slots.day_of_week,
                startsAt: requestModalSession.time_slots.starts_at,
            }
            await createSubstitutionRequest(session, requestLectureDate, requestReason.trim() || undefined)
            setNotice(`Coverage request for ${requestModalSession.courses?.code} sent for ${requestLectureDate}.`)
            setRequestModalSession(null)
            setRequestReason('')
            setRequestLectureDate('')
            await loadData()
        } catch (err) {
            setError(err instanceof Error ? err.message : String(err))
            console.error('Dispatch failed:', err)
        } finally {
            setBusy(null)
        }
    }

    async function handleAcceptIncoming(candId: string, requestId: string, deadline: string) {
        if (!profile?.faculty_id) return
        if (new Date() > new Date(deadline)) {
            setError('This substitution request has already passed its deadline and is expired.')
            await tryFinaliseRequest(requestId)
            await loadData()
            return
        }

        setBusyIncomingId(candId)
        setError(null)
        try {
            // 1. Update candidate response
            await api(`/api/substitutions/${requestId}/response`, {
                method: 'PUT',
                body: JSON.stringify({response: 'accepted'})
            })

            await tryFinaliseRequest(requestId)
            setNotice('Your response was recorded. Assignment will be finalized after the remaining candidates respond or the deadline passes.')
            await loadData()
        } catch (err) {
            setError(err instanceof Error ? err.message : String(err))
        } finally {
            setBusyIncomingId(null)
        }
    }

    async function handleRejectIncoming(candId: string, requestId: string, _deadline: string) {
        setBusyIncomingId(candId)
        setError(null)
        try {
            await api(`/api/substitutions/${requestId}/response`, {
                method: 'PUT',
                body: JSON.stringify({response: 'rejected'})
            })

            await tryFinaliseRequest(requestId)
            await loadData()
        } catch (err) {
            setError(err instanceof Error ? err.message : String(err))
        } finally {
            setBusyIncomingId(null)
        }
    }

    function openRequestModal(found: Row) {
        if (!found.time_slots) return
        setRequestModalSession(found)
        setRequestReason('')
        setCandidateSearch('')
        setCandidateDepartment('')
        let nextDate = getNextLectureDate(found.time_slots.day_of_week, found.time_slots.starts_at)
        const previous = dispatchedSubs.get(found.id)
        if (previous?.status === 'assigned' && previous.lecture_date === nextDate) {
            const followingWeek = new Date(`${nextDate}T00:00:00`)
            followingWeek.setDate(followingWeek.getDate() + 7)
            nextDate = getLocalDateString(followingWeek)
        }
        setRequestLectureDate(nextDate)
    }

    function handleOpenRequestModal(entry: GridEntry) {
        const found = rows.find((r) => r.id === entry.id)
        if (found) openRequestModal(found)
    }

    // 1. Convert own teaching sessions to grid entries
    const ownGridEntries: GridEntry[] = rows.map((r) => {
        const sub = dispatchedSubs.get(r.id)
        return {
            id: r.id,
            day_of_week: r.time_slots?.day_of_week ?? 0,
            period: r.time_slots?.period ?? 0,
            course_code: r.courses?.code ?? '',
            course_name: r.courses?.name ?? '',
            room_name: r.rooms?.name ?? '',
            section_name: r.sections?.name ? `${r.sections.name}${r.batch ? ` (B${r.batch})` : ''}` : '',
            is_elective: r.is_elective,
            batch: r.batch,
            substitution: sub
                ? {
                    status: sub.status,
                    substitute_name: sub.assigned_name,
                    role: 'requester',
                }
                : null,
        }
    })

    // 2. Convert covering sessions to grid entries
    const coveringGridEntries: GridEntry[] = coveringSubs.map((c) => ({
        id: `cov-${c.id}`,
        day_of_week: c.day_of_week,
        period: c.period,
        course_code: c.course_code,
        course_name: c.course_name,
        room_name: c.room_name,
        section_name: c.section_name,
        is_elective: c.is_elective,
        batch: c.batch,
        substitution: {
            status: 'assigned',
            requester_name: c.requester_name,
            role: 'covering',
        },
    }))

    const allGridEntries = [...ownGridEntries, ...coveringGridEntries]
    const availableDepartments = [...new Set(availabilityCandidates.map((candidate) => candidate.department_name))]
        .sort((a, b) => a.localeCompare(b))
    const filteredAvailabilityCandidates = availabilityCandidates.filter((candidate) =>
        (!candidateSearch.trim() || candidate.name.toLowerCase().includes(candidateSearch.trim().toLowerCase()))
        && (!candidateDepartment || candidate.department_name === candidateDepartment))

    return (
        <div>
            <div className="page-header">
                <div>
                    <h1 className="page-title">
                        <CalendarIcon size={26} style={{color: 'var(--primary-600)'}}/>
                        <span>Faculty Academic Portal</span>
                    </h1>
                    <p className="page-subtitle">
                        View your weekly teaching schedule, manage peer substitution coverage, and respond to incoming
                        requests directly on your timetable.
                    </p>
                </div>

                <div className="page-header-actions">
                    {incomingRequests.length > 0 && (
                        <button
                            onClick={() => setActiveTab('inbox')}
                            className="btn btn-primary btn-sm"
                            style={{position: 'relative'}}
                        >
                            <InboxIcon size={14}/>
                            <span>{incomingRequests.length} Pending Coverage Requests</span>
                        </button>
                    )}
                </div>
            </div>

            {error && (
                <div className="alert alert-danger" style={{marginBottom: '1.5rem'}}>
                    <AlertCircleIcon size={18}/>
                    <span>{error}</span>
                </div>
            )}

            {notice && (
                <div className="alert alert-success" style={{marginBottom: '1.5rem'}}>
                    <CheckCircleIcon size={18}/>
                    <span>{notice}</span>
                </div>
            )}

            {/* Tabs */}
            <div className="tabs" style={{marginBottom: '1.5rem'}}>
                <button
                    className={`tab-btn ${activeTab === 'schedule' ? 'active' : ''}`}
                    onClick={() => setActiveTab('schedule')}
                >
                    <CalendarIcon size={16}/>
                    <span>My Teaching Timetable</span>
                </button>
                <button
                    className={`tab-btn ${activeTab === 'request' ? 'active' : ''}`}
                    onClick={() => setActiveTab('request')}
                >
                    <UsersIcon size={16}/>
                    <span>Request Substitution</span>
                </button>
                <button
                    className={`tab-btn ${activeTab === 'inbox' ? 'active' : ''}`}
                    onClick={() => setActiveTab('inbox')}
                >
                    <InboxIcon size={16}/>
                    <span>Coverage Inbox {incomingRequests.length > 0 && `(${incomingRequests.length})`}</span>
                </button>
                <button
                    className={`tab-btn ${activeTab === 'security' ? 'active' : ''}`}
                    onClick={() => setActiveTab('security')}
                >
                    <span>Password &amp; Security</span>
                </button>
            </div>

            {/* Tab 1: Interactive Teaching Timetable */}
            {activeTab === 'schedule' && (
                <div>
                    {/* Legend Guide */}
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
              Timetable Substitution Color Legend:
            </span>
                        <div style={{display: 'flex', alignItems: 'center', gap: '1.25rem', flexWrap: 'wrap'}}>
              <span style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: '0.4rem',
                  fontWeight: 600,
                  color: '#854d0e'
              }}>
                <span style={{
                    width: 14,
                    height: 14,
                    borderRadius: '4px',
                    background: '#fef08a',
                    border: '1.5px solid #eab308'
                }}/>
                <span>Yellow: Sub Dispatched (Pending)</span>
              </span>

                            <span style={{
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: '0.4rem',
                                fontWeight: 600,
                                color: '#166534'
                            }}>
                <span style={{
                    width: 14,
                    height: 14,
                    borderRadius: '4px',
                    background: '#bbf7d0',
                    border: '1.5px solid #22c55e'
                }}/>
                <span>Green: Class Covered by Colleague</span>
              </span>

                            <span style={{
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: '0.4rem',
                                fontWeight: 600,
                                color: '#0369a1'
                            }}>
                <span style={{
                    width: 14,
                    height: 14,
                    borderRadius: '4px',
                    background: '#e0f2fe',
                    border: '1.5px solid #38bdf8'
                }}/>
                <span>Cyan: You are Subbing this Class</span>
              </span>

                            <span style={{
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: '0.4rem',
                                fontWeight: 600,
                                color: '#991b1b'
                            }}>
                <span style={{
                    width: 14,
                    height: 14,
                    borderRadius: '4px',
                    background: '#fecaca',
                    border: '1.5px solid #ef4444'
                }}/>
                <span>Red: Unfilled / Free Period</span>
              </span>
                        </div>
                    </div>

                    <div className="card" style={{marginBottom: '1.5rem'}}>
                        <div className="card-header">
                            <h2 className="card-title">
                                <CalendarIcon size={18} style={{color: 'var(--primary-600)'}}/>
                                <span>Weekly Teaching Schedule</span>
                            </h2>
                            <div style={{display: 'flex', gap: '0.5rem', alignItems: 'center'}}>
                                <span className="badge badge-primary">{rows.length} Assigned Lectures</span>
                                {coveringSubs.length > 0 && (
                                    <span className="badge"
                                          style={{background: '#e0f2fe', color: '#0369a1', fontWeight: 700}}>
                    +{coveringSubs.length} Covering
                  </span>
                                )}
                            </div>
                        </div>

                        <WeeklyGrid
                            entries={allGridEntries}
                            viewMode="faculty"
                            onRequestSubstitution={handleOpenRequestModal}
                            incomingRequests={incomingRequests}
                            onAcceptRequest={handleAcceptIncoming}
                            onRejectRequest={handleRejectIncoming}
                            actionBusyId={busyIncomingId}
                        />
                    </div>
                </div>
            )}

            {/* Tab 2: Chronological Substitution Request List */}
            {activeTab === 'request' && (
                <div>
                    <div style={{marginBottom: '1.25rem'}}>
                        <div style={{
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            flexWrap: 'wrap',
                            gap: '0.5rem'
                        }}>
                            <div>
                                <h2 style={{fontSize: '1.15rem', fontWeight: 700, color: 'var(--slate-900)'}}>
                                    Chronological Teaching Lectures (Monday – Friday)
                                </h2>
                                <p className="text-muted" style={{fontSize: '0.85rem'}}>
                                    💡 Tip: You can also dispatch coverage requests directly by clicking "Request Sub" on
                                    any tile in your Teaching Timetable.
                                </p>
                            </div>
                        </div>

                        <div className="alert alert-info" style={{marginTop: '0.5rem'}}>
                            Choose a future occurrence of the scheduled lecture. The backend checks the date, slot, and eligible faculty.
                        </div>
                    </div>

                    <div style={{
                        display: 'grid',
                        gridTemplateColumns: 'repeat(auto-fill, minmax(310px, 1fr))',
                        gap: '1rem'
                    }}>
                        {rows.map((r) => {
                            const canRequest = Boolean(r.time_slots)
                            const existingSub = dispatchedSubs.get(r.id)
                            const requestActive = existingSub?.status === 'open' || existingSub?.status === 'pending_admin'

                            return (
                                <div
                                    key={r.id}
                                    className="card"
                                    style={{
                                        display: 'flex',
                                        flexDirection: 'column',
                                        justifyContent: 'space-between',
                                        opacity: canRequest && !requestActive ? 1 : 0.85,
                                        borderLeft: existingSub
                                            ? existingSub.status === 'assigned'
                                                ? '4px solid #16a34a'
                                                : existingSub.status === 'open'
                                                    ? '4px solid #eab308'
                                                    : '4px solid #dc2626'
                                            : canRequest
                                                ? '4px solid var(--primary-500)'
                                                : undefined,
                                    }}
                                >
                                    <div>
                                        <div style={{
                                            display: 'flex',
                                            alignItems: 'center',
                                            justifyContent: 'space-between',
                                            marginBottom: '0.5rem'
                                        }}>
                      <span className="badge badge-neutral">
                        {DAYS[r.time_slots?.day_of_week ?? 0]} · Period {r.time_slots?.period}
                      </span>
                                            {existingSub ? (
                                                <span
                                                    className="badge"
                                                    style={{
                                                        fontSize: '0.7rem',
                                                        fontWeight: 700,
                                                        backgroundColor:
                                                            existingSub.status === 'assigned'
                                                                ? '#dcfce7'
                                                                : existingSub.status === 'open' || existingSub.status === 'pending_admin'
                                                                    ? '#fef08a'
                                                                    : '#fee2e2',
                                                        color:
                                                            existingSub.status === 'assigned'
                                                                ? '#15803d'
                                                                : existingSub.status === 'open' || existingSub.status === 'pending_admin'
                                                                    ? '#854d0e'
                                                                    : '#b91c1c',
                                                    }}
                                                >
                          {existingSub.status === 'assigned'
                              ? existingSub.lecture_date
                                  ? `Covered on ${existingSub.lecture_date}`
                                  : `Covered by ${existingSub.assigned_name ?? 'Colleague'}`
                              : existingSub.status === 'open'
                                  ? 'Request Pending'
                                  : existingSub.status === 'pending_admin'
                                      ? 'Awaiting Admin assignment'
                                          : 'Unfilled'}
                        </span>
                                            ) : (
                                                <span className="badge badge-neutral" style={{fontSize: '0.7rem'}}>
                          Upcoming lecture
                        </span>
                                            )}
                                        </div>

                                        <h3 style={{fontSize: '1.1rem', fontWeight: 800, color: 'var(--slate-900)'}}>
                                            {r.courses?.code}
                                        </h3>
                                        <div style={{
                                            fontSize: '0.85rem',
                                            color: 'var(--slate-700)',
                                            marginBottom: '0.75rem'
                                        }}>
                                            {r.courses?.name}
                                        </div>

                                        <div style={{
                                            display: 'flex',
                                            flexWrap: 'wrap',
                                            gap: '0.4rem',
                                            fontSize: '0.75rem',
                                            marginBottom: '1.25rem'
                                        }}>
                      <span className="meta-chip room">
                        <MapPinIcon size={12}/>
                        <span>{r.rooms?.name}</span>
                      </span>
                                            <span className="meta-chip">
                        <span>Section {r.sections?.name}</span>
                      </span>
                                            <span className="meta-chip">
                        <ClockIcon size={12}/>
                        <span>{r.time_slots?.starts_at ? r.time_slots.starts_at.slice(0, 5) : ''}</span>
                      </span>
                                        </div>
                                    </div>

                                    <div>
                                        <button
                                            onClick={() => openRequestModal(r)}
                                            disabled={Boolean(requestActive) || !canRequest}
                                            className={`btn ${!requestActive && canRequest ? 'btn-primary' : 'btn-secondary'} btn-sm`}
                                            style={{width: '100%'}}
                                        >
                                            <UsersIcon size={14}/>
                                            <span>
                        {requestActive
                            ? existingSub?.status === 'pending_admin' ? 'Awaiting Admin assignment' : 'Substitution request pending'
                            : existingSub?.status === 'assigned'
                            ? 'Request another date'
                            : canRequest
                            ? 'Request Substitute'
                            : 'No scheduled slot'}
                      </span>
                                        </button>
                                    </div>
                                </div>
                            )
                        })}

                        {rows.length === 0 && (
                            <div className="card"
                                 style={{gridColumn: '1 / -1', textAlign: 'center', padding: '3rem 1rem'}}>
                                <p className="text-muted">No sessions assigned in active schedule.</p>
                            </div>
                        )}
                    </div>
                </div>
            )}

            {/* Tab 3: Incoming Inbox */}
            {activeTab === 'inbox' && (
                <div>
                    {profile?.faculty_id && <SubstitutionInbox facultyId={profile.faculty_id}/>}
                </div>
            )}
            {activeTab === 'security' && <PasswordSecuritySection/>}

            {/* Substitution Request Modal Dialog */}
            {requestModalSession && (
                <div className="modal-overlay"
                     onClick={(e) => e.target === e.currentTarget && setRequestModalSession(null)}>
                    <div className="modal-content">
                        <div style={{
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                            marginBottom: '1.25rem',
                            borderBottom: '1px solid var(--border-light)',
                            paddingBottom: '0.75rem'
                        }}>
                            <div>
                                <h3 style={{fontSize: '1.2rem', fontWeight: 800, color: 'var(--slate-900)'}}>
                                    Request Lecture Substitution
                                </h3>
                                <p className="text-muted" style={{fontSize: '0.8rem'}}>
                                    {requestModalSession.courses?.code} — Section {requestModalSession.sections?.name}
                                </p>
                            </div>
                            <button
                                onClick={() => setRequestModalSession(null)}
                                className="btn btn-secondary btn-sm"
                                style={{padding: '0.35rem'}}
                            >
                                <XIcon size={16}/>
                            </button>
                        </div>

                        <div style={{
                            padding: '0.75rem 1rem',
                            background: 'var(--slate-50)',
                            borderRadius: 'var(--radius-md)',
                            marginBottom: '1.25rem',
                            fontSize: '0.85rem'
                        }}>
                            <div style={{
                                fontWeight: 600,
                                color: 'var(--slate-800)',
                                display: 'flex',
                                alignItems: 'center',
                                gap: '0.4rem'
                            }}>
                                <ClockIcon size={15} style={{color: 'var(--primary-600)'}}/>
                                <span>
                  {DAYS[requestModalSession.time_slots?.day_of_week ?? 0]} · Period {requestModalSession.time_slots?.period} ({requestModalSession.time_slots?.starts_at.slice(0, 5)})
                </span>
                            </div>
                            <div className="text-muted" style={{fontSize: '0.78rem', marginTop: '0.2rem'}}>
                                Location: {requestModalSession.rooms?.name}
                            </div>
                        </div>

                        <form onSubmit={handleConfirmRequest}>
                            <div className="form-group">
                                <label className="form-label" htmlFor="lecture-date">Lecture date</label>
                                <input
                                    id="lecture-date"
                                    type="date"
                                    className="input"
                                    min={getLocalDateString()}
                                    required
                                    value={requestLectureDate}
                                    onChange={(event) => setRequestLectureDate(event.target.value)}
                                />
                                <small className="text-muted">
                                    Select a future {DAYS[requestModalSession.time_slots?.day_of_week ?? 0]} occurrence. Responses close before the lecture starts.
                                </small>
                            </div>
                            <div className="form-group">
                                <span className="form-label">Eligible and available faculty</span>
                                {availabilityLoading ? (
                                    <p className="text-muted">Checking qualifications and timetable availability…</p>
                                ) : availabilityError ? (
                                    <div className="alert alert-danger">{availabilityError}</div>
                                ) : availabilityCandidates.length ? (
                                    <>
                                    <div style={{display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '0.55rem', marginBottom: '0.65rem'}}>
                                        <label className="form-group" style={{margin: 0}}>
                                            <span className="form-label">Search eligible faculty</span>
                                            <input className="input" type="search" value={candidateSearch}
                                                   onChange={(event) => setCandidateSearch(event.target.value)}
                                                   placeholder="Search by name"/>
                                        </label>
                                        <label className="form-group" style={{margin: 0}}>
                                            <span className="form-label">Department</span>
                                            <select className="select" value={candidateDepartment}
                                                    onChange={(event) => setCandidateDepartment(event.target.value)}>
                                                <option value="">All departments</option>
                                                {availableDepartments.map((department) =>
                                                    <option key={department} value={department}>{department}</option>)}
                                            </select>
                                        </label>
                                    </div>
                                    <div className="candidate-pool-scroll" style={{display: 'grid', gap: '0.4rem'}}>
                                        {filteredAvailabilityCandidates.map((candidate) => (
                                            <div key={candidate.faculty_id} className="meta-chip"
                                                 style={{justifyContent: 'space-between', padding: '0.5rem 0.65rem'}}>
                                                <span>{candidate.name} · {candidate.department_name} · P{candidate.priority}</span>
                                                <span className="text-muted">Load {candidate.weekly_load}</span>
                                            </div>
                                        ))}
                                        {filteredAvailabilityCandidates.length === 0 && (
                                            <p className="text-muted">No eligible faculty match these filters.</p>
                                        )}
                                    </div>
                                    </>
                                ) : (
                                    <p className="text-muted">No eligible colleagues are currently available for this lecture date.</p>
                                )}
                            </div>
                            <div className="form-group">
                                <label className="form-label" htmlFor="reason">
                                    Reason for absence / coverage request (optional)
                                </label>
                                <textarea
                                    id="reason"
                                    rows={3}
                                    className="textarea"
                                    placeholder="e.g. Attending departmental seminar, medical leave, academic duty..."
                                    value={requestReason}
                                    onChange={(e) => setRequestReason(e.target.value)}
                                />
                            </div>

                            <div style={{
                                display: 'flex',
                                justifyContent: 'flex-end',
                                gap: '0.75rem',
                                marginTop: '1.5rem',
                                borderTop: '1px solid var(--border-light)',
                                paddingTop: '1rem'
                            }}>
                                <button
                                    type="button"
                                    onClick={() => setRequestModalSession(null)}
                                    className="btn btn-secondary"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={Boolean(busy) || availabilityLoading || availabilityCandidates.length === 0 || Boolean(availabilityError)}
                                    className="btn btn-primary"
                                >
                                    <UsersIcon size={16}/>
                                    <span>{busy ? 'Dispatching…' : 'Dispatch Substitution Request'}</span>
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    )
}
