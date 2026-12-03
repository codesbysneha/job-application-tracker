
import { useCallback, useEffect, useMemo, useState } from "react";

import Sidebar from "./components/Sidebar";
import StatsGrid from "./components/StatsGrid";
import ApplicationsTable from "./components/ApplicationsTable";
import ApplicationModal from "./components/ApplicationModal";

import { getEmptyForm } from "./data/constants";

import {
  getAllApplications,
  createApplication,
  updateApplication,
  deleteApplication,
  updateApplicationStatus,
} from "./services/applicationService";

import "./App.css";

export default function App() {
  const [applications, setApplications] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [isSaving, setIsSaving] = useState(false);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(getEmptyForm);

  const [searchTerm, setSearchTerm] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [sortBy, setSortBy] = useState("date-desc");
  const [activeSection, setActiveSection] = useState("overview");

  // Fetch applications from the backend.
  const refreshApplications = useCallback(async () => {
    const data = await getAllApplications();
    setApplications(data);
  }, []);

  useEffect(() => {
    async function loadApplications() {
      try {
        setIsLoading(true);
        setError("");
        await refreshApplications();
      } catch (error) {
        console.error("Could not load applications:", error);
        setError(error.message || "Could not connect to the backend.");
      } finally {
        setIsLoading(false);
      }
    }

    loadApplications();
  }, [refreshApplications]);

  // Auto-dismiss the success toast after 3 seconds.
  useEffect(() => {
    if (!successMessage) return;

    const timer = window.setTimeout(
        () => setSuccessMessage(""),
        3000
    );

    return () => window.clearTimeout(timer);
  }, [successMessage]);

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

  // Create or update an application through the backend.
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

    // The backend save succeeded.
    setSuccessMessage(
        editingId !== null
            ? "Application updated successfully!"
            : "Application added successfully!"
    );

    closeModal();
    setEditingId(null);
    setForm(getEmptyForm());

    // Refresh separately so a refresh error isn't mistaken for a save error.
    try {
      await refreshApplications();
    } catch (error) {
      console.error("Application saved, but refresh failed:", error);
      setError(
          "Your application was saved, but the list could not be refreshed. Please reload the page."
      );
    }
  };

  // Update an application's status through the backend.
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
      setError(error.message || "Could not update application status.");
      return;
    }

    // The status update succeeded.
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

  // Delete an application through the backend.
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

    // The backend deletion succeeded.
    setSuccessMessage("Application deleted successfully!");

    try {
      await refreshApplications();
    } catch (error) {
      console.error("Application deleted, but refresh failed:", error);
      setError(
          "Your application was deleted, but the list could not be refreshed. Please reload the page."
      );
    }
  };

  // Search, filter and sort applications on the frontend.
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

  const handleNavigate = (section) => {
    setActiveSection(section);

    if (section === "overview") {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }

    if (section === "applications") {
      document
          .getElementById("applications-section")
          ?.scrollIntoView({ behavior: "smooth" });
    }
  };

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
                            Workspace / Overview
                        </span>
              <h1>Dashboard</h1>
            </div>

            <div className="topbar-profile">
              <div className="profile-avatar">S</div>
              <div>
                <strong>My Workspace</strong>
                <span>Job search journey</span>
              </div>
            </div>
          </header>

          <section className="welcome-banner">
            <div className="welcome-content">
                        <span className="welcome-eyebrow">
                            YOUR CAREER JOURNEY
                        </span>

              <h2>Welcome to your job search dashboard!</h2>

              <p>
                Stay organized, track your progress, and take one step
                closer to your dream job.
              </p>

              <button
                  type="button"
                  className="welcome-button"
                  onClick={openAddModal}
              >
                + Track a new application
              </button>
            </div>

            <div className="welcome-decoration" aria-hidden="true">
              <div className="decoration-circle circle-one"></div>
              <div className="decoration-circle circle-two"></div>

              <div className="decoration-card">
                <span>✦</span>
                <strong>Keep going!</strong>
                <small>Your next opportunity awaits.</small>
              </div>
            </div>
          </section>

          <div className="section-heading">
            <div>
              <h2>Overview</h2>
              <p>Here's how your job search is going.</p>
            </div>
          </div>

          {isLoading && (
              <div className="loading-state" role="status">
                <div className="loading-spinner"></div>
                <p>Loading your applications...</p>
              </div>
          )}

          {error && !isModalOpen &&(
              <p className="error-message" role="alert">
                {error}
              </p>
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

          {!isLoading && (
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

          <footer className="dashboard-footer">
            Made with care for your career journey.
          </footer>
        </main>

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
      </div>
  );
}
