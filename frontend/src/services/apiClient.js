
import { getSession, getToken, setSession } from "./session";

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

// Called when the session is really over (the refresh token was rejected
// too), so the app can send the person back to the login screen.
let unauthorizedHandler = null;

export function setUnauthorizedHandler(handler) {
    unauthorizedHandler = handler;
}

// These calls are made without a token, and a 401 from them never means
// "your session ended" (a wrong password, for example).
function isAuthEndpoint(endpoint) {
    return (
        endpoint === "/auth/login" ||
        endpoint === "/auth/register" ||
        endpoint === "/auth/refresh" ||
        endpoint === "/auth/logout"
    );
}

const CONNECTION_ERROR =
    "Could not connect to the server. Please check that the backend is running.";

async function send(endpoint, options, token) {
    const headers = { ...(options.headers || {}) };

    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }

    try {
        return await fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers,
        });
    } catch {
        throw new Error(CONNECTION_ERROR);
    }
}

// Several requests can fail at once when the access token expires. They share
// one refresh call instead of each using up the (single-use) refresh token.
let refreshInFlight = null;

// Resolves true when a newer access token is available, false when the
// session is over. It rejects when the server could not be reached or had a
// problem, because that should not log anyone out.
function renewSession(failedToken) {
    const current = getSession();

    if (!current) {
        return Promise.resolve(false);
    }

    // Another request or another tab already renewed it.
    if (current.token !== failedToken) {
        return Promise.resolve(true);
    }

    if (!current.refreshToken) {
        return Promise.resolve(false);
    }

    if (!refreshInFlight) {
        refreshInFlight = refreshWith(current.refreshToken).finally(() => {
            refreshInFlight = null;
        });
    }

    return refreshInFlight;
}

async function refreshWith(refreshToken) {
    const response = await send(
        "/auth/refresh",
        jsonRequest("POST", { refreshToken }),
        null
    );

    if (response.ok) {
        const data = await response.json();

        setSession({
            token: data.token,
            refreshToken: data.refreshToken,
            email: data.email,
        });

        return true;
    }

    if (response.status === 400 || response.status === 401) {
        // Another tab may have used this refresh token a moment ago and saved
        // the new tokens. If so, the session is still alive.
        const latest = getSession();

        return Boolean(
            latest &&
                latest.refreshToken &&
                latest.refreshToken !== refreshToken
        );
    }

    throw new Error("Could not renew your session. Please try again.");
}

export async function request(endpoint, options = {}) {
    if (isAuthEndpoint(endpoint)) {
        return send(endpoint, options, null);
    }

    const token = getToken();

    let response = await send(endpoint, options, token);

    if (response.status !== 401) {
        return response;
    }

    // The access token was rejected. Try once to renew it and repeat the call.
    const renewed = await renewSession(token);

    if (renewed) {
        const newToken = getToken();

        response = await send(endpoint, options, newToken);

        if (response.status === 401 && unauthorizedHandler) {
            unauthorizedHandler(newToken);
        }

        return response;
    }

    if (unauthorizedHandler) {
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
