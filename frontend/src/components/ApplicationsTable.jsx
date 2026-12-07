
import { STATUSES } from "../data/constants";
import { formatDate, formatSalary } from "../utils/formatters";

export default function ApplicationsTable({
                                              applications,
                                              searchTerm,
                                              setSearchTerm,
                                              statusFilter,
                                              setStatusFilter,
                                              sortBy,
                                              setSortBy,
                                              onAddApplication,
                                              onStatusChange,
                                              onEdit,
                                              onDelete,
                                          }) {
    return (
        <section className="applications-card" id="applications-section">
            <div className="applications-heading">
                <div>
                    <h2>All Applications</h2>
                    <p>Keep track of your job search progress.</p>
                </div>

                <button
                    className="primary-button"
                    type="button"
                    onClick={onAddApplication}
                >
                    <span aria-hidden="true">＋</span> Add Application
                </button>
            </div>

            <div className="table-toolbar">
                <input
                    type="search"
                    className="search-input"
                    placeholder="Search company, role or location..."
                    aria-label="Search applications"
                    value={searchTerm}
                    onChange={(event) => setSearchTerm(event.target.value)}
                />

                <select
                    className="toolbar-select"
                    aria-label="Filter applications by status"
                    value={statusFilter}
                    onChange={(event) => setStatusFilter(event.target.value)}
                >
                    <option value="All">All statuses</option>

                    {STATUSES.map((status) => (
                        <option key={status} value={status}>
                            {status}
                        </option>
                    ))}
                </select>

                <select
                    className="toolbar-select"
                    aria-label="Sort applications"
                    value={sortBy}
                    onChange={(event) => setSortBy(event.target.value)}
                >
                    <option value="date-desc">Newest first</option>
                    <option value="date-asc">Oldest first</option>
                    <option value="salary-desc">Salary: High to low</option>
                    <option value="salary-asc">Salary: Low to high</option>
                </select>
            </div>

            <div className="table-wrapper">
                <table className="applications-table">
                    <thead>
                    <tr>
                        <th>COMPANY / ROLE</th>
                        <th>DATE APPLIED</th>
                        <th>EXPECTED SALARY (₹/YEAR)</th>
                        <th>STATUS</th>
                        <th>ACTIONS</th>
                    </tr>
                    </thead>

                    <tbody>
                    {applications.length === 0 ? (
                        <tr>
                            <td colSpan="5" className="empty-state">
                                <div className="empty-icon">▤</div>
                                <strong>No applications found</strong>
                                <p>
                                    Try changing your search or add a new application.
                                </p>
                            </td>
                        </tr>
                    ) : (
                        applications.map((application) => (
                            <tr key={application.id}>
                                <td>
                                    <div className="company-cell">
                                        <strong>{application.company}</strong>
                                        <span>
                                                {[
                                                    application.role,
                                                    application.jobType,
                                                    application.location,
                                                ]
                                                    .filter(Boolean)
                                                    .join(" · ")}
                                            </span>
                                    </div>
                                </td>

                                <td>{formatDate(application.dateApplied)}</td>

                                <td>{formatSalary(application.salary)}</td>

                                <td>
                                    <select
                                        className={`status-select status-${(
                                            application.status || "Applied"
                                        ).toLowerCase()}`}
                                        value={application.status || "Applied"}
                                        aria-label={`Change status for ${application.company}`}
                                        onChange={(event) =>
                                            onStatusChange(
                                                application.id,
                                                event.target.value
                                            )
                                        }
                                    >
                                        {STATUSES.map((status) => (
                                            <option key={status} value={status}>
                                                {status}
                                            </option>
                                        ))}
                                    </select>
                                </td>

                                <td>
                                    <div className="action-buttons">
                                        <button
                                            type="button"
                                            className="edit-button"
                                            onClick={() => onEdit(application)}
                                            aria-label={`Edit ${application.company} application`}
                                        >
                                            Edit
                                        </button>

                                        <button
                                            type="button"
                                            className="delete-button"
                                            onClick={() => onDelete(application.id)}
                                            aria-label={`Delete ${application.company} application`}
                                        >
                                            Delete
                                        </button>
                                    </div>
                                </td>
                            </tr>
                        ))
                    )}
                    </tbody>
                </table>
            </div>

            <div className="table-footer">
                Showing {applications.length} application
                {applications.length === 1 ? "" : "s"}
            </div>
        </section>
    );
}
