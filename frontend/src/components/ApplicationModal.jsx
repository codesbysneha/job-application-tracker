
import { STATUSES, JOB_TYPES, getLocalDate } from "../data/constants";
import Modal from "./Modal";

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
    if (!isOpen) return null;

    const handleChange = (event) => {
        const { name, value } = event.target;

        setForm((previousForm) => ({
            ...previousForm,
            [name]: value,
        }));
    };

    return (
        <Modal onClose={onClose} titleId="modal-title">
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
                            id="company"
                            name="company"
                            value={form.company}
                            onChange={handleChange}
                            placeholder="e.g. Google"
                            required
                            autoFocus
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
                        <label htmlFor="jobType">Job type</label>
                        <select
                            id="jobType"
                            name="jobType"
                            value={form.jobType}
                            onChange={handleChange}
                        >
                            <option value="">Not specified</option>
                            {JOB_TYPES.map((type) => (
                                <option key={type} value={type}>
                                    {type}
                                </option>
                            ))}
                        </select>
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

                    <div className="form-field">
                        <label htmlFor="followUpDate">Follow up on</label>
                        <input
                            id="followUpDate"
                            name="followUpDate"
                            type="date"
                            value={form.followUpDate}
                            onChange={handleChange}
                            min={form.dateApplied}
                        />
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
        </Modal>
    );
}
