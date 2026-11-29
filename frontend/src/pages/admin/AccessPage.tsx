import {KeyIcon} from '../../components/Icons'
import SectionPasskeyManager from '../../components/SectionPasskeyManager'

export default function AccessPage() {
    return (
        <div className="admin-management-page">
            <header className="page-header">
                <div>
                    <p className="eyebrow">Workspace / Access</p>
                    <h1 className="page-title"><KeyIcon size={25}/><span>Access &amp; Passkeys</span></h1>
                    <p className="page-subtitle">Manage the shared Section Code + Passkey access used by students.</p>
                </div>
            </header>
            <SectionPasskeyManager/>
        </div>
    )
}
