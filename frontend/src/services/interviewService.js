
import {
    request,
    handleResponse,
    jsonRequest,
} from "./apiClient";

// GET all interviews
export async function getAllInterviews() {
    const response = await request("/interviews");

    const data = await handleResponse(
        response,
        "Fetching interviews"
    );

    if (!Array.isArray(data)) {
        throw new Error("Unexpected response from the backend.");
    }

    return data;
}

// POST create interview
export async function createInterview(interview) {
    const response = await request(
        "/interviews",
        jsonRequest("POST", interview)
    );

    return handleResponse(response, "Creating interview");
}

// PUT update interview
export async function updateInterview(id, interview) {
    const response = await request(
        `/interviews/${id}`,
        jsonRequest("PUT", interview)
    );

    return handleResponse(response, "Updating interview");
}

// DELETE interview
export async function deleteInterview(id) {
    const response = await request(
        `/interviews/${id}`,
        { method: "DELETE" }
    );

    await handleResponse(response, "Deleting interview");
}
