
import {
    request,
    handleResponse,
    jsonRequest,
} from "./apiClient";

// Convert backend data into the frontend's format.
function mapApplication(application) {
    return {
        ...application,
        company: application.companyName,
        role: application.jobTitle,
        dateApplied: application.appliedDate,
        followUpDate: application.followUpDate || "",
    };
}

// Convert frontend data into the backend's format.
function mapToBackend(application) {
    return {
        companyName: application.company?.trim(),
        jobTitle: application.role?.trim(),
        location: application.location || "",
        jobType: application.jobType || null,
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
        followUpDate: application.followUpDate || null,
    };
}

// GET all applications
export async function getAllApplications() {
    const response = await request("/applications");

    const data = await handleResponse(
        response,
        "Fetching applications"
    );

    if (!Array.isArray(data)) {
        throw new Error("Unexpected response from the backend.");
    }

    return data.map(mapApplication);
}

// POST create application
export async function createApplication(application) {
    const response = await request(
        "/applications",
        jsonRequest("POST", mapToBackend(application))
    );

    const data = await handleResponse(
        response,
        "Creating application"
    );

    return mapApplication(data);
}

// PUT update application
export async function updateApplication(id, application) {
    const response = await request(
        `/applications/${id}`,
        jsonRequest("PUT", mapToBackend(application))
    );

    const data = await handleResponse(
        response,
        "Updating application"
    );

    return data ? mapApplication(data) : null;
}

// DELETE application
export async function deleteApplication(id) {
    const response = await request(
        `/applications/${id}`,
        { method: "DELETE" }
    );

    await handleResponse(response, "Deleting application");
}

// GET the status timeline of one application (oldest first)
export async function getApplicationHistory(id) {
    const response = await request(`/applications/${id}/history`);

    const data = await handleResponse(
        response,
        "Fetching status history"
    );

    if (!Array.isArray(data)) {
        throw new Error("Unexpected response from the backend.");
    }

    return data;
}

// Update status using the existing PUT endpoint.
export async function updateApplicationStatus(id, status, application) {
    const updatedApplication = {
        ...application,
        status,
    };

    return updateApplication(id, updatedApplication);
}
