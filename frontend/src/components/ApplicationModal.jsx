
import { useEffect, useRef } from "react";
import { STATUSES,getLocalDate } from "../data/constants";

export default function ApplicationModal({
                                             isOpen,
                                             isEditing,
                                             form,
                                             setForm,
                                             onClose,
                                             onSubmit,
                                             error,
                                             isSaving,
                                         }) {
    const firstInputRef = useRef(null);

    useEffect(() => {
        if (!isOpen) return;

        const previouslyFocused = document.activeElement;

        const handleKeyDown = (event) => {
            if (event.key === "Escape") {
                onClose();
            }
        };

        document.addEventListener("keydown", handleKeyDown);

        const focusTimer = window.setTimeout(() => {
            firstInputRef.current?.focus();
        }, 0);

        return () => {
            document.removeEventListener("keydown", handleKeyDown);
            window.clearTimeout(focusTimer);
            previouslyFocused?.focus?.();
        };
    }, [isOpen, onClose]);

    if (!isOpen) return null;

    const handleChange = (event) => {
        const { name, value } = event.target;

        setForm((previousForm) => ({
            ...previousForm,
            [name]: value,
        }));
    };

    const handleOverlayMouseDown = (event) => {
        if (event.target === event.currentTarget) {
            onClose();
        }
    };

    return (
        <div
            className="modal-backdrop"
            onMouseDown={handleOverlayMouseDown}
        >
            <div
                className="application-modal"
                role="dialog"
                aria-modal="true"
                aria-labelledby="modal-title"
            >
                <div className="modal-header">
                    <div>
                        <h2 id="modal-title">
                            {isEditing ? "Edit Application" : "Add New Application"}
                        </h2>

                        <p>
                            {isEditing
                                ? "Update your application details."
                                : "Add a new opportunity to your tracker."}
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
                        <div className="form-field">
                            <label htmlFor="company">Company name *</label>
                            <input
                                ref={firstInputRef}
                                id="company"
                                name="company"
                                value={form.company}
                                onChange={handleChange}
                                placeholder="e.g. Google"
                                required
                            />
                        </div>

                        <div className="form-field">
                            <label htmlFor="role">Job role *</label>
                            <input
                                id="role"
                                name="role"
                                value={form.role}
                                onChange={handleChange}
                                placeholder="e.g. Software Engineer"
                                required
                            />
                        </div>

                        <div className="form-field">
                            <label htmlFor="location">Location</label>
                            <input
                                id="location"
                                name="location"
                                value={form.location}
                                onChange={handleChange}
                                placeholder="e.g. Hyderabad"
                            />
                        </div>

                        <div className="form-field">
                            <label htmlFor="dateApplied">Date applied *</label>
                            <input
                                id="dateApplied"
                                name="dateApplied"
                                type="date"
                                value={form.dateApplied}
                                onChange={handleChange}
                                max={getLocalDate()}
                                required
                            />
                        </div>

                        <div className="form-field">
                            <label htmlFor="salary">Expected salary (₹/year)</label>
                            <input
                                id="salary"
                                name="salary"
                                type="number"
                                min="0"
                                step="1"
                                value={form.salary}
                                onChange={handleChange}
                                placeholder="e.g. 1200000"
                            />
                        </div>

                        <div className="form-field">
                            <label htmlFor="status">Application status</label>
                            <select
                                id="status"
                                name="status"
                                value={form.status}
                                onChange={handleChange}
                            >
                                {STATUSES.map((status) => (
                                    <option key={status} value={status}>
                                        {status}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div className="form-field full-width">
                            <label htmlFor="jobUrl">Job posting URL</label>
                            <input
                                id="jobUrl"
                                name="jobUrl"
                                type="url"
                                value={form.jobUrl}
                                onChange={handleChange}
                                placeholder="https://example.com/job"
                            />
                        </div>

                        <div className="form-field full-width">
                            <label htmlFor="notes">Notes</label>
                            <textarea
                                id="notes"
                                name="notes"
                                value={form.notes}
                                onChange={handleChange}
                                placeholder="Add interview dates, reminders or other notes..."
                                rows="3"
                            />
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
                            disabled={isSaving}
                        >
                            {isSaving
                                ? "Saving..."
                                : isEditing
                                    ? "Save Changes"
                                    : "Add Application"}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
}
