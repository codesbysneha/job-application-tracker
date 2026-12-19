
// Same four counts as before, with plain labels.
const statDefinitions = [
    { key: "total", label: "Applications" },
    { key: "interviews", label: "At interview or offer stage" },
    { key: "offers", label: "Offers" },
    { key: "responses", label: "Heard back" },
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
                    <span className="stat-label">{stat.label}</span>
                    <div className="stat-value">{stats[stat.key]}</div>
                </article>
            ))}
        </section>
    );
}
