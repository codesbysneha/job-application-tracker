// The logged-in session: { token, email }.
//
// It lives in localStorage so a refresh keeps you logged in. If the browser
// blocks storage, it still works for the current tab (kept in memory).

const STORAGE_KEY = "jobtrack.session";

let cached = null;
let loaded = false;

// Reads the expiry time (in ms) from the token, or null if it can't be read.
function tokenExpiry(token) {
    try {
        const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
        const padded = payload.padEnd(Math.ceil(payload.length / 4) * 4, "=");
        const data = JSON.parse(atob(padded));

        return typeof data.exp === "number" ? data.exp * 1000 : null;
    } catch {
        return null;
    }
}

function isUsable(session) {
    if (
        !session ||
        typeof session.token !== "string" ||
        typeof session.email !== "string"
    ) {
        return false;
    }

    const expiry = tokenExpiry(session.token);

    return expiry === null || expiry > Date.now();
}

function loadFromStorage() {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);

        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
}

export function getSession() {
    if (!loaded) {
        cached = loadFromStorage();
        loaded = true;
    }

    if (cached && !isUsable(cached)) {
        clearSession();
    }

    return cached;
}

export function getToken() {
    const session = getSession();

    return session ? session.token : null;
}

export function setSession(session) {
    cached = session;
    loaded = true;

    try {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    } catch {
        // Storage is blocked: the session lasts until the tab is closed.
    }
}

export function clearSession() {
    cached = null;
    loaded = true;

    try {
        localStorage.removeItem(STORAGE_KEY);
    } catch {
        // Nothing to clear.
    }
}
