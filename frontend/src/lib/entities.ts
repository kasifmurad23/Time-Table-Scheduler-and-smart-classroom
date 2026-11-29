/**
 * Entity definitions driving the generic Admin CRUD UI (Phase 2).
 * Each definition maps to an admin resource exposed by the backend API.
 */

export type FieldType =
    | 'text'
    | 'number'
    | 'boolean'
    | 'time'
    | 'json'
    | 'tags'
    | 'select'
    | 'multiselect'

export interface RelationSync {
    joinTable: string
    sourceKey: string
    targetKey: string
}

export interface EntityField {
    name: string
    label: string
    type: FieldType
    required?: boolean
    /** static options for `select` */
    options?: { value: string; label: string }[]
    /** entity name whose rows populate a select/multiselect, label taken from its `name`/`code` column */
    reference?: string
    /** when set, values are synced to a join table instead of the row itself */
    relation?: RelationSync
}

export interface OrderRule {
    column: string
    ascending?: boolean
}

export interface EntityDef {
    /** table name */
    name: string
    label: string
    singular: string
    fields: EntityField[]
    endpointPath?: string
    readOnly?: boolean
    orderBy?: OrderRule[]
}

const DAYS = [
    {value: '1', label: 'Monday'},
    {value: '2', label: 'Tuesday'},
    {value: '3', label: 'Wednesday'},
    {value: '4', label: 'Thursday'},
    {value: '5', label: 'Friday'},
]

