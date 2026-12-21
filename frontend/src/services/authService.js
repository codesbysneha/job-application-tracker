import { request, handleResponse, jsonRequest } from "./apiClient";
import { setSession } from "./session";

async function authenticate(endpoint, action, email, password) {
    const response = await request(
        endpoint,
        jsonRequest("POST", { email, password })
    );

    const data = await handleResponse(response, action);

    const session = { token: data.token, email: data.email };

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
