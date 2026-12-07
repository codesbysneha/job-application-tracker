
import { useCallback, useEffect, useMemo, useState } from "react";

import Sidebar from "./components/Sidebar";
import StatsGrid from "./components/StatsGrid";
import ApplicationsTable from "./components/ApplicationsTable";
import ApplicationModal from "./components/ApplicationModal";
import InterviewsTable from "./components/InterviewsTable";
import InterviewModal from "./components/InterviewModal";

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

import "./App.css";

const getEmptyInterviewForm = () => ({
  applicationId: "",
  round: "",
  mode: "",
  scheduledAt: "",
  notes: "",
});

export default function App() {
  const [applications, setApplications] = useState([]);
  const [interviews, setInterviews] = useState([]);

  const [isLoading, setIsLoading] = useState(true);
  const [isInterviewsLoading, setIsInterviewsLoading] = useState(true);
  const [loadFailed, setLoadFailed] = useState(false);

  const [error, setError] = useState("");
  const [interviewError, setInterviewError] = useState("");

  const [successMessage, setSuccessMessage] = useState("");

  const [isSaving, setIsSaving] = useState(false);
  const [isInterviewSaving, setIsInterviewSaving] = useState(false);

  // Application modal state.
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(getEmptyForm);

  // Interview modal state.
  const [isInterviewModalOpen, setIsInterviewModalOpen] =
      useState(false);
  const [editingInterviewId, setEditingInterviewId] =
      useState(null);
  const [interviewForm, setInterviewForm] =
      useState(getEmptyInterviewForm);

  // Application table state.
  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [sortBy, setSortBy] = useState("date-desc");

  const [activeSection, setActiveSection] = useState("overview");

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

      setError(error.message || "Could not save application.");
      return;
    } finally {
      setIsSaving(false);
    }

    setSuccessMessage(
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

      setError(
          "Your application was saved, but the list could not be refreshed. Please reload the page."
      );
    }

    // Refresh interviews too, so their application details stay current.
    try {
      await refreshInterviews();
    } catch (error) {
      console.error("Could not refresh interviews:", error);

      setInterviewError(
          "Your application was saved, but interviews could not be refreshed."
      );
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

      setError(
          error.message || "Could not update application status."
      );
      return;
    }

    setSuccessMessage("Application status updated successfully!");

    try {
      await refreshApplications();
    } catch (error) {
      console.error("Status updated, but refresh failed:", error);

      setError(
          "Your status was updated, but the list could not be refreshed. Please reload the page."
      );
    }
  };

  // Delete an application.
  const handleDelete = async (id) => {
    const application = applications.find(
        (item) => item.id === id
    );

    if (!application) return;

    const confirmed = window.confirm(
        `Are you sure you want to delete the application for ${application.company}?`
    );

    if (!confirmed) return;

    setError("");

    try {
      await deleteApplication(id);
    } catch (error) {
      console.error("Could not delete application:", error);

      setError(error.message || "Could not delete application.");
      return;
    }

    setSuccessMessage("Application deleted successfully!");

    try {
      await refreshApplications();
    } catch (error) {
      console.error("Application deleted, but refresh failed:", error);

      setError(
          "Your application was deleted, but the list could not be refreshed. Please reload the page."
      );
    }

    // Deleting an application also deletes its interviews.
    try {
      await refreshInterviews();
    } catch (error) {
      console.error("Could not refresh interviews:", error);

      setInterviewError(
          "The application was deleted, but interviews could not be refreshed."
      );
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

    const interviewData = {
      applicationId: Number(interviewForm.applicationId),
      round: interviewForm.round,
      mode: interviewForm.mode,
      scheduledAt: interviewForm.scheduledAt,
      notes: interviewForm.notes.trim(),
    };

    try {
      if (editingInterviewId !== null) {
        await updateInterview(
            editingInterviewId,
            interviewData
        );
      } else {
        await createInterview(interviewData);
      }
    } catch (error) {
      console.error("Could not save interview:", error);

      setInterviewError(
          error.message || "Could not save interview."
      );
      return;
    } finally {
      setIsInterviewSaving(false);
    }

    setSuccessMessage(
        editingInterviewId !== null
            ? "Interview updated successfully!"
            : "Interview scheduled successfully!"
    );

    closeInterviewModal();
    setEditingInterviewId(null);
    setInterviewForm(getEmptyInterviewForm());

    try {
      await refreshInterviews();
    } catch (error) {
      console.error("Interview saved, but refresh failed:", error);

      setInterviewError(
          "Your interview was saved, but the list could not be refreshed. Please reload the page."
      );
    }
  };

  // Delete an interview.
  const handleDeleteInterview = async (id) => {
    const interview = interviews.find(
        (item) => item.id === id
    );

    if (!interview) return;

    const confirmed = window.confirm(
        `Are you sure you want to delete the interview at ${interview.companyName}?`
    );

    if (!confirmed) return;

    setInterviewError("");

    try {
      await deleteInterview(id);
    } catch (error) {
      console.error("Could not delete interview:", error);

      setInterviewError(
          error.message || "Could not delete interview."
      );
      return;
    }

    setSuccessMessage("Interview deleted successfully!");

    try {
      await refreshInterviews();
    } catch (error) {
      console.error("Interview deleted, but refresh failed:", error);

      setInterviewError(
          "Your interview was deleted, but the list could not be refreshed. Please reload the page."
      );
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
  };

  const sectionTitle = {
    overview: "Overview",
    applications: "Applications",
    interviews: "Interviews",
  };

  // ------------------------------------
  // Render
  // ------------------------------------

  return (
      <div className="dashboard-shell">
        <Sidebar
            activeSection={activeSection}
            onNavigate={handleNavigate}
        />

        <main className="main-content">
          <header className="topbar">
            <div>
                        <span className="breadcrumb">
                            Workspace / {sectionTitle[activeSection]}
                        </span>

              <h1>
                {activeSection === "interviews"
                    ? "Interviews"
                    : "Dashboard"}
              </h1>
            </div>

            <div className="topbar-profile">
              <div className="profile-avatar">S</div>
              <div>
                <strong>My Workspace</strong>
                <span>Job search journey</span>
              </div>
            </div>
          </header>

          {activeSection !== "interviews" && (
              <>
                <section className="welcome-banner">
                  <div className="welcome-content">
                                <span className="welcome-eyebrow">
                                    YOUR CAREER JOURNEY
                                </span>

                    <h2>
                      Welcome to your job search dashboard!
                    </h2>

                    <p>
                      Stay organized, track your progress, and
                      take one step closer to your dream job.
                    </p>

                    <button
                        type="button"
                        className="welcome-button"
                        onClick={openAddModal}
                    >
                      + Track a new application
                    </button>
                  </div>

                  <div
                      className="welcome-decoration"
                      aria-hidden="true"
                  >
                    <div className="decoration-circle circle-one"></div>
                    <div className="decoration-circle circle-two"></div>

                    <div className="decoration-card">
                      <span>✦</span>
                      <strong>Keep going!</strong>
                      <small>
                        Your next opportunity awaits.
                      </small>
                    </div>
                  </div>
                </section>

                <div className="section-heading">
                  <div>
                    <h2>Overview</h2>
                    <p>
                      Here's how your job search is going.
                    </p>
                  </div>
                </div>
              </>
          )}

          {activeSection === "interviews" && (
              <div className="section-heading">
                <div>
                  <h2>Interview schedule</h2>
                  <p>
                    Keep track of your upcoming and completed
                    interviews.
                  </p>
                </div>
              </div>
          )}

          {isLoading && activeSection !== "interviews" && (
              <div className="loading-state" role="status">
                <div className="loading-spinner"></div>
                <p>Loading your applications...</p>
              </div>
          )}

          {error &&
              !isModalOpen &&
              activeSection !== "interviews" && (
                  <p className="error-message" role="alert">
                    {error}
                  </p>
              )}

          {loadFailed && !isLoading && activeSection !== "interviews" && (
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

          {activeSection !== "interviews" &&
              !isLoading &&
              !loadFailed && (
                  <>
                    <StatsGrid applications={applications} />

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
                    />
                  </>
              )}

          {activeSection === "interviews" && (
              <>
                {interviewError && !isInterviewModalOpen && (
                    <p className="error-message" role="alert">
                      {interviewError}
                    </p>
                )}

                {isInterviewsLoading ? (
                    <div className="loading-state" role="status">
                      <div className="loading-spinner"></div>
                      <p>Loading your interviews...</p>
                    </div>
                ) : (
                    <InterviewsTable
                        interviews={interviews}
                        onAddInterview={openAddInterviewModal}
                        onEdit={openEditInterviewModal}
                        onDelete={handleDeleteInterview}
                    />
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

        {/* Interview modal */}
        <InterviewModal
            isOpen={isInterviewModalOpen}
            isEditing={editingInterviewId !== null}
            form={interviewForm}
            setForm={setInterviewForm}
            applications={applications}
            onClose={closeInterviewModal}
            onSubmit={handleSaveInterview}
            error={interviewError}
            isSaving={isInterviewSaving}
        />
      </div>
  );
}
