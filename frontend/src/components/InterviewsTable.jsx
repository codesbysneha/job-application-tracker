
import { useMemo, useState } from "react";

import {
    INTERVIEW_ROUNDS,
    INTERVIEW_MODES,
    INTERVIEW_STATUSES,
    getLabel,
} from "../data/constants";

const PAGE_SIZE = 10;

function formatInterviewDate(dateTime) {
    if (!dateTime) return "—";

    const date = new Date(dateTime);

    if (Number.isNaN(date.getTime())) return "—";

    return date.toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
    });
}

function getTimestamp(interview) {
    const timestamp = new Date(interview.scheduledAt).getTime();
    return Number.isFinite(timestamp) ? timestamp : null;
}

function getSortGroup(interview, now) {
    const timestamp = getTimestamp(interview);
    const status = interview.status || "SCHEDULED";

    if (
        (status === "SCHEDULED" || status === "POSTPONED") &&
        timestamp !== null &&
        timestamp >= now
    ) {
        return 0;
    }

    if (status === "SCHEDULED" || status === "POSTPONED") {
        return 1;
    }

    if (["COMPLETED", "MISSED", "CANCELLED"].includes(status)) {
        return 2;
    }

    return 3;
}

function isPastScheduledInterview(interview) {
    const timestamp = getTimestamp(interview);

    return (
        (interview.status || "SCHEDULED") === "SCHEDULED" &&
        timestamp !== null &&
        timestamp < Date.now()
    );
}

function sortInterviews(interviews) {
    const now = Date.now();

    return [...interviews].sort((first, second) => {
        const firstGroup = getSortGroup(first, now);
        const secondGroup = getSortGroup(second, now);

        if (firstGroup !== secondGroup) {
            return firstGroup - secondGroup;
        }

        const firstTime = getTimestamp(first);
        const secondTime = getTimestamp(second);

        if (firstTime === null && secondTime === null) return 0;
        if (firstTime === null) return 1;
        if (secondTime === null) return -1;

        // Future active interviews: nearest first.
        if (firstGroup === 0) return firstTime - secondTime;

        // Past active and terminal interviews: most recent first.
        return secondTime - firstTime;
    });
}

const EMPTY_FILTERS = {
    search: "",
    mode: "All",
    status: "All",
    round: "All",
    startDate: "",
    endDate: "",
};

