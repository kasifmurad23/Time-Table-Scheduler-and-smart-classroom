interface TimetablePrintHeaderProps {
    title: string
    versionStatus?: string
    createdAt?: string
}

export default function TimetablePrintHeader({title, versionStatus, createdAt}: TimetablePrintHeaderProps) {
    return (
        <header className="timetable-print-header">
            <div className="print-brand">TS-SC · Smart Classroom &amp; Timetable Scheduler</div>
            <h1>{title}</h1>
            <p>
                {versionStatus && `${versionStatus.toUpperCase()} version`}
                {versionStatus && createdAt && ' · '}
                {createdAt && `Generated ${new Date(createdAt).toLocaleString()}`}
            </p>
        </header>
    )
}
