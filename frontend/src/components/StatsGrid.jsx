
const statDefinitions = [
    {
        key: "total",
        label: "Total Applications",
        icon: "▤",
        description: "All applications tracked",
    },
    {
        key: "interviews",
        label: "Reached Interview Stage",
        icon: "◷",
        description: "Applications in interview or offer stage",
    },
    {
        key: "offers",
        label: "Offers Received",
        icon: "✦",
        description: "Successful applications",
    },
    {
        key: "responses",
        label: "Applications with a response",
        icon: "↗",
        description: "Moved beyond the applied stage",
    },
];

export default function StatsGrid({ applications }) {
    const stats = {
        total: applications.length,

        interviews: applications.filter(
            (application) =>
                application.status === "Interview" ||
                application.status === "Offered"
        ).length,

        offers: applications.filter(
            (application) => application.status === "Offered"
        ).length,

        responses: applications.filter(
            (application) =>
                application.status !== "Applied" &&
                application.status !== "Withdrawn"
        ).length,
    };

    return (
        <section className="stats-grid" aria-label="Application statistics">
            {statDefinitions.map((stat) => (
                <article className="stat-card" key={stat.key}>
                    <div className="stat-card-top">
                        <span className="stat-label">{stat.label}</span>
                        <span className="stat-icon" aria-hidden="true">
                            {stat.icon}
                        </span>
                    </div>

                    <div className="stat-value">{stats[stat.key]}</div>
                    <p className="stat-description">{stat.description}</p>
                </article>
            ))}
        </section>
    );
}
