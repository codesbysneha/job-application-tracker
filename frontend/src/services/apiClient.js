
import { getToken } from "./session";

export const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

export async function handleResponse(response, action = "Request") {
    if (!response.ok) {
        let message = `${action} failed (${response.status})`;

        try {
            const errorData = await response.json();

            if (typeof errorData.message === "string") {
                message = errorData.message;
            } else if (typeof errorData.detail === "string") {
                message = errorData.detail;
            } else if (
                errorData.errors &&
                typeof errorData.errors === "object"
            ) {
                message = Object.entries(errorData.errors)
                    .map(([field, error]) => `${field}: ${error}`)
                    .join(", ");
            } else {
                const fieldErrors = Object.entries(errorData)
                    .filter(
                        ([key, value]) =>
                            ![
                                "timestamp",
                                "status",
                                "error",
                                "path",
                            ].includes(key) &&
                            typeof value === "string"
                    )
                    .map(([field, error]) => `${field}: ${error}`);

                if (fieldErrors.length > 0) {
                    message = fieldErrors.join(", ");
                } else if (typeof errorData.error === "string") {
                    message = errorData.error;
                }
            }
        } catch {
            // Keep the default error message.
        }

        throw new Error(message);
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}

// Called when the server rejects our token (expired or invalid), so the app
// can send the person back to the login screen.
let unauthorizedHandler = null;

export function setUnauthorizedHandler(handler) {
    unauthorizedHandler = handler;
}

// Logging in and registering are the only calls made without a token. A 401
// there just means a wrong password, not an ended session.
function isAuthEndpoint(endpoint) {
    return endpoint === "/auth/login" || endpoint === "/auth/register";
}

export async function request(endpoint, options = {}) {
    const token = isAuthEndpoint(endpoint) ? null : getToken();

    const headers = { ...(options.headers || {}) };

    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }

    let response;

    try {
        response = await fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers,
        });
    } catch {
        throw new Error(
            "Could not connect to the server. Please check that the backend is running."
        );
    }

    if (
        response.status === 401 &&
        !isAuthEndpoint(endpoint) &&
        unauthorizedHandler
    ) {
        unauthorizedHandler(token);
    }

    return response;
}

export function jsonRequest(method, data) {
    return {
        method,
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify(data),
    };
}
