import { useCallback, useEffect, useState } from "react";

import App from "./App";
import AuthScreen from "./components/AuthScreen";

import { clearSession, getSession } from "./services/session";
import { logout } from "./services/authService";
import { setUnauthorizedHandler } from "./services/apiClient";

// Shows the login screen until there is a session, then the app.
export default function Root() {
    const [session, setSession] = useState(() => getSession());
    const [notice, setNotice] = useState("");

    const handleLogout = useCallback(() => {
        // Ends the session on this device and on the server.
        logout();
        setNotice("");
        setSession(null);
    }, []);

    // The server said our token is no longer valid.
    useEffect(() => {
        setUnauthorizedHandler((failedToken) => {
            const current = getSession();

            // A late answer to an old request must not log out a newer login.
            if (current && current.token !== failedToken) {
                return;
            }

            clearSession();
            setNotice("Your session has ended. Please log in again.");
            setSession(null);
        });

        return () => setUnauthorizedHandler(null);
    }, []);

    function handleAuthenticated(newSession) {
        setNotice("");
        setSession(newSession);
    }

    if (!session) {
        return (
            <AuthScreen
                notice={notice}
                onAuthenticated={handleAuthenticated}
            />
        );
    }

    // The key restarts the app for every login, so one person's data is never
    // left on screen for the next.
    return (
        <App
            key={session.token}
            userEmail={session.email}
            onLogout={handleLogout}
        />
    );
}
