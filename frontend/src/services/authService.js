import { request, handleResponse, jsonRequest } from "./apiClient";
import { clearSession, getSession, setSession } from "./session";

async function authenticate(endpoint, action, email, password) {
    const response = await request(
        endpoint,
        jsonRequest("POST", { email, password })
    );

    const data = await handleResponse(response, action);

    const session = {
        token: data.token,
        refreshToken: data.refreshToken,
        email: data.email,
    };

    setSession(session);

    return session;
}

// Creates an account and logs in with it.
export function register(email, password) {
    return authenticate("/auth/register", "Creating your account", email, password);
}

export function login(email, password) {
    return authenticate("/auth/login", "Logging in", email, password);
}

// Logs out on this device right away, then tells the server so the refresh
// token cannot be used again. If the server cannot be reached, the person
// is still logged out here.
export async function logout() {
    const session = getSession();

    clearSession();

    if (!session || !session.refreshToken) {
        return;
    }

    try {
        await request(
            "/auth/logout",
            jsonRequest("POST", { refreshToken: session.refreshToken })
        );
    } catch {
        // Nothing more to do: this device no longer has the tokens.
    }
}
