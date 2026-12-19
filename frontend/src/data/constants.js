
export const STATUSES = [
    "Applied",
    "Assessment",
    "Interview",
    "Offered",
    "Rejected",
    "Withdrawn",
];

export const JOB_TYPES = [
    "Full-time",
    "Part-time",
    "Internship",
    "Contract",
    "Freelance",
];

export const INTERVIEW_ROUNDS = [
    { value: "HR_SCREEN", label: "HR Screen" },
    { value: "TECHNICAL", label: "Technical" },
    { value: "MANAGERIAL", label: "Managerial" },
    { value: "HR", label: "HR" },
    { value: "FINAL", label: "Final" },
    { value: "OTHER", label: "Other" },
];

export const INTERVIEW_MODES = [
    { value: "ONLINE", label: "Online" },
    { value: "ONSITE", label: "Onsite" },
    { value: "PHONE", label: "Phone" },
];

export const INTERVIEW_STATUSES = [
    { value: "SCHEDULED", label: "Scheduled" },
    { value: "COMPLETED", label: "Completed" },
    { value: "POSTPONED", label: "Postponed" },
    { value: "MISSED", label: "Missed" },
    { value: "CANCELLED", label: "Cancelled" },
];

export const getLabel = (list, value) =>
    list.find((item) => item.value === value)?.label ?? "—";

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
        jobType: "",
        dateApplied: getLocalDate(),
        salary: "",
        status: "Applied",
        jobUrl: "",
        notes: "",
        followUpDate: "",
    };
}
