
import { useCallback, useEffect, useMemo, useState } from "react";

import Sidebar from "./components/Sidebar";
import StatsGrid from "./components/StatsGrid";
import FollowUps from "./components/FollowUps";
import ApplicationsTable from "./components/ApplicationsTable";
import ApplicationModal from "./components/ApplicationModal";
import InterviewsTable from "./components/InterviewsTable";
import InterviewModal from "./components/InterviewModal";
import Analytics from "./components/Analytics";
import Modal from "./components/Modal";
import StatusHistoryModal from "./components/StatusHistoryModal";

import { getEmptyForm } from "./data/constants";

import {
    getAllApplications,
    createApplication,
    updateApplication,
    deleteApplication,
    updateApplicationStatus,
} from "./services/applicationService";

import {
    getAllInterviews,
    createInterview,
    updateInterview,
    deleteInterview,
} from "./services/interviewService";

import {
    getAnalytics,
    getMarketAnalytics,
} from "./services/analyticsService";

import "./App.css";

const getEmptyInterviewForm = () => ({
    applicationId: "",
    round: "",
    mode: "",
    scheduledAt: "",
    status: "SCHEDULED",
    notes: "",
});

// Applications in these stages can have interviews.
const INTERVIEW_ELIGIBLE_STATUSES = new Set([
    "APPLIED",
    "ASSESSMENT",
    "INTERVIEW",
]);

const normalizeApplicationStatus = (status) =>
    String(status ?? "").trim().toUpperCase();

const isInterviewEligible = (application) =>
    INTERVIEW_ELIGIBLE_STATUSES.has(
        normalizeApplicationStatus(application?.status)
    );

