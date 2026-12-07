
import { useEffect, useRef } from "react";

export default function Modal({ children, onClose, titleId }) {
    const modalRef = useRef(null);

    useEffect(() => {
        const previouslyFocused = document.activeElement;

        const handleKeyDown = (event) => {
            if (event.key === "Escape") {
                onClose();
            }
        };

        document.addEventListener("keydown", handleKeyDown);

        const focusTimer = window.setTimeout(() => {
            modalRef.current?.querySelector(
                "input, select, textarea, button"
            )?.focus();
        }, 0);

        return () => {
            document.removeEventListener("keydown", handleKeyDown);
            window.clearTimeout(focusTimer);
            previouslyFocused?.focus?.();
        };
    }, [onClose]);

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
                ref={modalRef}
                className="application-modal"
                role="dialog"
                aria-modal="true"
                aria-labelledby={titleId}
            >
                {children}
            </div>
        </div>
    );
}
