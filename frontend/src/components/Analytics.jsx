
const STATUS_COLORS = {
    Applied: "#3b82f6",
    Assessment: "#8b5cf6",
    Interview: "#f59e0b",
    Offered: "#10b981",
    Rejected: "#ef4444",
    Withdrawn: "#94a3b8",
};

// Month and day are separate so narrow screens can stack them on two lines.
function formatWeekParts(weekStart) {
    const date = new Date(`${weekStart}T00:00:00`);

    return {
        month: date.toLocaleDateString("en", { month: "short" }),
        day: date.toLocaleDateString("en", { day: "numeric" }),
    };
}

function percent(part, whole) {
    return whole > 0 ? (part / whole) * 100 : 0;
}

function ActivityChart({ weeks }) {
    const maxCount = Math.max(...weeks.map((week) => week.count), 1);
    const niceMax = maxCount <= 4 ? 4 : Math.ceil(maxCount / 4) * 4;
    const ticks = [4, 3, 2, 1, 0].map((i) => (niceMax * i) / 4);

    return (
        <div className="activity-chart">
            <span className="axis-title axis-title-y">Applications</span>

            <div className="activity-plot">
                <div className="activity-y-axis" aria-hidden="true">
                    {ticks.map((tick) => (
                        <span
                            key={tick}
                            style={{ bottom: `${(tick / niceMax) * 100}%` }}
                        >
                            {tick}
                        </span>
                    ))}
                </div>

                <div
                    className="activity-bars"
                    role="img"
                    aria-label="Applications per week for the last 8 weeks"
                >
                    <div className="activity-grid" aria-hidden="true">
                        {ticks.map((tick) => (
                            <div
                                key={tick}
                                className="activity-gridline"
                                style={{
                                    bottom: `${(tick / niceMax) * 100}%`,
                                }}
                            />
                        ))}
                    </div>

                    {weeks.map((week, index) => (
                        <div className="activity-column" key={week.weekStart}>
                            <div className="activity-bar-area">
                                {week.count > 0 && (
                                    <span className="activity-value">
                                        {week.count}
                                    </span>
                                )}

                                <div
                                    className={`activity-bar${
                                        index === weeks.length - 1
                                            ? " activity-bar-current"
                                            : ""
                                    }`}
                                    style={{
                                        height: `${(week.count / niceMax) * 100}%`,
                                    }}
                                />
                            </div>

                            <span className="activity-label">
                                <span className="activity-label-month">
                                    {formatWeekParts(week.weekStart).month}
                                </span>{" "}
                                <span className="activity-label-day">
                                    {formatWeekParts(week.weekStart).day}
                                </span>
                            </span>
                        </div>
                    ))}
                </div>
            </div>

            <span className="axis-title">Week starting (Monday)</span>
        </div>
    );
}

function StatusDonut({ distribution }) {
    const total = distribution.reduce((sum, status) => sum + status.count, 0);
    const visible = distribution.filter((status) => status.count > 0);

    if (total === 0) {
        return <p className="analytics-empty">No applications yet.</p>;
    }

    const segments = visible.map((status, index) => {
        const pct = percent(status.count, total);

        const before = visible
            .slice(0, index)
            .reduce((sum, item) => sum + percent(item.count, total), 0);

        return {
            ...status,
            pct,
            dashOffset: 25 - before,
        };
    });

    return (
        <div className="donut-wrap">
            <div className="donut">
                <svg
                    viewBox="0 0 42 42"
                    role="img"
                    aria-label="Applications by status"
                >
                    <circle
                        cx="21"
                        cy="21"
                        r="15.9155"
                        fill="none"
                        stroke="#e5e7eb"
                        strokeWidth="5"
                    />

                    {segments.map((status) => (
                        <circle
                            key={status.status}
                            cx="21"
                            cy="21"
                            r="15.9155"
                            fill="none"
                            stroke={STATUS_COLORS[status.status] ?? "#64748b"}
                            strokeWidth="5"
                            strokeDasharray={`${status.pct} ${100 - status.pct}`}
                            strokeDashoffset={status.dashOffset}
                        />
                    ))}
                </svg>

                <div className="donut-centre">
                    <strong>{total}</strong>
                    <span>total</span>
                </div>
            </div>

            <ul className="donut-legend">
                {visible.map((status) => (
                    <li key={status.status}>
                        <span
                            className="legend-dot"
                            style={{
                                background:
                                    STATUS_COLORS[status.status] ?? "#64748b",
                            }}
                        />

                        <span className="legend-name">
                            {status.status}
                        </span>

                        <span className="legend-count">
                            {status.count}{" "}
                            <small>
                                ({percent(status.count, total).toFixed(0)}%)
                            </small>
                        </span>
                    </li>
                ))}
            </ul>
        </div>
    );
}