export const ENTITIES: EntityDef[] = [
    {
        name: 'institutions',
        label: 'Institutions',
        singular: 'Institution',
        fields: [{name: 'name', label: 'Name', type: 'text', required: true}],
    },
    {
        name: 'departments',
        label: 'Departments',
        singular: 'Department',
        fields: [
            {name: 'institution_id', label: 'Institution', type: 'select', reference: 'institutions', required: true},
            {name: 'name', label: 'Name', type: 'text', required: true},
        ],
    },
    {
        name: 'programs',
        label: 'Programs',
        singular: 'Program',
        fields: [
            {name: 'name', label: 'Name', type: 'text', required: true},
            {name: 'department_id', label: 'Department', type: 'select', reference: 'departments', required: true},
        ],
    },
    {
        name: 'academic-schemes',
        label: 'Academic schemes',
        singular: 'Academic scheme',
        endpointPath: '/api/admin/academic-schemes',
        readOnly: true,
        fields: [
            {name: 'program_id', label: 'Program', type: 'select', reference: 'programs'},
            {name: 'scheme_year', label: 'Scheme year', type: 'text'},
            {name: 'title', label: 'Title', type: 'text'},
            {name: 'verification_status', label: 'Verification status', type: 'text'},
        ],
    },
    {
        name: 'sections',
        label: 'Sections',
        singular: 'Section',
        fields: [
            {name: 'name', label: 'Name', type: 'text', required: true},
            {name: 'program_id', label: 'Program', type: 'select', reference: 'programs', required: true},
            {name: 'semester', label: 'Semester', type: 'number', required: true},
            {name: 'strength', label: 'Strength', type: 'number', required: true},
            {name: 'batch_count', label: 'Lab Batches', type: 'number', required: false},
        ],
    },
    {
        name: 'student-batches',
        label: 'Student batches',
        singular: 'Student batch',
        endpointPath: '/api/admin/student-batches',
        readOnly: true,
        fields: [
            {name: 'academic_scheme_id', label: 'Academic scheme', type: 'select', reference: 'academic-schemes'},
            {name: 'admission_year', label: 'Admission year', type: 'number'},
            {name: 'label', label: 'Batch label', type: 'text'},
            {name: 'verification_status', label: 'Verification status', type: 'text'},
        ],
    },
    {
        name: 'rooms',
        label: 'Rooms',
        singular: 'Room',
        fields: [
            {name: 'name', label: 'Name', type: 'text', required: true},
            {
                name: 'room_type',
                label: 'Type',
                type: 'select',
                required: true,
                options: [
                    {value: 'classroom', label: 'Classroom'},
                    {value: 'lab', label: 'Lab'},
                    {value: 'seminar', label: 'Seminar'},
                ],
            },
            {name: 'capacity', label: 'Capacity', type: 'number', required: true},
            {name: 'equipment_tags', label: 'Equipment tags (comma separated)', type: 'tags'},
        ],
    },
    {
        name: 'courses',
        label: 'Courses',
        singular: 'Course',
        fields: [
            {name: 'code', label: 'Code', type: 'text', required: true},
            {name: 'name', label: 'Name', type: 'text', required: true},
            {name: 'department_id', label: 'Department', type: 'select', reference: 'departments', required: true},
            {name: 'credits', label: 'Credits', type: 'number'},
            {name: 'sessions_per_week', label: 'Sessions / week', type: 'number', required: true},
            {name: 'lab_required', label: 'Lab required', type: 'boolean'},
            {name: 'is_elective', label: 'Elective (scheduled in reserved blocks)', type: 'boolean'},
        ],
    },
    {
        name: 'section_courses',
        label: 'Section courses',
        singular: 'Section course',
        fields: [
            {name: 'section_id', label: 'Section', type: 'select', reference: 'sections', required: true},
            {name: 'course_id', label: 'Course', type: 'select', reference: 'courses', required: true},
            {name: 'sessions_per_week', label: 'Sessions / week (blank = course default)', type: 'number'},
        ],
    },
    {
        name: 'faculty',
        label: 'Faculty',
        singular: 'Faculty member',
        fields: [
            {name: 'name', label: 'Name', type: 'text', required: true},
            {name: 'email', label: 'Email', type: 'text', required: true},
            {name: 'department_id', label: 'Department', type: 'select', reference: 'departments'},
            {name: 'max_weekly_load', label: 'Max weekly load', type: 'number', required: true},
            {
                name: 'qualification_ids',
                label: 'Qualified courses',
                type: 'multiselect',
                reference: 'courses',
                relation: {
                    joinTable: 'faculty_qualifications',
                    sourceKey: 'faculty_id',
                    targetKey: 'course_id',
                },
            },
        ],
    },
    {
        name: 'substitution_eligibility',
        label: 'Substitute eligibility',
        singular: 'Substitute eligibility rule',
        fields: [
            {name: 'faculty_id', label: 'Faculty member', type: 'select', reference: 'faculty', required: true},
            {name: 'course_id', label: 'Course they may cover', type: 'select', reference: 'courses', required: true},
        ],
    },
    {
        name: 'time_slots',
        label: 'Time slots',
        singular: 'Time slot',
        orderBy: [
            {column: 'day_of_week', ascending: true},
            {column: 'period', ascending: true},
        ],
        fields: [
            {name: 'day_of_week', label: 'Day', type: 'select', options: DAYS, required: true},
            {name: 'period', label: 'Period', type: 'number', required: true},
            {name: 'starts_at', label: 'Starts at', type: 'time', required: true},
            {name: 'ends_at', label: 'Ends at', type: 'time', required: true},
        ],
    },
    {
        name: 'constraints',
        label: 'Constraints',
        singular: 'Constraint',
        orderBy: [{column: 'key', ascending: true}],
        fields: [
            {name: 'key', label: 'Key', type: 'text', required: true},
            {
                name: 'kind',
                label: 'Kind',
                type: 'select',
                required: true,
                options: [
                    {value: 'hard', label: 'Hard'},
                    {value: 'soft', label: 'Soft'},
                ],
            },
            {name: 'value', label: 'Value (JSON)', type: 'json', required: true},
        ],
    },
]

export function getEntity(name: string): EntityDef | undefined {
    return ENTITIES.find((e) => e.name === name)
}

/** Human label for a referenced row (prefers code, title, then name). */
export function refLabel(row: Record<string, unknown>): string {
    if (typeof row.code === 'string' && row.code) return `${row.code} — ${String(row.name ?? '')}`
    if (typeof row.title === 'string' && row.title) {
        return [row.scheme_year, row.title].filter(Boolean).join(' — ')
    }
    if (typeof row.label === 'string' && row.label) return row.label
    return String(row.name ?? row.id ?? '')
}
