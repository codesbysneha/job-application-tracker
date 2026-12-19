import { useState } from "react";

import { STATUSES } from "../data/constants";
import { formatDate, formatSalary } from "../utils/formatters";

const PAGE_SIZE = 10;

const getSafeJobUrl = (value) => {
    if (!value || typeof value !== "string") return null;

    try {
        const url = new URL(value.trim());

        if (url.protocol !== "http:" && url.protocol !== "https:") {
            return null;
        }

        return url.href;
    } catch {
        return null;
    }
};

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
                                              onViewHistory,
                                          }) {
    const [currentPage, setCurrentPage] = useState(1);

    const totalApplications = applications.length;

    const totalPages = Math.max(
        1,
        Math.ceil(totalApplications / PAGE_SIZE)
    );

    const hasActiveFilters =
        searchTerm.trim() !== "" || statusFilter !== "All";

    const handleSearchChange = (value) => {
        setCurrentPage(1);
        setSearchTerm(value);
    };

    const handleStatusFilterChange = (value) => {
        setCurrentPage(1);
        setStatusFilter(value);
    };

    const handleClearFilters = () => {
        setCurrentPage(1);
        setSearchTerm("");
        setStatusFilter("All");
    };

    const safeCurrentPage = Math.min(currentPage, totalPages);

    // Pagination happens AFTER filtering and sorting in App.jsx.
    const startIndex = (safeCurrentPage - 1) * PAGE_SIZE;

    const paginatedApplications = applications.slice(
        startIndex,
        startIndex + PAGE_SIZE
    );

    const showingFrom =
        totalApplications === 0 ? 0 : startIndex + 1;

    const showingTo = Math.min(
        startIndex + PAGE_SIZE,
        totalApplications
    );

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
                    onChange={(event) =>
                        handleSearchChange(event.target.value)
                    }
                />

                <select
                    className="toolbar-select"
                    aria-label="Filter applications by status"
                    value={statusFilter}
                    onChange={(event) =>
                        handleStatusFilterChange(event.target.value)
                    }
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
                    onChange={(event) => {
                        setCurrentPage(1);
                        setSortBy(event.target.value);
                    }}
                >
                    <option value="date-desc">Newest first</option>
                    <option value="date-asc">Oldest first</option>
                    <option value="salary-desc">Salary: High to low</option>
                    <option value="salary-asc">Salary: Low to high</option>
                </select>

                {hasActiveFilters && (
                    <button
                        type="button"
                        className="secondary-button"
                        onClick={handleClearFilters}
                    >
                        Clear Filters
                    </button>
                )}
            </div>

            <div className="table-wrapper">
                <table className="applications-table">
                    <thead>
                    <tr>
                        <th>Company and role</th>
                        <th>Applied</th>
                        <th>Salary (₹ per year)</th>
                        <th>Job posting</th>
                        <th>Status</th>
                        <th>Actions</th>
                    </tr>
                    </thead>

                    <tbody>
                    {paginatedApplications.length === 0 ? (
                        <tr>
                            <td colSpan="6" className="empty-state">
                                <div className="empty-icon">▤</div>
                                <strong>
                                    {searchTerm.trim() !== "" || statusFilter !== "All"
                                        ? "No applications match these filters"
                                        : "No applications yet"}
                                </strong>
                                <p>
                                    {searchTerm.trim() !== "" || statusFilter !== "All"
                                        ? "Try a different search or clear the status filter."
                                        : "Use Add Application to log your first one."}
                                </p>
                            </td>
                        </tr>
                    ) : (
                        paginatedApplications.map((application) => {
                            const safeJobUrl = getSafeJobUrl(
                                application.jobUrl
                            );

                            return (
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

                                    <td data-label="Date applied">
                                        {formatDate(application.dateApplied)}
                                    </td>

                                    <td data-label="Expected salary">
                                        {formatSalary(application.salary)}
                                    </td>

                                    <td data-label="Job posting">
                                        {safeJobUrl ? (
                                            <a
                                                href={safeJobUrl}
                                                target="_blank"
                                                rel="noopener noreferrer"
                                                className="job-posting-link"
                                                aria-label={`View job posting for ${application.company}`}
                                            >
                                                View posting ↗
                                            </a>
                                        ) : (
                                            <span className="job-posting-unavailable">
                                                    —
                                                </span>
                                        )}
                                    </td>

                                    <td data-label="Status">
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

                                    <td data-label="Actions">
                                        <div className="action-buttons">
                                            <button
                                                type="button"
                                                className="history-button"
                                                onClick={() =>
                                                    onViewHistory(application)
                                                }
                                                aria-label={`View status history for ${application.company}`}
                                            >
                                                History
                                            </button>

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
                            );
                        })
                    )}
                    </tbody>
                </table>
            </div>

            <div className="table-footer">
                <span aria-live="polite">
                    {totalApplications === 0
                        ? "0 applications"
                        : `Showing ${showingFrom}–${showingTo} of ${totalApplications} ${
                            totalApplications === 1 ? "application" : "applications"
                        }`}
                </span>

                {totalApplications > 0 && (
                    <div className="pagination-controls">
                        <button
                            type="button"
                            className="secondary-button"
                            onClick={() =>
                                setCurrentPage((page) => Math.max(1, page - 1))
                            }
                            disabled={safeCurrentPage === 1}
                            aria-label="Go to previous page"
                        >
                            Previous
                        </button>

                        <span className="pagination-page">
                            Page {safeCurrentPage} of {totalPages}
                        </span>

                        <button
                            type="button"
                            className="secondary-button"
                            onClick={() =>
                                setCurrentPage((page) =>
                                    Math.min(totalPages, page + 1)
                                )
                            }
                            disabled={safeCurrentPage === totalPages}
                            aria-label="Go to next page"
                        >
                            Next
                        </button>
                    </div>
                )}
            </div>
        </section>
    );
}