function Funnel({ funnel }) {
    const {
        totalApplications,
        reachedInterviewStage,
        offersReceived,
    } = funnel;

    const stages = [
        {
            label: "Applied",
            count: totalApplications,
            width: 100,
            note: null,
        },
        {
            label: "Reached interview",
            count: reachedInterviewStage,
            width: percent(reachedInterviewStage, totalApplications),
            note: `${percent(
                reachedInterviewStage,
                totalApplications
            ).toFixed(0)}% of applications`,
        },
        {
            label: "Offers",
            count: offersReceived,
            width: percent(offersReceived, totalApplications),
            note: `${percent(
                offersReceived,
                reachedInterviewStage
            ).toFixed(0)}% of interviewed`,
        },
    ];

    return (
        <>
            <div className="funnel-list">
                {stages.map((stage) => (
                    <div className="funnel-stage" key={stage.label}>
                        <div className="funnel-stage-info">
                            <span>{stage.label}</span>
                            <strong>{stage.count}</strong>
                        </div>

                        <div className="funnel-track">
                            <div
                                className="funnel-bar"
                                style={{
                                    width: `${stage.width}%`,
                                }}
                            />
                        </div>

                        {stage.note && (
                            <span className="funnel-note">
                                {stage.note}
                            </span>
                        )}
                    </div>
                ))}
            </div>

            <p className="analytics-note">
                "Reached interview" counts each application once if it has an
                interview recorded, is at Interview or Offered now, or was at
                one of those stages according to its status history. Offers
                include offers that were later withdrawn.
            </p>
        </>
    );
}

function Insights({ funnel, insights }) {
    const avgDays = insights.avgDaysToFirstInterview;

    const metrics = [
        {
            label: "Interview rate",
            value: `${funnel.interviewRate.toFixed(1)}%`,
            hint: "Applications that reached an interview",
        },
        {
            label: "Offer rate",
            value: `${funnel.offerRate.toFixed(1)}%`,
            hint: "Applications that received an offer",
        },
        {
            label: "Time to first interview",
            value: avgDays == null ? "—" : `${avgDays.toFixed(1)} days`,
            hint: "Average from applied date to first interview",
        },
        {
            label: "Interviews logged",
            value: insights.totalInterviews,
            hint: "Across all applications",
        },
    ];

    return (
        <div className="insights-grid">
            {metrics.map((metric) => (
                <div className="insight" key={metric.label}>
                    <span className="insight-label">
                        {metric.label}
                    </span>

                    <strong className="insight-value">
                        {metric.value}
                    </strong>

                    <span className="insight-hint">
                        {metric.hint}
                    </span>
                </div>
            ))}
        </div>
    );
}

export default function Analytics({ data }) {
    if (!data) {
        return <p>No analytics data available.</p>;
    }

    const {
        applicationsPerWeek = [],
        statusDistribution = [],
        funnel,
        insights,
    } = data;

    if (!funnel || !insights) {
        return <p>No analytics data available.</p>;
    }

    return (
        <section className="analytics-page">
            <p className="analytics-intro">
                Understand your job application progress.
            </p>

            <div className="analytics-grid">
                <div className="analytics-card">
                    <h3>Application activity</h3>

                    <p className="analytics-description">
                        Applications submitted over the last 8 weeks.
                    </p>

                    <ActivityChart weeks={applicationsPerWeek} />
                </div>

                <div className="analytics-card">
                    <h3>Status distribution</h3>

                    <p className="analytics-description">
                        Where your applications stand right now.
                    </p>

                    <StatusDonut distribution={statusDistribution} />
                </div>

                <div className="analytics-card">
                    <h3>Application funnel</h3>

                    <p className="analytics-description">
                        How far your applications progress.
                    </p>

                    <Funnel funnel={funnel} />
                </div>

                <div className="analytics-card">
                    <h3>Performance insights</h3>

                    <p className="analytics-description">
                        Key numbers from your real data.
                    </p>

                    <Insights funnel={funnel} insights={insights} />
                </div>
            </div>
        </section>
    );
}
