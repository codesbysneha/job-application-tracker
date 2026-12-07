
const navigationItems = [
    { id: "overview", label: "Overview", icon: "◫" },
    { id: "applications", label: "Applications", icon: "▤" },
    { id: "interviews", label: "Interviews", icon: "◷" },
    { id: "analytics", label: "Analytics", icon: "▥", comingSoon: true },
];

export default function Sidebar({ activeSection, onNavigate }) {
    return (
        <aside className="sidebar">
            <div className="brand">
                <div className="brand-icon">J</div>
                <span>JobTrack</span>
            </div>

            <div className="workspace-label">WORKSPACE</div>

            <nav className="sidebar-nav" aria-label="Main navigation">
                {navigationItems.map((item) => (
                    <button
                        key={item.id}
                        type="button"
                        className={`nav-item ${
                            activeSection === item.id ? "active" : ""
                        } ${item.comingSoon ? "coming-soon" : ""}`}
                        onClick={() => !item.comingSoon && onNavigate(item.id)}
                        disabled={item.comingSoon}
                        aria-label={item.label}
                        aria-current={
                            activeSection === item.id ? "page" : undefined
                        }
                        title={item.comingSoon ? "Coming soon" : item.label}
                    >
                        <span className="nav-icon" aria-hidden="true">
                            {item.icon}
                        </span>

                        <span className="nav-label">{item.label}</span>

                        {item.comingSoon && (
                            <span className="soon-label">Soon</span>
                        )}
                    </button>
                ))}
            </nav>

            <div className="sidebar-footer">
                <div className="profile-avatar">S</div>
                <div>
                    <strong>My Workspace</strong>
                    <span>Personal tracker</span>
                </div>
            </div>
        </aside>
    );
}
