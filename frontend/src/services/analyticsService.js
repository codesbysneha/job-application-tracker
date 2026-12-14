
import { request, handleResponse } from "./apiClient";

// Applications by location, salary ranges and progress per location.
export async function getMarketAnalytics() {
    const response = await request("/analytics/market");

    return handleResponse(response, "Loading location and salary analytics");
}

export async function getAnalytics() {
    const response = await request("/analytics");

    return handleResponse(response, "Loading analytics");
}
