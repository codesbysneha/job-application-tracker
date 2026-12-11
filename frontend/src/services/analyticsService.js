
import { request, handleResponse } from "./apiClient";

export async function getAnalytics() {
    const response = await request("/analytics");

    return handleResponse(response, "Loading analytics");
}
