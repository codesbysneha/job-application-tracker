
import { useState } from "react";
import {
    INTERVIEW_ROUNDS,
    INTERVIEW_MODES,
    INTERVIEW_STATUSES,
} from "../data/constants";
import Modal from "./Modal";

export default function InterviewModal({
                                           isOpen,
                                           isEditing,
                                           form,
                                           setForm,
                                           applications,
                                           onClose,
                                           onSubmit,
                                           error,
                                           isSaving,
                                       }) {
    const [isApplicationDropdownOpen, setIsApplicationDropdownOpen] =
        useState(false);
    const [applicationSearch, setApplicationSearch] = useState("");

    if (!isOpen) return null;

    const formatLocalDate = (date) => {
        const year = date.getFullYear();
        const month = String(date.getMonth() + 1).padStart(2, "0");
        const day = String(date.getDate()).padStart(2, "0");

        return `${year}-${month}-${day}`;
    };

    const today = new Date();

    const earliestDate = new Date(today);
    earliestDate.setFullYear(earliestDate.getFullYear() - 1);

    const latestDate = new Date(today);
    latestDate.setFullYear(latestDate.getFullYear() + 5);

    const minDateTime = `${formatLocalDate(earliestDate)}T00:00`;
    const maxDateTime = `${formatLocalDate(latestDate)}T23:59`;

    const handleChange = (event) => {
        const { name, value } = event.target;

        setForm((previousForm) => ({
            ...previousForm,
            [name]: value,
        }));
    };

    const selectedApplication = applications.find(
        (application) =>
            Number(application.id) === Number(form.applicationId)
    );

    const filteredApplications = applications.filter((application) => {
        const searchTerm = applicationSearch.trim().toLowerCase();

        if (!searchTerm) return true;

        return (
            (application.company || "").toLowerCase().includes(searchTerm) ||
            (application.role || "").toLowerCase().includes(searchTerm)
        );
    });

    const handleApplicationSelect = (application) => {
        setForm((previousForm) => ({
            ...previousForm,
            applicationId: String(application.id),
        }));

        setApplicationSearch("");
        setIsApplicationDropdownOpen(false);
    };

    return (
        <Modal onClose={onClose} titleId="interview-modal-title">
            <div className="modal-header">
                <div>
                    <h2 id="interview-modal-title">
                        {isEditing ? "Edit Interview" : "Schedule Interview"}
                    </h2>

                    <p>
                        {isEditing
                            ? "Update your interview details."
                            : "Add an interview to one of your applications."}
                    </p>
                </div>

                <button
                    type="button"
                    className="modal-close"
                    onClick={onClose}
                    aria-label="Close modal"
                >
                    ×
                </button>
            </div>

            <form onSubmit={onSubmit}>
                <div className="form-grid">
                    <div className="form-field full-width">
                        <label htmlFor="applicationSearch">
                            Application *
                        </label>

                        <div className="application-dropdown">
                            <button
                                type="button"
                                className="application-dropdown-trigger"
                                onClick={() => {
                                    setIsApplicationDropdownOpen(
                                        (previous) => !previous
                                    );
                                    setApplicationSearch("");
                                }}
                                aria-expanded={isApplicationDropdownOpen}
                                aria-haspopup="listbox"
                            >
                                <span>
                                    {selectedApplication
                                        ? `${selectedApplication.company} - ${selectedApplication.role}`
                                        : "Select an application"}
                                </span>

                                <span aria-hidden="true">
                                    {isApplicationDropdownOpen ? "▲" : "▼"}
                                </span>
                            </button>

                            {isApplicationDropdownOpen && (
                                <div className="application-dropdown-menu">
                                    <input
                                        id="applicationSearch"
                                        type="text"
                                        className="application-search-input"
                                        placeholder="Search company or job title..."
                                        value={applicationSearch}
                                        onChange={(event) =>
                                            setApplicationSearch(
                                                event.target.value
                                            )
                                        }
                                        autoComplete="off"
                                        aria-label="Search applications by company or job title"
                                    />

                                    <div
                                        className="application-dropdown-options"
                                        role="listbox"
                                        aria-label="Available applications"
                                    >
                                        {filteredApplications.length > 0 ? (
                                            filteredApplications.map(
                                                (application) => (
                                                    <button
                                                        key={application.id}
                                                        type="button"
                                                        className={`application-dropdown-option ${
                                                            Number(
                                                                form.applicationId
                                                            ) ===
                                                            Number(
                                                                application.id
                                                            )
                                                                ? "selected"
                                                                : ""
                                                        }`}
                                                        onClick={() =>
                                                            handleApplicationSelect(
                                                                application
                                                            )
                                                        }
                                                        role="option"
                                                        aria-selected={
                                                            Number(
                                                                form.applicationId
                                                            ) ===
                                                            Number(
                                                                application.id
                                                            )
                                                        }
                                                    >
                                                        <span>
                                                            {application.company}
                                                        </span>
                                                        <small>
                                                            {application.role}
                                                        </small>
                                                    </button>
                                                )
                                            )
                                        ) : (
                                            <p className="application-dropdown-empty">
                                                No matching applications found.
                                            </p>
                                        )}
                                    </div>
                                </div>
                            )}
                        </div>

                        {!isEditing && applications.length === 0 && (
                            <small>
                                No eligible applications are available. An
                                application must be Applied, Assessment, or
                                Interview to schedule an interview.
                            </small>
                        )}
                    </div>

                    <div className="form-field">
                        <label htmlFor="round">Interview round *</label>

                        <select
                            id="round"
                            name="round"
                            value={form.round}
                            onChange={handleChange}
                            required
                        >
                            <option value="">Select round</option>

                            {INTERVIEW_ROUNDS.map((round) => (
                                <option key={round.value} value={round.value}>
                                    {round.label}
                                </option>
                            ))}
                        </select>
                    </div>

                    <div className="form-field">
                        <label htmlFor="mode">Interview mode *</label>

                        <select
                            id="mode"
                            name="mode"
                            value={form.mode}
                            onChange={handleChange}
                            required
                        >
                            <option value="">Select mode</option>

                            {INTERVIEW_MODES.map((mode) => (
                                <option key={mode.value} value={mode.value}>
                                    {mode.label}
                                </option>
                            ))}
                        </select>
                    </div>

                    <div className="form-field full-width">
                        <label htmlFor="scheduledAt">Date and time *</label>

                        <input
                            id="scheduledAt"
                            name="scheduledAt"
                            type="datetime-local"
                            value={form.scheduledAt}
                            onChange={handleChange}
                            min={minDateTime}
                            max={maxDateTime}
                            required
                        />
                    </div>

                    {isEditing && (
                        <div className="form-field full-width">
                            <label htmlFor="interviewStatus">
                                Interview status *
                            </label>

                            <select
                                id="interviewStatus"
                                name="status"
                                value={form.status || "SCHEDULED"}
                                onChange={handleChange}
                                required
                            >
                                {INTERVIEW_STATUSES.map((status) => (
                                    <option
                                        key={status.value}
                                        value={status.value}
                                    >
                                        {status.label}
                                    </option>
                                ))}
                            </select>

                            <small>
                                Update this manually. Passing the scheduled
                                date will not automatically change the
                                interview status.
                            </small>
                        </div>
                    )}

                    <div className="form-field full-width">
                        <label htmlFor="interviewNotes">Notes</label>

                        <textarea
                            id="interviewNotes"
                            name="notes"
                            value={form.notes}
                            onChange={handleChange}
                            placeholder="Add interview preparation notes or other details..."
                            rows="3"
                            maxLength={300}
                        />

                        <small>
                            {(form.notes || "").length}/300 characters
                        </small>
                    </div>
                </div>

                {error && (
                    <p className="error-message" role="alert">
                        {error}
                    </p>
                )}

                <div className="modal-actions">
                    <button
                        type="button"
                        className="secondary-button"
                        onClick={onClose}
                    >
                        Cancel
                    </button>

                    <button
                        type="submit"
                        className="primary-button"
                        disabled={
                            isSaving ||
                            (!isEditing && applications.length === 0) ||
                            !form.applicationId
                        }
                    >
                        {isSaving
                            ? "Saving..."
                            : isEditing
                                ? "Save Changes"
                                : "Schedule Interview"}
                    </button>
                </div>
            </form>
        </Modal>
    );
}
