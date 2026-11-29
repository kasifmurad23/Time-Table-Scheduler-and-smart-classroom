import {useEffect, useMemo, useState} from 'react'
import {api} from '../lib/api'
import {CheckCircleIcon, KeyIcon, RefreshIcon, UsersIcon} from './Icons'

interface SectionAccess {
    id: string
    name: string
    code: string | null
    program_name: string
    department_name: string
    academic_year: string
    semester: number | null
    strength: number | null
    batch_count: number | null
    access_active: boolean
    passkey_set: boolean
}

interface IssuedCredential {
    section_id: string
    section_name: string
    section_code: string
    passkey: string
}

export default function SectionPasskeyManager() {
    const [sections, setSections] = useState<SectionAccess[]>([])
    const [issued, setIssued] = useState<Record<string, IssuedCredential>>({})
    const [loading, setLoading] = useState(true)
    const [busyId, setBusyId] = useState<string | null>(null)
    const [copiedId, setCopiedId] = useState<string | null>(null)
    const [search, setSearch] = useState('')
    const [error, setError] = useState<string | null>(null)

    async function loadSections() {
        setLoading(true)
        try {
            setSections(await api<SectionAccess[]>('/api/admin/sections/access'))
            setError(null)
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not load section access.')
        } finally {
            setLoading(false)
        }
    }

    useEffect(() => {
        void loadSections()
    }, [])

    const filtered = useMemo(() => {
        const query = search.trim().toLowerCase()
        if (!query) return sections
        return sections.filter((section) =>
            section.name.toLowerCase().includes(query)
            || (section.code || '').toLowerCase().includes(query)
            || section.department_name.toLowerCase().includes(query)
            || section.program_name.toLowerCase().includes(query))
    }, [sections, search])

    async function issueCredential(section: SectionAccess) {
        const reset = section.passkey_set
        if (reset && !window.confirm(`Reset the shared passkey for ${section.name}? The previous passkey will stop working immediately.`))
            return
        setBusyId(section.id)
        setError(null)
        try {
            const result = await api<IssuedCredential>(
                `/api/admin/sections/access/${section.id}/${reset ? 'reset' : 'credentials'}`,
                {method: 'POST'},
            )
            setIssued((current) => ({...current, [section.id]: result}))
            await loadSections()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not issue section credentials.')
        } finally {
            setBusyId(null)
        }
    }

    async function copyInfo(section: SectionAccess) {
        const credential = issued[section.id]
        if (!credential) return
        try {
            await navigator.clipboard.writeText(`Section: ${credential.section_name}\nSection Code: ${credential.section_code}\nPasskey: ${credential.passkey}`)
            setCopiedId(section.id)
            window.setTimeout(() => setCopiedId(null), 2000)
        } catch {
            setError('Could not access the clipboard. Copy the newly issued passkey from the table.')
        }
    }

    async function toggleActive(section: SectionAccess) {
        const nextActive = !section.access_active
        if (!window.confirm(`${nextActive ? 'Activate' : 'Deactivate'} shared access for ${section.name}?`)) return
        setBusyId(section.id)
        setError(null)
        try {
            await api(`/api/admin/sections/access/${section.id}/active`, {
                method: 'PATCH',
                body: JSON.stringify({active: nextActive}),
            })
            await loadSections()
        } catch (cause) {
            setError(cause instanceof Error ? cause.message : 'Could not update section access.')
        } finally {
            setBusyId(null)
        }
    }

    return (
        <div className="card" style={{marginTop: '2rem'}}>
            <div style={{display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '1rem', marginBottom: '1rem'}}>
                <div>
                    <h2 style={{display: 'flex', alignItems: 'center', gap: '0.5rem', margin: 0}}>
                        <KeyIcon size={22} style={{color: 'var(--primary, #3b82f6)'}}/>
                        Section Access &amp; Passkey Manager
                    </h2>
                    <p className="text-muted" style={{margin: '0.25rem 0 0', fontSize: '0.9rem'}}>
                        Each section shares one code and passkey. Newly issued passkeys are shown once and are not retrievable later.
                    </p>
                </div>
                <div style={{display: 'flex', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap'}}>
                    <input type="text" placeholder="Search section or program…" value={search}
                           onChange={(event) => setSearch(event.target.value)} className="input"
                           style={{width: 220, minWidth: 160, padding: '0.4rem 0.75rem', fontSize: '0.875rem'}}/>
                    <button onClick={loadSections} className="btn btn-secondary btn-sm" disabled={loading}>
                        <RefreshIcon size={14} className={loading ? 'spin' : ''}/><span>Refresh</span>
                    </button>
                </div>
            </div>
            {error && <div className="alert alert-danger" role="alert">{error}</div>}
            {loading ? <div className="text-muted" style={{padding: '2rem', textAlign: 'center'}}>Loading sections…</div>
                : filtered.length === 0 ? <div className="text-muted" style={{padding: '2rem', textAlign: 'center'}}>No sections found.</div>
                    : <div className="table-responsive">
                        <table className="table" style={{width: '100%', fontSize: '0.9rem'}}>
                            <thead><tr style={{textAlign: 'left'}}>
                                <th>Section</th><th>Student Section Code</th><th>Passkey</th>
                                <th>Program &amp; Semester</th><th>Batches</th><th>Actions</th>
                            </tr></thead>
                            <tbody>{filtered.map((section) => {
                                const credential = issued[section.id]
                                return <tr key={section.id} style={{verticalAlign: 'middle'}}>
                                    <td style={{fontWeight: 600}}>
                                        <span style={{display: 'inline-flex', alignItems: 'center', gap: '0.4rem'}}>
                                            <UsersIcon size={14} className="text-muted"/>{section.name}
                                        </span>
                                        <small className="text-muted" style={{display: 'block'}}>
                                            {section.department_name} · {section.academic_year} · {section.access_active ? 'Active' : 'Inactive'}
                                        </small>
                                    </td>
                                    <td><code>{credential?.section_code || section.code || 'Not issued'}</code></td>
                                    <td><code>{credential?.passkey || (section.passkey_set ? 'Set — hidden' : 'Not set')}</code></td>
                                    <td>{section.program_name || '—'} (Sem {section.semester ?? '—'})</td>
                                    <td>{section.batch_count ?? 0}</td>
                                    <td>
                                        <div style={{display: 'inline-flex', flexWrap: 'wrap', gap: '0.4rem'}}>
                                            <button onClick={() => void copyInfo(section)} disabled={!credential}
                                                    className="btn btn-secondary btn-sm" title="Copy newly issued credentials">
                                                {copiedId === section.id ? <><CheckCircleIcon size={13}/><span>Copied</span></> : <span>Copy Info</span>}
                                            </button>
                                            <button onClick={() => void issueCredential(section)} disabled={busyId === section.id}
                                                    className="btn btn-secondary btn-sm">
                                                <RefreshIcon size={12} className={busyId === section.id ? 'spin' : ''}/>
                                                <span>{busyId === section.id ? 'Working…' : section.passkey_set ? 'Reset' : 'Generate'}</span>
                                            </button>
                                            <button onClick={() => void toggleActive(section)} disabled={busyId === section.id}
                                                    className="btn btn-secondary btn-sm">
                                                {section.access_active ? 'Deactivate' : 'Activate'}
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            })}</tbody>
                        </table>
                    </div>}
        </div>
    )
}
