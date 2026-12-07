
import {
    INTERVIEW_ROUNDS,
    INTERVIEW_MODES,
    getLabel,
} from "../data/constants";

function formatInterviewDate(dateTime) {
    if (!dateTime) return "—";

    return new Date(dateTime).toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
    });
}

function getInterviewStatus(dateTime) {
    if (!dateTime) return null;

    return new Date(dateTime).getTime() >= Date.now()
        ? "upcoming"
        : "completed";
}

export default function InterviewsTable({
                                            interviews,
                                            onAddInterview,
                                            onEdit,
                                            onDelete,
                                        }) {
    return (
        <section className="applications-card" id="interviews-section">
            <div className="applications-heading">
                <div>
                    <h2>Interviews</h2>
                    <p>
                        Keep track of your upcoming and completed interviews.
                    </p>
                </div>

                <button
                    className="primary-button"
                    type="button"
                    onClick={onAddInterview}
                >
                    <span aria-hidden="true">＋</span> Add Interview
                </button>
            </div>

            <div className="table-wrapper">
                <table className="applications-table">
                    <thead>
                    <tr>
                        <th>COMPANY / ROLE</th>
                        <th>ROUND</th>
                        <th>DATE & TIME</th>
                        <th>MODE</th>
                        <th>NOTES</th>
                        <th>ACTIONS</th>
                    </tr>
                    </thead>

                    <tbody>
                    {interviews.length === 0 ? (
                        <tr>
                            <td colSpan="6" className="empty-state">
                                <div className="empty-icon">▤</div>
                                <strong>No interviews scheduled</strong>
                                <p>
                                    Add an interview to keep track of your
                                    upcoming interview rounds.
                                </p>
                            </td>
                        </tr>
                    ) : (
                        interviews.map((interview) => {
                            const status = getInterviewStatus(
                                interview.scheduledAt
                            );

                            return (
                                <tr key={interview.id}>
                                    <td>
                                        <div className="company-cell">
                                            <strong>
                                                {interview.companyName}
                                            </strong>
                                            <span>{interview.jobTitle}</span>
                                        </div>
                                    </td>

                                    <td>
                                        {getLabel(
                                            INTERVIEW_ROUNDS,
                                            interview.round
                                        )}
                                    </td>

                                    <td>
                                        {formatInterviewDate(
                                            interview.scheduledAt
                                        )}

                                        {status && (
                                            <span
                                                className={`interview-badge ${status}`}
                                            >
                                                    {status === "upcoming"
                                                        ? "Upcoming"
                                                        : "Completed"}
                                                </span>
                                        )}
                                    </td>

                                    <td>
                                        {getLabel(
                                            INTERVIEW_MODES,
                                            interview.mode
                                        )}
                                    </td>

                                    <td>{interview.notes || "—"}</td>

                                    <td>
                                        <div className="action-buttons">
                                            <button
                                                type="button"
                                                className="edit-button"
                                                onClick={() =>
                                                    onEdit(interview)
                                                }
                                                aria-label={`Edit interview at ${interview.companyName}`}
                                            >
                                                Edit
                                            </button>

                                            <button
                                                type="button"
                                                className="delete-button"
                                                onClick={() =>
                                                    onDelete(interview.id)
                                                }
                                                aria-label={`Delete interview at ${interview.companyName}`}
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            );
                        })
                    )}
                    </tbody>
                </table>
            </div>

            <div className="table-footer">
                Showing {interviews.length} interview
                {interviews.length === 1 ? "" : "s"}
            </div>
        </section>
    );
}