export default function InterviewsTable({
                                            interviews,
                                            onAddInterview,
                                            onEdit,
                                            onDelete,
                                            onStatusChange,
                                            updatingInterviewStatusId = null,
                                            canAddInterview = true,
                                        }) {
    const [filters, setFilters] = useState(EMPTY_FILTERS);
    const [currentPage, setCurrentPage] = useState(1);

    const filteredInterviews = useMemo(() => {
        const search = filters.search.trim().toLowerCase();

        return interviews.filter((interview) => {
            const roundLabel = getLabel(
                INTERVIEW_ROUNDS,
                interview.round
            );

            const companyName = interview.companyName || "";

            // Search supports company name and interview round.
            const matchesSearch =
                !search ||
                companyName.toLowerCase().includes(search) ||
                roundLabel.toLowerCase().includes(search);

            const matchesMode =
                filters.mode === "All" ||
                interview.mode === filters.mode;

            const matchesStatus =
                filters.status === "All" ||
                (interview.status || "SCHEDULED") === filters.status;

            const matchesRound =
                filters.round === "All" ||
                interview.round === filters.round;

            const interviewDate = interview.scheduledAt
                ? interview.scheduledAt.slice(0, 10)
                : "";

            const matchesStartDate =
                !filters.startDate ||
                (interviewDate && interviewDate >= filters.startDate);

            const matchesEndDate =
                !filters.endDate ||
                (interviewDate && interviewDate <= filters.endDate);

            return (
                matchesSearch &&
                matchesMode &&
                matchesStatus &&
                matchesRound &&
                matchesStartDate &&
                matchesEndDate
            );
        });
    }, [interviews, filters]);

    const sortedInterviews = useMemo(
        () => sortInterviews(filteredInterviews),
        [filteredInterviews]
    );

    // Calculate pagination after filtering and sorting.
    const totalInterviews = sortedInterviews.length;

    const totalPages = Math.max(
        1,
        Math.ceil(totalInterviews / PAGE_SIZE)
    );

    // Keep the displayed page valid if interviews are deleted
    // or the result count decreases.
    const safeCurrentPage = Math.min(currentPage, totalPages);

    const startIndex = (safeCurrentPage - 1) * PAGE_SIZE;

    const paginatedInterviews = sortedInterviews.slice(
        startIndex,
        startIndex + PAGE_SIZE
    );

    const showingFrom =
        totalInterviews === 0 ? 0 : startIndex + 1;

    const showingTo = Math.min(
        startIndex + PAGE_SIZE,
        totalInterviews
    );

    const hasActiveFilters = Object.entries(filters).some(
        ([key, value]) => value !== EMPTY_FILTERS[key]
    );

    // Reset pagination whenever a filter or search changes.
    const updateFilter = (key, value) => {
        setCurrentPage(1);

        setFilters((current) => ({
            ...current,
            [key]: value,
        }));
    };

    const clearFilters = () => {
        setCurrentPage(1);
        setFilters({ ...EMPTY_FILTERS });
    };

    const handleStatusChange = (interview, event) => {
        const nextStatus = event.target.value;

        if (
            nextStatus &&
            nextStatus !== (interview.status || "SCHEDULED")
        ) {
            onStatusChange?.(interview, nextStatus);
        }
    };

    return (
        <section className="applications-card" id="interviews-section">
            <div className="applications-heading">
                <div>
                    <h2>Interviews</h2>
                    <p>
                        Keep track of scheduled, postponed and past interviews.
                    </p>
                </div>

                <button
                    className="primary-button"
                    type="button"
                    onClick={onAddInterview}
                    disabled={!canAddInterview}
                    title={
                        canAddInterview
                            ? "Schedule an interview"
                            : "No eligible applications are available"
                    }
                >
                    <span aria-hidden="true">＋</span> Add Interview
                </button>
            </div>

            <div
                className="interview-filters"
                aria-label="Search and filter interviews"
            >
                <div className="interview-filter-row">
                    <input
                        className="search-input interview-search"
                        type="search"
                        placeholder="Search by company name or round..."
                        value={filters.search}
                        onChange={(event) =>
                            updateFilter("search", event.target.value)
                        }
                        aria-label="Search interviews by company name or round"
                    />

                    <select
                        className="toolbar-select"
                        value={filters.mode}
                        onChange={(event) =>
                            updateFilter("mode", event.target.value)
                        }
                        aria-label="Filter by interview mode"
                    >
                        <option value="All">All modes</option>

                        {INTERVIEW_MODES.map((mode) => (
                            <option key={mode.value} value={mode.value}>
                                {mode.label}
                            </option>
                        ))}
                    </select>

                    <select
                        className="toolbar-select"
                        value={filters.status}
                        onChange={(event) =>
                            updateFilter("status", event.target.value)
                        }
                        aria-label="Filter by interview status"
                    >
                        <option value="All">All statuses</option>

                        {INTERVIEW_STATUSES.map((status) => (
                            <option key={status.value} value={status.value}>
                                {status.label}
                            </option>
                        ))}
                    </select>

                    <select
                        className="toolbar-select"
                        value={filters.round}
                        onChange={(event) =>
                            updateFilter("round", event.target.value)
                        }
                        aria-label="Filter by interview round"
                    >
                        <option value="All">All rounds</option>

                        {INTERVIEW_ROUNDS.map((round) => (
                            <option key={round.value} value={round.value}>
                                {round.label}
                            </option>
                        ))}
                    </select>
                </div>

                <div className="interview-filter-row interview-date-filters">
                    <label className="interview-date-field">
                        <span>From</span>

                        <input
                            className="search-input"
                            type="date"
                            value={filters.startDate}
                            max={filters.endDate || undefined}
                            onChange={(event) =>
                                updateFilter("startDate", event.target.value)
                            }
                            aria-label="Filter interviews from date"
                        />
                    </label>

                    <label className="interview-date-field">
                        <span>To</span>

                        <input
                            className="search-input"
                            type="date"
                            value={filters.endDate}
                            min={filters.startDate || undefined}
                            onChange={(event) =>
                                updateFilter("endDate", event.target.value)
                            }
                            aria-label="Filter interviews to date"
                        />
                    </label>

                    <button
                        type="button"
                        className="secondary-button clear-interview-filters"
                        onClick={clearFilters}
                        disabled={!hasActiveFilters}
                    >
                        Clear filters
                    </button>
                </div>
            </div>

            <div className="table-wrapper interviews-table-wrapper">
                <table className="applications-table interviews-table">
                    <thead>
                    <tr>
                        <th>Company and role</th>
                        <th>Round</th>
                        <th>Date and time</th>
                        <th>Status</th>
                        <th>Mode</th>
                        <th>Notes</th>
                        <th>Actions</th>
                    </tr>
                    </thead>

                    <tbody>
                    {paginatedInterviews.length === 0 ? (
                        <tr>
                            <td colSpan="7" className="empty-state">
                                <div className="empty-icon">▤</div>

                                <strong>
                                    {interviews.length === 0
                                        ? "No interviews scheduled"
                                        : "No interviews match these filters"}
                                </strong>

                                <p>
                                    {interviews.length === 0
                                        ? "Add an interview to keep track of your interview rounds."
                                        : "Try changing your search or clearing some filters."}
                                </p>

                                {interviews.length > 0 && hasActiveFilters && (
                                    <button
                                        type="button"
                                        className="secondary-button"
                                        onClick={clearFilters}
                                    >
                                        Clear filters
                                    </button>
                                )}
                            </td>
                        </tr>
                    ) : (
                        paginatedInterviews.map((interview) => {
                            const status =
                                interview.status || "SCHEDULED";

                            const isPastScheduled =
                                isPastScheduledInterview(interview);

                            const isUpdating =
                                updatingInterviewStatusId === interview.id;

                            return (
                                <tr key={interview.id}>
                                    <td>
                                        <div className="company-cell">
                                            <strong>
                                                {interview.companyName}
                                            </strong>

                                            <span>
                                                    {interview.jobTitle}
                                                </span>
                                        </div>
                                    </td>

                                    <td data-label="Round">
                                        {getLabel(
                                            INTERVIEW_ROUNDS,
                                            interview.round
                                        )}
                                    </td>

                                    <td data-label="Date & time">
                                        {formatInterviewDate(
                                            interview.scheduledAt
                                        )}
                                    </td>

                                    <td data-label="Status">
                                        <div className="interview-status-cell">
                                            <select
                                                className={`interview-inline-status interview-badge ${status.toLowerCase()}`}
                                                value={status}
                                                onChange={(event) =>
                                                    handleStatusChange(
                                                        interview,
                                                        event
                                                    )
                                                }
                                                disabled={
                                                    isUpdating ||
                                                    updatingInterviewStatusId !== null
                                                }
                                                aria-label={`Change status for ${interview.companyName} interview`}
                                            >
                                                {INTERVIEW_STATUSES.map(
                                                    (option) => (
                                                        <option
                                                            key={option.value}
                                                            value={option.value}
                                                        >
                                                            {option.label}
                                                        </option>
                                                    )
                                                )}
                                            </select>

                                            {isUpdating && (
                                                <small className="interview-status-hint">
                                                    Saving...
                                                </small>
                                            )}

                                            {!isUpdating && isPastScheduled && (
                                                <small className="interview-status-hint">
                                                    Update status
                                                </small>
                                            )}
                                        </div>
                                    </td>

                                    <td data-label="Mode">
                                        {getLabel(
                                            INTERVIEW_MODES,
                                            interview.mode
                                        )}
                                    </td>

                                    <td className="interview-notes-cell" data-label="Notes">
                                        {interview.notes || "—"}
                                    </td>

                                    <td data-label="Actions">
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
                <span aria-live="polite">
                    Showing {showingFrom}–{showingTo} of {totalInterviews}{" "}
                    {totalInterviews === 1 ? "interview" : "interviews"}
                </span>

                {totalInterviews > 0 && (
                    <div className="pagination-controls">
                        <button
                            type="button"
                            className="secondary-button"
                            onClick={() =>
                                setCurrentPage((page) =>
                                    Math.max(1, Math.min(page, totalPages) - 1)
                                )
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
                                    Math.min(totalPages, Math.min(page, totalPages) + 1)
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
