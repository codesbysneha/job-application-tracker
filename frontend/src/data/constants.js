
export const STATUSES = [
    "Applied",
    "Assessment",
    "Interview",
    "Offer",
    "Rejected",
];

export const STORAGE_KEY = "job-tracker-applications-v1";

function getLocalDate(daysAgo = 0) {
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

export function getSampleApplications() {
    return [
        {
            id: crypto.randomUUID(),
            company: "Google",
            role: "Software Engineer",
            location: "Bangalore",
            dateApplied: getLocalDate(2),
            salary: 2500000,
            status: "Interview",
            jobUrl: "https://careers.google.com/",
            notes: "Preparing for technical interview.",
        },
        {
            id: crypto.randomUUID(),
            company: "Microsoft",
            role: "Graduate Software Engineer",
            location: "Hyderabad",
            dateApplied: getLocalDate(4),
            salary: 900000,
            status: "Applied",
            jobUrl: "https://careers.microsoft.com/",
            notes: "Application submitted.",
        },
        {
            id: crypto.randomUUID(),
            company: "Amazon",
            role: "SDE I",
            location: "Bangalore",
            dateApplied: getLocalDate(6),
            salary: 1800000,
            status: "Assessment",
            jobUrl: "https://www.amazon.jobs/",
            notes: "Online assessment pending.",
        },
        {
            id: crypto.randomUUID(),
            company: "Infosys",
            role: "Systems Engineer",
            location: "Pune",
            dateApplied: getLocalDate(9),
            salary: 600000,
            status: "Rejected",
            jobUrl: "https://www.infosys.com/careers/",
            notes: "Received rejection email.",
        },
        {
            id: crypto.randomUUID(),
            company: "Accenture",
            role: "Associate Software Engineer",
            location: "Hyderabad",
            dateApplied: getLocalDate(12),
            salary: 700000,
            status: "Offer",
            jobUrl: "https://www.accenture.com/careers",
            notes: "Offer received.",
        },
    ];
}
