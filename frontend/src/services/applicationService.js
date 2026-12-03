
const API_BASE_URL =
    import.meta.env.VITE_API_URL || "http://localhost:8080/api/applications";

// Wrap fetch so network failures show a clear message.
async function request(url, options) {
    try {
        return await fetch(url, options);
    } catch {
        throw new Error(
            "Could not connect to the server. Please check that the backend is running."
        );
    }
}

// Convert backend data into the frontend's format.
function mapApplication(application) {
    return {
        ...application,
        company: application.companyName,
        role: application.jobTitle,
        dateApplied: application.appliedDate,
    };
}

// Convert frontend data into the backend's format.
function mapToBackend(application) {
    return {
        companyName: application.company?.trim(),
        jobTitle: application.role?.trim(),
        location: application.location || "",
        jobType: application.jobType ?? null,
        appliedDate: application.dateApplied,
        salary:
            application.salary === "" ||
            application.salary === null ||
            application.salary === undefined
                ? null
                : Number(application.salary),
        status: application.status,
        jobUrl: application.jobUrl || "",
        notes: application.notes || "",
    };
}

// Handle API errors consistently.
async function handleResponse(response, action) {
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
                            !["timestamp", "status", "error", "path"].includes(key) &&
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

// GET all applications
export async function getAllApplications() {
    const response = await request(API_BASE_URL);

    const data = await handleResponse(response, "Fetching applications");

    if (!Array.isArray(data)) {
        throw new Error("Unexpected response from the backend.");
    }

    return data.map(mapApplication);
}

// POST create application
export async function createApplication(application) {
    const response = await request(API_BASE_URL, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify(mapToBackend(application)),
    });

    const data = await handleResponse(response, "Creating application");

    return mapApplication(data);
}

// PUT update application
export async function updateApplication(id, application) {
    const response = await request(`${API_BASE_URL}/${id}`, {
        method: "PUT",
        headers: {
            "Content-Type": "application/json",
        },
        body: JSON.stringify(mapToBackend(application)),
    });

    const data = await handleResponse(response, "Updating application");

    return data ? mapApplication(data) : null;
}

// DELETE application
export async function deleteApplication(id) {
    const response = await request(`${API_BASE_URL}/${id}`, {
        method: "DELETE",
    });

    await handleResponse(response, "Deleting application");
}

// Update status using the existing PUT endpoint.
export async function updateApplicationStatus(id, status, application) {
    const updatedApplication = {
        ...application,
        status,
    };

    return updateApplication(id, updatedApplication);
}
