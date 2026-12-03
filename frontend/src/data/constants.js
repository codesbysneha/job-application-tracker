export const STATUSES = [
    "Applied",
    "Assessment",
    "Interview",
    "Offered",
    "Rejected",
    "Withdrawn",
];

export function getLocalDate(daysAgo = 0) {
    const date = new Date();
    date.setDate(date.getDate() - daysAgo);

    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
}

export function getEmptyForm() {
    return {
        company: "",
        role: "",
        location: "",
        dateApplied: getLocalDate(),
        salary: "",
        status: "Applied",
        jobUrl: "",
        notes: "",
    };
}