import { useState } from "react";

import { login, register } from "../services/authService";

import "../auth.css";

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const MIN_PASSWORD_LENGTH = 12;
const MAX_PASSWORD_BYTES = 72;

// The server prefixes field errors with the field name ("password: ...").
function cleanMessage(message) {
    return (message || "Something went wrong. Please try again.").replace(
        /^(email|password): /i,
        ""
    );
}

export default function AuthScreen({ notice, onAuthenticated }) {
    const [mode, setMode] = useState("login");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [showPassword, setShowPassword] = useState(false);
    const [error, setError] = useState("");
    const [isSubmitting, setIsSubmitting] = useState(false);

    const isRegister = mode === "register";

    function switchMode(nextMode) {
        setMode(nextMode);
        setPassword("");
        setShowPassword(false);
        setError("");
    }

    function validate() {
        if (!EMAIL_PATTERN.test(email.trim())) {
            return "Enter a valid email address.";
        }

        if (!isRegister) {
            return password ? "" : "Enter your password.";
        }

        if (password.length < MIN_PASSWORD_LENGTH) {
            return `Password must be at least ${MIN_PASSWORD_LENGTH} characters.`;
        }

        if (new TextEncoder().encode(password).length > MAX_PASSWORD_BYTES) {
            return "Password is too long. Use at most 72 characters.";
        }

        return "";
    }

    async function handleSubmit(event) {
        event.preventDefault();

        if (isSubmitting) {
            return;
        }

        const problem = validate();

        if (problem) {
            setError(problem);
            return;
        }

        setIsSubmitting(true);
        setError("");

        try {
            const action = isRegister ? register : login;
            const session = await action(email.trim(), password);

            // The app takes over from here, so this screen goes away.
            onAuthenticated(session);
        } catch (requestError) {
            setError(cleanMessage(requestError.message));
            setIsSubmitting(false);
        }
    }

    return (
        <main className="auth-shell">
            <div className="auth-card">
                <div className="auth-brand">
                    <div className="auth-logo">J</div>
                    <span>JobTrack</span>
                </div>

                <h1>{isRegister ? "Create your account" : "Log in"}</h1>

                {isRegister && (
                    <p className="auth-lead">
                        Your applications, interviews and notes stay private to
                        your account.
                    </p>
                )}

                {notice && !isRegister && (
                    <p className="auth-notice" role="status">
                        {notice}
                    </p>
                )}

                <form onSubmit={handleSubmit} noValidate>
                    <label className="auth-field">
                        <span>Email</span>
                        <input
                            type="email"
                            name="email"
                            value={email}
                            onChange={(event) => setEmail(event.target.value)}
                            autoComplete="email"
                            autoFocus
                            required
                        />
                    </label>

                    <label className="auth-field">
                        <span>Password</span>
                        <div className="auth-password">
                            <input
                                type={showPassword ? "text" : "password"}
                                name="password"
                                value={password}
                                onChange={(event) =>
                                    setPassword(event.target.value)
                                }
                                autoComplete={
                                    isRegister
                                        ? "new-password"
                                        : "current-password"
                                }
                                required
                            />
                            <button
                                type="button"
                                className="auth-toggle"
                                onClick={() =>
                                    setShowPassword((previous) => !previous)
                                }
                                aria-pressed={showPassword}
                            >
                                {showPassword ? "Hide" : "Show"}
                            </button>
                        </div>

                        {isRegister && (
                            <small>At least {MIN_PASSWORD_LENGTH} characters.</small>
                        )}
                    </label>

                    {error && (
                        <p className="auth-error" role="alert">
                            {error}
                        </p>
                    )}

                    <button
                        type="submit"
                        className="auth-submit"
                        disabled={isSubmitting}
                    >
                        {isSubmitting
                            ? isRegister
                                ? "Creating account..."
                                : "Logging in..."
                            : isRegister
                              ? "Create account"
                              : "Log in"}
                    </button>
                </form>

                <p className="auth-switch">
                    {isRegister ? "Already have an account?" : "New here?"}{" "}
                    <button
                        type="button"
                        onClick={() =>
                            switchMode(isRegister ? "login" : "register")
                        }
                    >
                        {isRegister ? "Log in" : "Create an account"}
                    </button>
                </p>
            </div>
        </main>
    );
}
