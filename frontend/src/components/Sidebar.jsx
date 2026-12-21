
import { useEffect, useState } from "react";

const navigationItems = [
    { id: "overview", label: "Overview", icon: "◫" },
    { id: "applications", label: "Applications", icon: "▤" },
    { id: "interviews", label: "Interviews", icon: "◷" },
    { id: "analytics", label: "Analytics", icon: "▧" },
];

export default function Sidebar({
    activeSection,
    onNavigate,
    userEmail,
    onLogout,
}) {
    const [isCollapsed, setIsCollapsed] = useState(false);
    const [isMobileOpen, setIsMobileOpen] = useState(false);

    useEffect(() => {
        function handleKeyDown(event) {
            if (event.key === "Escape") {
                setIsMobileOpen(false);
            }
        }

        window.addEventListener("keydown", handleKeyDown);

        return () => {
            window.removeEventListener("keydown", handleKeyDown);
        };
    }, []);

    function handleNavigate(sectionId) {
        onNavigate(sectionId);
        setIsMobileOpen(false);
    }

    return (
        <>
            <button
                type="button"
                className="mobile-menu-button"
                onClick={() => setIsMobileOpen(true)}
                aria-label="Open navigation menu"
                aria-expanded={isMobileOpen}
                aria-controls="dashboard-sidebar"
            >
                <svg
                    width="23"
                    height="23"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                >
                    <line x1="4" y1="6" x2="20" y2="6" />
                    <line x1="4" y1="12" x2="20" y2="12" />
                    <line x1="4" y1="18" x2="20" y2="18" />
                </svg>
            </button>

            {isMobileOpen && (
                <button
                    type="button"
                    className="sidebar-overlay"
                    onClick={() => setIsMobileOpen(false)}
                    aria-label="Close navigation menu"
                />
            )}

            <aside
                id="dashboard-sidebar"
                className={`sidebar ${
                    isCollapsed ? "is-collapsed" : ""
                } ${isMobileOpen ? "mobile-open" : ""}`}
            >
                <div className="brand">
                    <div className="brand-icon">J</div>

                    <span className="brand-name">JobTrack</span>

                    <button
                        type="button"
                        className="sidebar-collapse-button"
                        onClick={() =>
                            setIsCollapsed((previous) => !previous)
                        }
                        aria-label={
                            isCollapsed
                                ? "Expand sidebar"
                                : "Collapse sidebar"
                        }
                        aria-expanded={!isCollapsed}
                        title={
                            isCollapsed
                                ? "Expand sidebar"
                                : "Collapse sidebar"
                        }
                    >
                        {isCollapsed ? "»" : "«"}
                    </button>
                </div>

                <nav
                    className="sidebar-nav"
                    aria-label="Main navigation"
                >
                    {navigationItems.map((item) => (
                        <button
                            key={item.id}
                            type="button"
                            className={`nav-item ${
                                activeSection === item.id ? "active" : ""
                            }`}
                            onClick={() => handleNavigate(item.id)}
                            aria-label={item.label}
                            aria-current={
                                activeSection === item.id
                                    ? "page"
                                    : undefined
                            }
                            title={item.label}
                        >
                            <span
                                className="nav-icon"
                                aria-hidden="true"
                            >
                                {item.id === "analytics" ? (
                                    <svg
                                        width="20"
                                        height="20"
                                        viewBox="0 0 24 24"
                                        fill="none"
                                        stroke="currentColor"
                                        strokeWidth="2"
                                        strokeLinecap="round"
                                    >
                                        <line
                                            x1="6"
                                            y1="20"
                                            x2="6"
                                            y2="11"
                                        />
                                        <line
                                            x1="12"
                                            y1="20"
                                            x2="12"
                                            y2="4"
                                        />
                                        <line
                                            x1="18"
                                            y1="20"
                                            x2="18"
                                            y2="14"
                                        />
                                    </svg>
                                ) : (
                                    item.icon
                                )}
                            </span>

                            <span className="nav-label">
                                {item.label}
                            </span>
                        </button>
                    ))}
                </nav>

                <div className="sidebar-footer">
                    <div className="profile-avatar" aria-hidden="true">
                        {(userEmail || "?").charAt(0).toUpperCase()}
                    </div>

                    <div className="profile-details">
                        <strong title={userEmail}>{userEmail}</strong>
                        <button
                            type="button"
                            className="logout-link"
                            onClick={onLogout}
                        >
                            Log out
                        </button>
                    </div>

                    <button
                        type="button"
                        className="logout-icon"
                        onClick={onLogout}
                        aria-label="Log out"
                        title="Log out"
                    >
                        <svg
                            width="18"
                            height="18"
                            viewBox="0 0 24 24"
                            fill="none"
                            stroke="currentColor"
                            strokeWidth="2"
                            strokeLinecap="round"
                            strokeLinejoin="round"
                        >
                            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                            <polyline points="16 17 21 12 16 7" />
                            <line x1="21" y1="12" x2="9" y2="12" />
                        </svg>
                    </button>
                </div>
            </aside>
        </>
    );
}
