
export function formatSalary(salary) {
    if (salary === null || salary === undefined || salary === "") {
        return "Not specified";
    }

    const formatted = new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: "INR",
        maximumFractionDigits: 0,
    }).format(Number(salary));

    return `${formatted} / year`;
}

export function formatDate(dateString) {
    if (!dateString) {
        return "—";
    }

    // Parse date-only strings as local dates to avoid timezone shifts.
    const [year, month, day] = dateString.split("-").map(Number);
    const date = new Date(year, month - 1, day);

    return date.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric",
    });
}
