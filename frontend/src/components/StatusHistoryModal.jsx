import { useEffect, useState } from "react";

import Modal from "./Modal";
import { getApplicationHistory } from "../services/applicationService";

function formatDateTime(value) {
    if (!value) return "—";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "—";

    return date.toLocaleString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
    });
}

function formatDateOnly(value) {
    if (!value) return "—";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "—";

    return date.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
    });
}

function StatusChip({ status }) {
    return (
        <span
            className={`history-chip status-${String(status).toLowerCase()}`}
        >
            {status}
        </span>
    );
}

export default function StatusHistoryModal({ application, onClose }) {
    const [entries, setEntries] = useState([]);
    const [state, setState] = useState("loading");
    const [errorMessage, setErrorMessage] = useState("");
    const [reloadCount, setReloadCount] = useState(0);

    useEffect(() => {
        let ignore = false;

        async function loadHistory() {
            try {
                const data = await getApplicationHistory(application.id);

                if (ignore) return;

                setEntries(data);
                setState("ready");
            } catch (error) {
                if (ignore) return;

                console.error("Could not load status history:", error);
                setErrorMessage(
                    error.message || "Could not load the status history."
                );
                setState("error");
            }
        }

        loadHistory();

        return () => {
            ignore = true;
        };
    }, [application.id, reloadCount]);

    const retry = () => {
        setState("loading");
        setReloadCount((count) => count + 1);
    };

    return (
        <Modal onClose={onClose} titleId="status-history-title">
            <div className="modal-header">
                <div>
                    <h2 id="status-history-title">Status history</h2>
                    <p>
                        {application.company} · {application.role}
                    </p>
                </div>

                <button
                    type="button"
                    className="modal-close"
                    onClick={onClose}
                    aria-label="Close status history"
                >
                    ×
                </button>
            </div>

            <div className="history-body">
                {state === "loading" && (
                    <p className="history-message">Loading history...</p>
                )}

                {state === "error" && (
                    <div className="history-message">
                        <p className="error-message" role="alert">
                            {errorMessage}
                        </p>

                        <button
                            type="button"
                            className="secondary-button"
                            onClick={retry}
                        >
                            Try again
                        </button>
                    </div>
                )}

                {state === "ready" && entries.length === 0 && (
                    <p className="history-message">
                        No status history has been recorded for this
                        application yet.
                    </p>
                )}

                {state === "ready" && entries.length > 0 && (
                    <ol className="history-timeline">
                        {entries.map((entry) => {
                            const isBackfilled =
                                entry.source === "BACKFILLED";

                            return (
                                <li
                                    key={entry.id}
                                    className="history-item"
                                >
                                    <span
                                        className="history-dot"
                                        aria-hidden="true"
                                    />

                                    <div className="history-content">
                                        <div className="history-title">
                                            {entry.fromStatus ? (
                                                <>
                                                    <StatusChip
                                                        status={
                                                            entry.fromStatus
                                                        }
                                                    />
                                                    <span aria-label="changed to">
                                                        →
                                                    </span>
                                                    <StatusChip
                                                        status={entry.toStatus}
                                                    />
                                                </>
                                            ) : (
                                                <>
                                                    <span>
                                                        {isBackfilled
                                                            ? "Status when tracking began:"
                                                            : "Added as"}
                                                    </span>
                                                    <StatusChip
                                                        status={entry.toStatus}
                                                    />
                                                </>
                                            )}
                                        </div>

                                        <div className="history-date">
                                            {isBackfilled
                                                ? `Around ${formatDateOnly(
                                                    entry.changedAt
                                                )}`
                                                : formatDateTime(
                                                    entry.changedAt
                                                )}
                                        </div>

                                        {isBackfilled && (
                                            <div className="history-note">
                                                This application was added
                                                before history tracking, so
                                                earlier changes were not
                                                recorded.
                                            </div>
                                        )}
                                    </div>
                                </li>
                            );
                        })}
                    </ol>
                )}
            </div>

            <div className="modal-actions">
                <button
                    type="button"
                    className="secondary-button"
                    onClick={onClose}
                >
                    Close
                </button>
            </div>
        </Modal>
    );
}
