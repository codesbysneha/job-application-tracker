import { getLocalDate } from "../data/constants";

// Applications that are still worth chasing.
const CLOSED_STATUSES = new Set(["Rejected", "Withdrawn"]);

function toLocalDate(dateString) {
    const [year, month, day] = dateString.split("-").map(Number);
    return new Date(year, month - 1, day);
}

function daysFromToday(dateString) {
    const today = toLocalDate(getLocalDate());
    const target = toLocalDate(dateString);

    return Math.round((target - today) / 86_400_000);
}

function describe(days) {
    if (days < -1) return `${-days} days overdue`;
    if (days === -1) return "1 day overdue";
    if (days === 0) return "Today";
    if (days === 1) return "Tomorrow";
    return `In ${days} days`;
}

// Overdue follow-ups and those due in the next 7 days, soonest first.
// Renders nothing when there is nothing to do.
export default function FollowUps({ applications, onDone, onOpen }) {
    const due = applications
        .filter(
            (application) =>
                application.followUpDate &&
                !CLOSED_STATUSES.has(application.status) &&
                daysFromToday(application.followUpDate) <= 7
        )
        .sort((a, b) => a.followUpDate.localeCompare(b.followUpDate));

    if (due.length === 0) {
        return null;
    }

    return (
        <section className="followups" aria-labelledby="followups-title">
            <h2 id="followups-title">Follow-ups</h2>

            <ul className="followups-list">
                {due.map((application) => {
                    const days = daysFromToday(application.followUpDate);

                    return (
                        <li className="followup-row" key={application.id}>
                            <div className="followup-main">
                                <strong>{application.company}</strong>
                                <span>{application.role}</span>
                            </div>

                            <span
                                className={
                                    days < 0
                                        ? "followup-when overdue"
                                        : "followup-when"
                                }
                            >
                                {describe(days)}
                            </span>

                            <div className="followup-actions">
                                <button
                                    type="button"
                                    className="edit-button"
                                    onClick={() => onOpen(application)}
                                >
                                    Open
                                </button>

                                <button
                                    type="button"
                                    className="edit-button"
                                    onClick={() => onDone(application)}
                                >
                                    Done
                                </button>
                            </div>
                        </li>
                    );
                })}
            </ul>
        </section>
    );
}