export default function App({ userEmail, onLogout }) {
    const [applications, setApplications] = useState([]);
    const [interviews, setInterviews] = useState([]);
    const [analytics, setAnalytics] = useState(null);

    const [isLoading, setIsLoading] = useState(true);
    const [isInterviewsLoading, setIsInterviewsLoading] = useState(true);
    const [isAnalyticsLoading, setIsAnalyticsLoading] = useState(false);

    const [loadFailed, setLoadFailed] = useState(false);

    const [error, setError] = useState("");
    const [interviewError, setInterviewError] = useState("");
    const [analyticsError, setAnalyticsError] = useState("");

    const [successMessage, setSuccessMessage] = useState("");
    const [errorToast, setErrorToast] = useState("");

    const [isSaving, setIsSaving] = useState(false);
    const [isInterviewSaving, setIsInterviewSaving] = useState(false);
    const [updatingInterviewStatusId, setUpdatingInterviewStatusId] =
        useState(null);

    // Application modal state.
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingId, setEditingId] = useState(null);
    const [form, setForm] = useState(getEmptyForm);

    // Application deletion confirmation state.
    const [applicationToDelete, setApplicationToDelete] = useState(null);
    const [isDeletingApplication, setIsDeletingApplication] = useState(false);

    // Application whose status history is open.
    const [historyApplication, setHistoryApplication] = useState(null);

    // Interview deletion confirmation state.
    const [interviewToDelete, setInterviewToDelete] = useState(null);
    const [isDeletingInterview, setIsDeletingInterview] = useState(false);

    // Interview modal state.
    const [isInterviewModalOpen, setIsInterviewModalOpen] = useState(false);
    const [editingInterviewId, setEditingInterviewId] = useState(null);
    const [interviewForm, setInterviewForm] = useState(getEmptyInterviewForm);

    // Application table state.
    const [searchTerm, setSearchTerm] = useState("");
    const [statusFilter, setStatusFilter] = useState("All");
    const [sortBy, setSortBy] = useState("date-desc");

    const [activeSection, setActiveSection] = useState("overview");

    // Show an interview only while its linked application is in the Interview
    // stage. The record remains stored when hidden and reappears if the
    // application returns to the Interview stage.
    const visibleInterviews = useMemo(() => {
        return interviews.filter((interview) => {
            const linkedApplication = applications.find(
                (application) =>
                    Number(application.id) === Number(interview.applicationId)
            );

            return (
                linkedApplication &&
                normalizeApplicationStatus(linkedApplication.status) === "INTERVIEW"
            );
        });
    }, [applications, interviews]);

    // The Add Interview form only offers eligible applications. While editing,
    // retain the currently linked application even if its status is ineligible,
    // so the user can still edit the existing interview's other details.
    const interviewApplications = useMemo(() => {
        const applicationsWithInterviews = new Set(
            interviews.map((interview) => Number(interview.applicationId))
        );

        const eligibleApplications = applications.filter(
            (application) =>
                isInterviewEligible(application) &&
                !applicationsWithInterviews.has(Number(application.id))
        );

        if (editingInterviewId === null) {
            return eligibleApplications;
        }

        const currentApplicationId = Number(interviewForm.applicationId);

        const currentApplication = applications.find(
            (application) =>
                Number(application.id) === currentApplicationId
        );

        if (
            currentApplication &&
            !eligibleApplications.some(
                (application) =>
                    Number(application.id) === currentApplicationId
            )
        ) {
            return [...eligibleApplications, currentApplication];
        }

        return eligibleApplications;
    }, [
        applications,
        interviews,
        editingInterviewId,
        interviewForm.applicationId,
    ]);

    // Fetch applications.
    const refreshApplications = useCallback(async () => {
        const data = await getAllApplications();
        setApplications(data);
    }, []);

    // Fetch interviews.
    const refreshInterviews = useCallback(async () => {
        const data = await getAllInterviews();
        setInterviews(data);
    }, []);

    // Fetch analytics.
    const refreshAnalytics = useCallback(async () => {
        // The location/salary section is extra: if it fails to load, the rest of
        // the page still works.
        const [data, market] = await Promise.all([
            getAnalytics(),
            getMarketAnalytics().catch((error) => {
                console.error("Could not load location and salary analytics:", error);
                return null;
            }),
        ]);

        setAnalytics({ ...data, market });
    }, []);

    // Load applications when the app starts.
    useEffect(() => {
        async function loadApplications() {
            try {
                setIsLoading(true);
                setLoadFailed(false);
                setError("");

                await refreshApplications();
            } catch (error) {
                console.error("Could not load applications:", error);

                setLoadFailed(true);
                setError(
                    error.message || "Could not connect to the backend."
                );
            } finally {
                setIsLoading(false);
            }
        }

        loadApplications();
    }, [refreshApplications]);

    // Load interviews independently.
    useEffect(() => {
        async function loadInterviews() {
            try {
                setIsInterviewsLoading(true);
                setInterviewError("");

                await refreshInterviews();
            } catch (error) {
                console.error("Could not load interviews:", error);

                setInterviewError(
                    error.message || "Could not load interviews."
                );
            } finally {
                setIsInterviewsLoading(false);
            }
        }

        loadInterviews();
    }, [refreshInterviews]);

    // Auto-dismiss the success toast after 3 seconds.
    useEffect(() => {
        if (!successMessage) return;

        const timer = window.setTimeout(
            () => setSuccessMessage(""),
            3000
        );

        return () => window.clearTimeout(timer);
    }, [successMessage]);

    // Auto-dismiss the error toast after 5 seconds.
    useEffect(() => {
        if (!errorToast) return;

        const timer = window.setTimeout(
            () => setErrorToast(""),
            5000
        );

        return () => window.clearTimeout(timer);
    }, [errorToast]);

    // Keep success and error notifications mutually exclusive.
    const showSuccessToast = (message) => {
        setErrorToast("");
        setSuccessMessage(message);
    };

    const showErrorToast = (message) => {
        setSuccessMessage("");
        setErrorToast(message);
    };

    // ------------------------------------
    // Application modal functions
    // ------------------------------------

    const closeModal = useCallback(() => {
        setIsModalOpen(false);
        setError("");
    }, []);

    const openAddModal = () => {
        setEditingId(null);
        setForm(getEmptyForm());
        setError("");
        setIsModalOpen(true);
    };

    const openEditModal = (application) => {
        setEditingId(application.id);

        setForm({
            ...getEmptyForm(),
            ...application,
            location: application.location ?? "",
            jobType: application.jobType ?? "",
            jobUrl: application.jobUrl ?? "",
            notes: application.notes ?? "",
            salary:
                application.salary === null ||
                application.salary === undefined
                    ? ""
                    : String(application.salary),
        });

        setError("");
        setIsModalOpen(true);
    };

    // Create or update an application.
    const handleSaveApplication = async (event) => {
        event.preventDefault();

        if (isSaving) return;

        setError("");
        setIsSaving(true);

        const applicationData = {
            ...form,
            company: form.company.trim(),
            role: form.role.trim(),
            salary:
                form.salary.trim() === ""
                    ? null
                    : Number(form.salary),
            jobUrl: form.jobUrl.trim(),
            notes: form.notes.trim(),
        };

        try {
            if (editingId !== null) {
                await updateApplication(editingId, applicationData);
            } else {
                await createApplication(applicationData);
            }
        } catch (error) {
            console.error("Could not save application:", error);

            const message =
                error.message || "Could not save application.";

            setError(message);
            showErrorToast(message);
            return;
        } finally {
            setIsSaving(false);
        }

        showSuccessToast(
            editingId !== null
                ? "Application updated successfully!"
                : "Application added successfully!"
        );

        closeModal();
        setEditingId(null);
        setForm(getEmptyForm());

        try {
            await refreshApplications();
            setLoadFailed(false);
        } catch (error) {
            console.error("Application saved, but refresh failed:", error);

            const message =
                "Your application was saved, but the list could not be refreshed. Please reload the page.";

            setError(message);
            showErrorToast(message);
        }

        // Refresh interviews so their application details stay current.
        try {
            await refreshInterviews();
        } catch (error) {
            console.error("Could not refresh interviews:", error);

            const message =
                "Your application was saved, but interviews could not be refreshed.";

            setInterviewError(message);
            showErrorToast(message);
        }
    };

    // Update an application's status.
    const handleStatusChange = async (id, newStatus) => {
        const application = applications.find(
            (item) => item.id === id
        );

        if (!application) return;

        setError("");

        try {
            await updateApplicationStatus(
                id,
                newStatus,
                application
            );
        } catch (error) {
            console.error("Could not update application status:", error);

            const message =
                error.message || "Could not update application status.";

            setError(message);
            showErrorToast(message);
            return;
        }

        showSuccessToast("Application status updated successfully!");

        try {
            await refreshApplications();
        } catch (error) {
            console.error("Status updated, but refresh failed:", error);

            const message =
                "Your status was updated, but the list could not be refreshed. Please reload the page.";

            setError(message);
            showErrorToast(message);
        }
    };

    // Open application deletion confirmation.
    // Mark a follow-up as done by clearing its date.
    const handleFollowUpDone = async (application) => {
        setError("");

        try {
            await updateApplication(application.id, {
                ...application,
                followUpDate: "",
            });
        } catch (error) {
            console.error("Could not clear the follow-up:", error);

            const message = error.message || "Could not clear the follow-up.";

            setError(message);
            showErrorToast(message);
            return;
        }

        showSuccessToast("Follow-up marked as done.");

        try {
            await refreshApplications();
        } catch (error) {
            console.error("Follow-up cleared, but refresh failed:", error);

            showErrorToast(
                "The follow-up was cleared, but the list could not be refreshed. Please reload the page."
            );
        }
    };

    const handleDelete = (id) => {
        const application = applications.find(
            (item) => Number(item.id) === Number(id)
        );

        if (!application) return;

        setError("");
        setApplicationToDelete(application);
    };

    // Status history modal.
    const closeHistory = useCallback(() => {
        setHistoryApplication(null);
    }, []);

    // Cancel application deletion.
    const closeDeleteConfirmation = () => {
        if (isDeletingApplication) return;

        setApplicationToDelete(null);
    };

    // Confirm and delete an application.
    const confirmDeleteApplication = async () => {
        if (!applicationToDelete || isDeletingApplication) return;

        const id = applicationToDelete.id;

        setError("");
        setIsDeletingApplication(true);

        try {
            await deleteApplication(id);
        } catch (error) {
            console.error("Could not delete application:", error);

            const message =
                error.message || "Could not delete application.";

            setError(message);
            showErrorToast(message);
            setIsDeletingApplication(false);
            setApplicationToDelete(null);
            return;
        }

        setApplicationToDelete(null);
        setIsDeletingApplication(false);

        showSuccessToast("Application deleted successfully!");

        try {
            await refreshApplications();
        } catch (error) {
            console.error("Application deleted, but refresh failed:", error);

            const message =
                "Your application was deleted, but the list could not be refreshed. Please reload the page.";

            setError(message);
            showErrorToast(message);
        }

        // Deleting an application also deletes its interviews.
        try {
            await refreshInterviews();
        } catch (error) {
            console.error("Could not refresh interviews:", error);

            const message =
                "The application was deleted, but interviews could not be refreshed.";

            setInterviewError(message);
            showErrorToast(message);
        }
    };

    // ------------------------------------
    // Interview modal functions
    // ------------------------------------

    const closeInterviewModal = useCallback(() => {
        setIsInterviewModalOpen(false);
        setInterviewError("");
    }, []);

    const openAddInterviewModal = () => {
        setEditingInterviewId(null);
        setInterviewForm(getEmptyInterviewForm());
        setInterviewError("");
        setIsInterviewModalOpen(true);
    };

    const openEditInterviewModal = (interview) => {
        setEditingInterviewId(interview.id);

        setInterviewForm({
            applicationId: String(interview.applicationId),
            round: interview.round ?? "",
            mode: interview.mode ?? "",
            scheduledAt: interview.scheduledAt
                ? interview.scheduledAt.slice(0, 16)
                : "",
            status: interview.status ?? "SCHEDULED",
            notes: interview.notes ?? "",
        });

        setInterviewError("");
        setIsInterviewModalOpen(true);
    };

    // Create or update an interview.
    const handleSaveInterview = async (event) => {
        event.preventDefault();

        if (isInterviewSaving) return;

        setInterviewError("");
        setIsInterviewSaving(true);

        const isEditing = editingInterviewId !== null;

        const interviewData = {
            applicationId: Number(interviewForm.applicationId),
            round: interviewForm.round,
            mode: interviewForm.mode,
            scheduledAt: interviewForm.scheduledAt,
            notes: interviewForm.notes.trim(),
        };

        try {
            if (isEditing) {
                await updateInterview(editingInterviewId, {
                    ...interviewData,
                    status: interviewForm.status || "SCHEDULED",
                });
            } else {
                // The backend assigns SCHEDULED to every newly created interview.
                await createInterview(interviewData);
            }
        } catch (error) {
            console.error("Could not save interview:", error);

            const message =
                error.message || "Could not save interview.";

            setInterviewError(message);
            showErrorToast(message);
            setIsInterviewSaving(false);
            return;
        }

        setIsInterviewSaving(false);

        showSuccessToast(
            isEditing
                ? "Interview updated successfully!"
                : "Interview scheduled successfully!"
        );

        closeInterviewModal();
        setEditingInterviewId(null);
        setInterviewForm(getEmptyInterviewForm());

        // Creating or reassigning an interview can change an application's
        // status. Refresh both collections so the UI reflects the backend.
        try {
            await refreshApplications();
        } catch (error) {
            console.error(
                "Interview saved, but applications could not be refreshed:",
                error
            );

            showErrorToast(
                "Your interview was saved, but application statuses could not be refreshed. Please reload the page."
            );
        }

        try {
            await refreshInterviews();
        } catch (error) {
            console.error("Interview saved, but refresh failed:", error);

            const message =
                "Your interview was saved, but the list could not be refreshed. Please reload the page.";

            setInterviewError(message);
            showErrorToast(message);
        }
    };

    // Update only the lifecycle status from the Interviews table.
    // Send the existing interview details as well because the update endpoint
    // accepts the full interview request DTO.
    const handleInterviewStatusChange = async (interview, newStatus) => {
        if (!interview || updatingInterviewStatusId !== null) return;

        setInterviewError("");
        setUpdatingInterviewStatusId(interview.id);

        const interviewData = {
            applicationId: Number(interview.applicationId),
            round: interview.round,
            mode: interview.mode,
            scheduledAt: interview.scheduledAt
                ? interview.scheduledAt.slice(0, 16)
                : "",
            notes: interview.notes ?? "",
            status: newStatus,
        };

        try {
            await updateInterview(interview.id, interviewData);
            showSuccessToast("Interview status updated successfully!");

            try {
                await refreshInterviews();
            } catch (refreshError) {
                console.error(
                    "Interview status updated, but the list could not be refreshed:",
                    refreshError
                );

                showErrorToast(
                    "The interview status was updated, but the list could not be refreshed. Please reload the page."
                );
            }
        } catch (error) {
            console.error("Could not update interview status:", error);

            const message =
                error.message || "Could not update interview status.";

            // Keep the table visible; the controlled dropdown reverts to the
            // last status received from the backend when the request fails.
            showErrorToast(message);
        } finally {
            setUpdatingInterviewStatusId(null);
        }
    };

    // Open interview deletion confirmation.
    const handleDeleteInterview = (id) => {
        const interview = interviews.find(
            (item) => Number(item.id) === Number(id)
        );

        if (!interview) return;

        setInterviewError("");
        setInterviewToDelete(interview);
    };

    // Cancel interview deletion.
    const closeInterviewDeleteConfirmation = () => {
        if (isDeletingInterview) return;

        setInterviewToDelete(null);
    };

    // Confirm and delete only the selected interview.
    const confirmDeleteInterview = async () => {
        if (!interviewToDelete || isDeletingInterview) return;

        const id = interviewToDelete.id;

        setInterviewError("");
        setIsDeletingInterview(true);

        try {
            await deleteInterview(id);
        } catch (error) {
            console.error("Could not delete interview:", error);

            const message =
                error.message || "Could not delete interview.";

            setInterviewError(message);
            showErrorToast(message);
            setIsDeletingInterview(false);
            return;
        }

        setInterviewToDelete(null);
        setIsDeletingInterview(false);

        showSuccessToast("Interview deleted successfully!");

        // Refresh only interviews. Deleting an interview must not change
        // the status of its linked application.
        try {
            await refreshInterviews();
        } catch (error) {
            console.error("Interview deleted, but refresh failed:", error);

            const message =
                "Your interview was deleted, but the list could not be refreshed. Please reload the page.";

            setInterviewError(message);
            showErrorToast(message);
        }
    };

    // ------------------------------------
    // Application search, filter and sort
    // ------------------------------------

    const filteredApplications = useMemo(() => {
        const search = searchTerm.trim().toLowerCase();

        const filtered = applications.filter((application) => {
            const matchesSearch =
                !search ||
                [
                    application.company,
                    application.role,
                    application.location,
                ].some((value) =>
                    (value || "").toLowerCase().includes(search)
                );

            const matchesStatus =
                statusFilter === "All" ||
                application.status === statusFilter;

            return matchesSearch && matchesStatus;
        });

        return filtered.sort((a, b) => {
            switch (sortBy) {
                case "date-asc":
                    return (a.dateApplied || "").localeCompare(
                        b.dateApplied || ""
                    );

                case "salary-desc":
                    return (b.salary ?? -1) - (a.salary ?? -1);

                case "salary-asc":
                    return (
                        (a.salary ?? Number.MAX_SAFE_INTEGER) -
                        (b.salary ?? Number.MAX_SAFE_INTEGER)
                    );

                case "date-desc":
                default:
                    return (b.dateApplied || "").localeCompare(
                        a.dateApplied || ""
                    );
            }
        });
    }, [applications, searchTerm, statusFilter, sortBy]);

    // ------------------------------------
    // Navigation
    // ------------------------------------

    const handleNavigate = (section) => {
        setActiveSection(section);

        if (section === "overview") {
            window.scrollTo({ top: 0, behavior: "smooth" });
        }

        if (section === "applications") {
            // Wait for the Applications section to render before scrolling.
            window.setTimeout(() => {
                document
                    .getElementById("applications-section")
                    ?.scrollIntoView({ behavior: "smooth" });
            }, 0);
        }

        if (section === "interviews") {
            window.scrollTo({ top: 0, behavior: "smooth" });

            setIsInterviewsLoading(true);
            setInterviewError("");

            refreshInterviews()
                .catch((error) => {
                    console.error("Could not refresh interviews:", error);

                    setInterviewError(
                        error.message || "Could not load interviews."
                    );
                })
                .finally(() => {
                    setIsInterviewsLoading(false);
                });
        }

        if (section === "analytics") {
            window.scrollTo({ top: 0, behavior: "smooth" });

            setIsAnalyticsLoading(true);
            setAnalyticsError("");

            refreshAnalytics()
                .catch((error) => {
                    console.error("Could not load analytics:", error);

                    setAnalyticsError(
                        error.message || "Could not load analytics."
                    );
                })
                .finally(() => {
                    setIsAnalyticsLoading(false);
                });
        }
    };

    const sectionTitle = {
        overview: "Overview",
        applications: "Applications",
        interviews: "Interviews",
        analytics: "Analytics",
    };

    const isApplicationSection =
        activeSection === "overview" ||
        activeSection === "applications";

    const interviewApplicationToDelete = interviewToDelete
        ? applications.find(
            (application) =>
                Number(application.id) ===
                Number(interviewToDelete.applicationId)
        )
        : null;

    // ------------------------------------
    // Render
    // ------------------------------------

    return (
        <div className="dashboard-shell">
            <Sidebar
                activeSection={activeSection}
                onNavigate={handleNavigate}
                userEmail={userEmail}
                onLogout={onLogout}
            />

            <main className="main-content">
                <header className="topbar">
                    <h1>{sectionTitle[activeSection]}</h1>
                </header>

                {/* Application loading state */}
                {isLoading && isApplicationSection && (
                    <div className="loading-state" role="status">
                        <div className="loading-spinner"></div>
                        <p>Loading your applications...</p>
                    </div>
                )}

                {/* Application error */}
                {error &&
                    !isModalOpen &&
                    isApplicationSection && (
                        <p className="error-message" role="alert">
                            {error}
                        </p>
                    )}

                {/* Application retry */}
                {loadFailed &&
                    !isLoading &&
                    isApplicationSection && (
                        <div className="error-state">
                            <button
                                type="button"
                                className="primary-button"
                                onClick={() => window.location.reload()}
                            >
                                Try Again
                            </button>
                        </div>
                    )}

                {/* Error toast */}
                {errorToast && (
                    <div className="error-toast" role="alert">
                        <span className="error-toast-icon">!</span>
                        <span>{errorToast}</span>

                        <button
                            type="button"
                            className="toast-close"
                            onClick={() => setErrorToast("")}
                            aria-label="Dismiss notification"
                        >
                            ×
                        </button>
                    </div>
                )}

                {/* Success toast */}
                {successMessage && (
                    <div className="success-toast" role="status">
                        <span className="success-toast-icon">✓</span>
                        <span>{successMessage}</span>

                        <button
                            type="button"
                            className="toast-close"
                            onClick={() => setSuccessMessage("")}
                            aria-label="Dismiss notification"
                        >
                            ×
                        </button>
                    </div>
                )}

                {/* Overview and Applications */}
                {isApplicationSection &&
                    !isLoading &&
                    !loadFailed && (
                        <>
                            {activeSection === "overview" && (
                                <>
                                    <StatsGrid applications={applications} />

                                    <FollowUps
                                        applications={applications}
                                        onDone={handleFollowUpDone}
                                        onOpen={openEditModal}
                                    />
                                </>
                            )}

                            <ApplicationsTable
                                applications={filteredApplications}
                                searchTerm={searchTerm}
                                setSearchTerm={setSearchTerm}
                                statusFilter={statusFilter}
                                setStatusFilter={setStatusFilter}
                                sortBy={sortBy}
                                setSortBy={setSortBy}
                                onAddApplication={openAddModal}
                                onStatusChange={handleStatusChange}
                                onEdit={openEditModal}
                                onDelete={handleDelete}
                                onViewHistory={setHistoryApplication}
                            />
                        </>
                    )}

                {/* Interviews page */}
                {activeSection === "interviews" && (
                    <>
                        {interviewError &&
                            !isInterviewModalOpen &&
                            !interviewToDelete && (
                                <div className="error-state">
                                    <p
                                        className="error-message"
                                        role="alert"
                                    >
                                        {interviewError}
                                    </p>

                                    <button
                                        type="button"
                                        className="retry-button"
                                        onClick={() => {
                                            setIsInterviewsLoading(true);
                                            setInterviewError("");

                                            refreshInterviews()
                                                .catch((error) => {
                                                    setInterviewError(
                                                        error.message ||
                                                        "Could not load interviews."
                                                    );
                                                })
                                                .finally(() => {
                                                    setIsInterviewsLoading(false);
                                                });
                                        }}
                                    >
                                        Try Again
                                    </button>
                                </div>
                            )}

                        {isLoading || isInterviewsLoading ? (
                            <div className="loading-state" role="status">
                                <div className="loading-spinner"></div>
                                <p>Loading your interviews...</p>
                            </div>
                        ) : loadFailed ? (
                            <p className="error-message" role="alert">
                                Applications could not be loaded, so interview eligibility
                                could not be verified. Please reload the page.
                            </p>
                        ) : !interviewError || interviewToDelete ? (
                            <InterviewsTable
                                interviews={visibleInterviews}
                                canAddInterview={applications.some(isInterviewEligible)}
                                onAddInterview={openAddInterviewModal}
                                onEdit={openEditInterviewModal}
                                onDelete={handleDeleteInterview}
                                onStatusChange={handleInterviewStatusChange}
                                updatingInterviewStatusId={updatingInterviewStatusId}
                            />
                        ) : null}
                    </>
                )}

                {/* Analytics page */}
                {activeSection === "analytics" && (
                    <>
                        {isAnalyticsLoading ? (
                            <div className="loading-state" role="status">
                                <div className="loading-spinner"></div>
                                <p>Loading your analytics...</p>
                            </div>
                        ) : analyticsError ? (
                            <div className="error-state">
                                <p
                                    className="error-message"
                                    role="alert"
                                >
                                    {analyticsError}
                                </p>

                                <button
                                    type="button"
                                    className="retry-button"
                                    onClick={() => {
                                        setIsAnalyticsLoading(true);
                                        setAnalyticsError("");

                                        refreshAnalytics()
                                            .catch((error) => {
                                                setAnalyticsError(
                                                    error.message ||
                                                    "Could not load analytics."
                                                );
                                            })
                                            .finally(() => {
                                                setIsAnalyticsLoading(false);
                                            });
                                    }}
                                >
                                    Try Again
                                </button>
                            </div>
                        ) : (
                            <Analytics data={analytics} />
                        )}
                    </>
                )}

                <footer className="dashboard-footer">
                    Made with care for your career journey.
                </footer>
            </main>

            {/* Application modal */}
            <ApplicationModal
                isOpen={isModalOpen}
                isEditing={editingId !== null}
                form={form}
                setForm={setForm}
                onClose={closeModal}
                onSubmit={handleSaveApplication}
                error={error}
                isSaving={isSaving}
            />

            {/* Application status history */}
            {historyApplication && (
                <StatusHistoryModal
                    key={historyApplication.id}
                    application={historyApplication}
                    onClose={closeHistory}
                />
            )}

            {/* Application deletion confirmation */}
            {applicationToDelete && (
                <Modal
                    onClose={closeDeleteConfirmation}
                    titleId="delete-application-title"
                >
                    <div className="modal-header">
                        <h2 id="delete-application-title">
                            Delete application?
                        </h2>

                        <button
                            type="button"
                            className="modal-close"
                            onClick={closeDeleteConfirmation}
                            disabled={isDeletingApplication}
                            aria-label="Close confirmation"
                        >
                            ×
                        </button>
                    </div>

                    <div className="modal-body">
                        <p>
                            Are you sure you want to delete the application for{" "}
                            <strong>{applicationToDelete.company}</strong>
                            {applicationToDelete.role && (
                                <>
                                    {" "}— <strong>{applicationToDelete.role}</strong>
                                </>
                            )}
                            ?
                        </p>

                        <p>
                            Any interviews associated with this application
                            will also be permanently deleted.
                        </p>

                        <p>This action cannot be undone.</p>
                    </div>

                    <div className="modal-actions">
                        <button
                            type="button"
                            className="secondary-button"
                            onClick={closeDeleteConfirmation}
                            disabled={isDeletingApplication}
                        >
                            Cancel
                        </button>

                        <button
                            type="button"
                            className="danger-button"
                            onClick={confirmDeleteApplication}
                            disabled={isDeletingApplication}
                        >
                            {isDeletingApplication
                                ? "Deleting..."
                                : "Delete application"}
                        </button>
                    </div>
                </Modal>
            )}

            {/* Interview deletion confirmation */}
            {interviewToDelete && (
                <Modal
                    onClose={closeInterviewDeleteConfirmation}
                    titleId="delete-interview-title"
                >
                    <div className="modal-header">
                        <h2 id="delete-interview-title">
                            Delete interview?
                        </h2>

                        <button
                            type="button"
                            className="modal-close"
                            onClick={closeInterviewDeleteConfirmation}
                            disabled={isDeletingInterview}
                            aria-label="Close confirmation"
                        >
                            ×
                        </button>
                    </div>

                    <div className="modal-body">
                        <p>
                            Are you sure you want to delete the{" "}
                            <strong>
                                {interviewToDelete.round || "scheduled"}
                            </strong>{" "}
                            interview for{" "}
                            <strong>
                                {interviewToDelete.companyName ||
                                    interviewApplicationToDelete?.company ||
                                    "this application"}
                            </strong>
                            {interviewApplicationToDelete?.role && (
                                <>
                                    {" "}—{" "}
                                    <strong>
                                        {interviewApplicationToDelete.role}
                                    </strong>
                                </>
                            )}
                            ?
                        </p>

                        <p>
                            Only this interview record will be deleted.
                            Your job application and its current status will remain unchanged.
                        </p>

                        <p>This action cannot be undone.</p>
                    </div>

                    <div className="modal-actions">
                        <button
                            type="button"
                            className="secondary-button"
                            onClick={closeInterviewDeleteConfirmation}
                            disabled={isDeletingInterview}
                        >
                            Cancel
                        </button>

                        <button
                            type="button"
                            className="danger-button"
                            onClick={confirmDeleteInterview}
                            disabled={isDeletingInterview}
                        >
                            {isDeletingInterview
                                ? "Deleting..."
                                : "Delete interview"}
                        </button>
                    </div>
                </Modal>
            )}

            {/* Interview modal */}
            <InterviewModal
                isOpen={isInterviewModalOpen}
                isEditing={editingInterviewId !== null}
                form={interviewForm}
                setForm={setInterviewForm}
                applications={interviewApplications}
                onClose={closeInterviewModal}
                onSubmit={handleSaveInterview}
                error={interviewError}
                isSaving={isInterviewSaving}
            />
        </div>
    );
}
