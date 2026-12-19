
const STATUS_COLORS = {
    // Same family as the status tags in the tables: grey, amber, greens, brick.
    Applied: "#7a858c",
    Assessment: "#b07a12",
    Interview: "#4f9a7b",
    Offered: "#1d6b4f",
    Rejected: "#a8382f",
    Withdrawn: "#bcc3c8",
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
            width: totalApplications > 0 ? 100 : 0,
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

// ---------------------------------------------------------------
// Locations and salary
// ---------------------------------------------------------------

// Salaries are rupees per year. Lakh (L) and crore (Cr) are how they are
// normally written in India.
function formatSalary(value) {
    if (value == null) return "—";

    if (value >= 10_000_000) {
        return `₹${(value / 10_000_000).toFixed(2)} Cr`;
    }

    return `₹${(value / 100_000).toFixed(1)} L`;
}

function plural(count, word) {
    return `${count} ${word}${count === 1 ? "" : "s"}`;
}

function LocationsCard({ locations }) {
    if (locations.length === 0) {
        return (
            <p className="analytics-empty">
                Add a location to your applications to see where you apply.
            </p>
        );
    }

    const maxApplications = Math.max(
        ...locations.map((location) => location.applications),
        1
    );

    return (
        <>
            <div className="market-legend" aria-hidden="true">
                <span>
                    <i className="market-swatch light" /> Applications
                </span>
                <span>
                    <i className="market-swatch dark" /> Reached interview
                </span>
            </div>

            <ul className="market-list">
                {locations.map((location) => (
                    <li className="market-row" key={location.location}>
                        <div className="market-row-head">
                            <span className="market-name">
                                {location.location}
                            </span>

                            <span className="market-total">
                                {plural(location.applications, "application")}
                            </span>
                        </div>

                        <div className="market-bar">
                            <span
                                className="market-bar-total"
                                style={{
                                    width: `${percent(
                                        location.applications,
                                        maxApplications
                                    )}%`,
                                }}
                            />
                            <span
                                className="market-bar-progress"
                                style={{
                                    width: `${percent(
                                        location.reachedInterview,
                                        maxApplications
                                    )}%`,
                                }}
                            />
                        </div>

                        <div className="market-meta">
                            {plural(location.reachedInterview, "interview")}{" "}
                            ({location.interviewRate.toFixed(0)}%)
                            {" · "}
                            {plural(location.offers, "offer")}
                            {" · "}
                            Median salary {formatSalary(location.medianSalary)}
                        </div>
                    </li>
                ))}
            </ul>
        </>
    );
}

function SalaryRangesCard({ buckets, salary }) {
    if (salary.withSalary === 0) {
        return (
            <p className="analytics-empty">
                Add an expected salary to your applications to see salary
                ranges.
            </p>
        );
    }

    const maxCount = Math.max(...buckets.map((bucket) => bucket.count), 1);

    return (
        <>
            <ul className="market-list">
                {buckets.map((bucket) => (
                    <li className="market-row" key={bucket.label}>
                        <div className="market-row-head">
                            <span className="market-name">{bucket.label}</span>
                            <span className="market-total">
                                {plural(bucket.count, "application")}
                            </span>
                        </div>

                        <div className="market-bar">
                            <span
                                className="market-bar-progress"
                                style={{
                                    width: `${percent(bucket.count, maxCount)}%`,
                                }}
                            />
                        </div>
                    </li>
                ))}
            </ul>

            <div className="insights-grid market-summary">
                {[
                    ["Lowest", salary.min],
                    ["Median", salary.median],
                    ["Average", salary.average],
                    ["Highest", salary.max],
                ].map(([label, value]) => (
                    <div className="insight" key={label}>
                        <span className="insight-label">{label}</span>
                        <strong className="insight-value">
                            {formatSalary(value)}
                        </strong>
                    </div>
                ))}
            </div>

            <p className="analytics-note">
                Based on {plural(salary.withSalary, "application")} with a
                salary; {salary.withoutSalary} have none. Salaries are the
                expected salary you entered, per year.
            </p>
        </>
    );
}

function SalaryByLocationCard({ locations }) {
    const ranked = locations
        .filter((location) => location.medianSalary != null)
        .sort((a, b) => b.medianSalary - a.medianSalary);

    if (ranked.length === 0) {
        return (
            <p className="analytics-empty">
                Add a location and a salary to the same application to compare
                locations.
            </p>
        );
    }

    const maxSalary = Math.max(
        ...ranked.map((location) => location.medianSalary),
        1
    );

    return (
        <>
            <ul className="market-list">
                {ranked.map((location) => (
                    <li className="market-row" key={location.location}>
                        <div className="market-row-head">
                            <span className="market-name">
                                {location.location}
                            </span>

                            <span className="market-total">
                                {formatSalary(location.medianSalary)}
                            </span>
                        </div>

                        <div className="market-bar">
                            <span
                                className="market-bar-progress"
                                style={{
                                    width: `${percent(
                                        location.medianSalary,
                                        maxSalary
                                    )}%`,
                                }}
                            />
                        </div>

                        <div className="market-meta">
                            Median of {plural(location.withSalary, "salary")}
                            {location.withSalary < 3 &&
                                " · too few to compare reliably"}
                        </div>
                    </li>
                ))}
            </ul>

            <p className="analytics-note">
                Medians need several applications per location to mean much.
            </p>
        </>
    );
}

function MarketSection({ market }) {
    if (!market) {
        return (
            <p className="analytics-empty">
                Location and salary analytics could not be loaded. Reload the
                page to try again.
            </p>
        );
    }

    const { locations, salaryBuckets, salary, applicationsWithoutLocation } =
        market;

    return (
        <>
            <h2 className="analytics-section-title">Locations and salary</h2>

            <div className="analytics-grid market-grid">
                <div className="analytics-card market-wide">
                    <h3>Applications by location</h3>

                    <p className="analytics-description">
                        Where you apply, and how far those applications get.
                        {applicationsWithoutLocation > 0 &&
                            ` ${plural(
                                applicationsWithoutLocation,
                                "application"
                            )} without a location ${
                                applicationsWithoutLocation === 1
                                    ? "is"
                                    : "are"
                            } not shown.`}
                    </p>

                    <LocationsCard locations={locations} />
                </div>

                <div className="analytics-card">
                    <h3>Salary ranges</h3>

                    <p className="analytics-description">
                        How many applications fall into each range, per year.
                    </p>

                    <SalaryRangesCard
                        buckets={salaryBuckets}
                        salary={salary}
                    />
                </div>

                <div className="analytics-card">
                    <h3>Salary by location</h3>

                    <p className="analytics-description">
                        Median salary of the applications in each location.
                    </p>

                    <SalaryByLocationCard locations={locations} />
                </div>
            </div>
        </>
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
        market = null,
    } = data;

    if (!funnel || !insights) {
        return <p>No analytics data available.</p>;
    }

    // With no applications every chart would be empty, so show one clear
    // message instead of four empty cards.
    if (funnel.totalApplications === 0) {
        return (
            <section className="analytics-page">
                <div className="analytics-empty-state">
                    <h3>No data to chart yet</h3>

                    <p>
                        Analytics appear once you have added applications.
                        Add your first one on the Applications page, and the
                        weekly activity, status split, funnel and location and
                        salary breakdown will fill in.
                    </p>
                </div>
            </section>
        );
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

            <MarketSection market={market} />
        </section>
    );
}
