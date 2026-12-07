
import {
    INTERVIEW_ROUNDS,
    INTERVIEW_MODES,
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
    if (!isOpen) return null;

    const handleChange = (event) => {
        const { name, value } = event.target;

        setForm((previousForm) => ({
            ...previousForm,
            [name]: value,
        }));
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
                        <label htmlFor="applicationId">Application *</label>

                        <select
                            id="applicationId"
                            name="applicationId"
                            value={form.applicationId}
                            onChange={handleChange}
                            required
                        >
                            <option value="">Select an application</option>

                            {applications.map((application) => (
                                <option
                                    key={application.id}
                                    value={application.id}
                                >
                                    {application.company} - {application.role}
                                </option>
                            ))}
                        </select>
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
                            required
                        />
                    </div>

                    <div className="form-field full-width">
                        <label htmlFor="interviewNotes">Notes</label>

                        <textarea
                            id="interviewNotes"
                            name="notes"
                            value={form.notes}
                            onChange={handleChange}
                            placeholder="Add interview preparation notes or other details..."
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
                                : "Schedule Interview"}
                    </button>
                </div>
            </form>
        </Modal>
    );
}
