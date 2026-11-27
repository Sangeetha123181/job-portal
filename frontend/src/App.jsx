import { useCallback, useEffect, useMemo, useState } from "react";
import {
  ArrowDown, ArrowLeft, ArrowRight, ArrowUpRight, BriefcaseBusiness, Building2,
  Check, ChevronDown, Clock3, FileText, Filter, Globe2, MapPin, Menu,
  Search, ShieldCheck, Sparkles, Users, X
} from "lucide-react";
import { api, clearSession, download, getToken, saveSession } from "./api.js";

const jobTypes = ["FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP", "TEMPORARY"];
const workModes = ["REMOTE", "HYBRID", "ONSITE"];
const applicationStatuses = ["IN_REVIEW", "INTERVIEW", "OFFERED", "HIRED", "REJECTED"];
const categories = ["Engineering", "Design", "Product", "Marketing", "Data", "Operations", "Sales", "Customer Success", "Finance"];

const label = (value = "") => value.replaceAll("_", " ").toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase());
const initials = (value = "") => value.split(/\s+/).slice(0, 2).map((part) => part[0]).join("").toUpperCase();
const salary = (job) => {
  if (!job.minSalary && !job.maxSalary) return "Salary not listed";
  const format = (amount) => `$${Number(amount).toLocaleString("en-US")}`;
  if (!job.minSalary) return `Up to ${format(job.maxSalary)}`;
  if (!job.maxSalary) return `${format(job.minSalary)}+`;
  return `${format(job.minSalary)} – ${format(job.maxSalary)}`;
};
const timeAgo = (value) => {
  if (!value) return "Recently posted";
  const days = Math.max(0, Math.floor((Date.now() - new Date(value).getTime()) / 86400000));
  if (days === 0) return "Posted today";
  if (days === 1) return "Posted yesterday";
  return `Posted ${days} days ago`;
};
const readStoredUser = () => {
  try {
    return getToken() ? JSON.parse(sessionStorage.getItem("talentbridge-user")) : null;
  } catch {
    clearSession();
    return null;
  }
};

function App() {
  const [user, setUser] = useState(readStoredUser);
  const [page, setPage] = useState("jobs");
  const [jobs, setJobs] = useState([]);
  const [jobPage, setJobPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalJobs, setTotalJobs] = useState(0);
  const [loadingJobs, setLoadingJobs] = useState(true);
  const [filters, setFilters] = useState({ q: "", location: "", employmentType: "", workMode: "", category: "", minSalary: "", maxSalary: "" });
  const [authDialog, setAuthDialog] = useState("");
  const [authEmployer, setAuthEmployer] = useState(false);
  const [jobDialog, setJobDialog] = useState(false);
  const [applyJob, setApplyJob] = useState(null);
  const [selectedJob, setSelectedJob] = useState(null);
  const [applications, setApplications] = useState([]);
  const [employerJobs, setEmployerJobs] = useState([]);
  const [selectedEmployerJob, setSelectedEmployerJob] = useState(null);
  const [applicants, setApplicants] = useState([]);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [mobileMenu, setMobileMenu] = useState(false);

  const notify = useCallback((message) => {
    setNotice(message);
    window.setTimeout(() => setNotice(""), 3200);
  }, []);

  const loadJobs = useCallback(async () => {
    setLoadingJobs(true);
    const params = new URLSearchParams({ page: String(jobPage), size: "9" });
    Object.entries(filters).forEach(([key, value]) => {
      if (value) params.set(key, value);
    });
    try {
      const result = await api(`/api/jobs?${params}`);
      setJobs(result.content);
      setTotalPages(result.totalPages);
      setTotalJobs(result.totalElements);
      setError("");
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoadingJobs(false);
    }
  }, [filters, jobPage]);

  useEffect(() => {
    const timer = window.setTimeout(loadJobs, 180);
    return () => window.clearTimeout(timer);
  }, [loadJobs]);

  useEffect(() => {
    if (!user) return;
    if (user.role === "CANDIDATE") {
      api("/api/applications/mine").then(setApplications).catch((requestError) => setError(requestError.message));
    } else {
      api("/api/jobs/mine").then(setEmployerJobs).catch((requestError) => setError(requestError.message));
    }
  }, [user]);

  const searchCount = useMemo(() => totalJobs, [totalJobs]);

  async function submitAuth(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const mode = authDialog;
    const payload = {
      email: form.get("email"),
      password: form.get("password")
    };
    if (mode === "register") {
      payload.fullName = form.get("fullName");
      payload.role = form.get("role");
      payload.companyName = form.get("companyName");
    }
    try {
      const result = await api(`/api/auth/${mode}`, { method: "POST", body: payload });
      saveSession(result.token, result.user);
      setUser(result.user);
      setPage(result.user.role === "EMPLOYER" ? "employer" : "jobs");
      setAuthDialog("");
      setError("");
      notify(`Welcome${result.user.fullName ? `, ${result.user.fullName.split(" ")[0]}` : ""}!`);
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  function signOut() {
    clearSession();
    setUser(null);
    setApplications([]);
    setEmployerJobs([]);
    setPage("jobs");
    notify("You have signed out.");
  }

  async function submitApplication(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      await api(`/api/jobs/${applyJob.id}/applications`, { method: "POST", body: form });
      setApplyJob(null);
      const updated = await api("/api/applications/mine");
      setApplications(updated);
      notify("Application submitted. Good luck!");
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function submitJob(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const body = Object.fromEntries(form.entries());
    body.minSalary = body.minSalary ? Number(body.minSalary) : null;
    body.maxSalary = body.maxSalary ? Number(body.maxSalary) : null;
    try {
      const created = await api("/api/jobs", { method: "POST", body });
      setJobDialog(false);
      setEmployerJobs((existing) => [created, ...existing]);
      setPage("employer");
      notify("Your job is live.");
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function openApplicants(job) {
    setSelectedEmployerJob(job);
    setApplicants([]);
    setPage("applicants");
    try {
      setApplicants(await api(`/api/jobs/${job.id}/applications`));
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function changeApplicationStatus(applicationId, status) {
    try {
      const updated = await api(`/api/employer/applications/${applicationId}/status`, {
        method: "PATCH",
        body: { status }
      });
      setApplicants((list) => list.map((item) => item.id === updated.id ? updated : item));
      notify("Application status updated.");
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function closeJob(job) {
    try {
      await api(`/api/jobs/${job.id}`, { method: "DELETE" });
      const updated = { ...job, status: "CLOSED" };
      setEmployerJobs((list) => list.map((item) => item.id === job.id ? updated : item));
      notify("Job posting closed.");
      if (page === "jobs") loadJobs();
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  async function handleResumeDownload(application, isEmployer = false) {
    try {
      const path = isEmployer
        ? `/api/employer/applications/${application.id}/resume`
        : `/api/applications/${application.id}/resume`;
      await download(path, `resume-${application.candidateId}.pdf`);
    } catch (requestError) {
      setError(requestError.message);
    }
  }

  function changeFilter(event) {
    const { name, value } = event.target;
    setFilters((current) => ({ ...current, [name]: value }));
    setJobPage(0);
  }

  const setView = (value) => {
    setPage(value);
    setSelectedJob(null);
    setMobileMenu(false);
    if (value === "applications" && user?.role === "CANDIDATE") {
      api("/api/applications/mine").then(setApplications).catch((requestError) => setError(requestError.message));
    }
    if (value === "employer" && user?.role === "EMPLOYER") {
      api("/api/jobs/mine").then(setEmployerJobs).catch((requestError) => setError(requestError.message));
    }
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" onClick={(event) => { event.preventDefault(); setView("jobs"); }}>
          <span className="brand-symbol"><BriefcaseBusiness size={19} strokeWidth={2.2} /></span>
          <span>talent<span>bridge</span><i>.</i></span>
        </a>
        <button className="mobile-toggle icon-button" onClick={() => setMobileMenu((open) => !open)} aria-label="Toggle navigation">
          {mobileMenu ? <X size={20} /> : <Menu size={20} />}
        </button>
        <nav className={`main-nav ${mobileMenu ? "open" : ""}`} aria-label="Main navigation">
          <button className={page === "jobs" ? "nav-item active" : "nav-item"} onClick={() => setView("jobs")}>Find jobs</button>
          {user?.role === "CANDIDATE" && <button className={page === "applications" ? "nav-item active" : "nav-item"} onClick={() => setView("applications")}>My applications</button>}
          {user?.role === "EMPLOYER" && <button className={page === "employer" || page === "applicants" ? "nav-item active" : "nav-item"} onClick={() => setView("employer")}>Hiring dashboard</button>}
        </nav>
        <div className="top-actions">
          {user ? (
            <>
              <span className="signed-in"><span className="avatar">{initials(user.fullName)}</span><span className="signed-in-name">{user.fullName}</span></span>
              <button className="button button-outline button-small" onClick={signOut}>Sign out</button>
            </>
          ) : (
            <>
              <button className="button button-quiet button-small" onClick={() => setAuthDialog("login")}>Sign in</button>
              <button className="button button-dark button-small" onClick={() => setAuthDialog("register")}>Create account <ArrowUpRight size={14} /></button>
            </>
          )}
        </div>
      </header>

      <main>
        {page === "jobs" && (
          <>
            <section className="hero">
              <div className="hero-copy">
                <span className="eyebrow"><Sparkles size={14} /> A better kind of career search</span>
                <h1>Make work<br />work for <em>you.</em></h1>
                <p>Find teams that see your potential. Find people who move your mission forward.</p>
                <div className="hero-proof"><span className="proof-avatars"><i>JD</i><i>AL</i><i>RK</i></span><span>Good people. Great opportunities.</span></div>
              </div>
              <div className="hero-art" aria-label="Illustration of connected opportunities">
                <div className="orbit orbit-one"></div><div className="orbit orbit-two"></div>
                <div className="art-center"><BriefcaseBusiness size={33} /></div>
                <div className="orbit-card card-one"><span className="mini-logo lavender">S</span><span><b>Product designer</b><small>Spring Studio</small></span><ArrowUpRight size={15} /></div>
                <div className="orbit-card card-two"><span className="mini-logo peach">N</span><span><b>Growth, together.</b><small>Northstar Labs</small></span><span className="green-dot"></span></div>
                <div className="art-tag"><span>✦</span> Your next chapter</div>
              </div>
              <div className="hero-index">01 <span>/</span> OPPORTUNITY, REIMAGINED</div>
            </section>

            <section className="search-section" aria-label="Search jobs">
              <div className="search-heading"><div><span className="eyebrow">YOUR NEXT MOVE</span><h2>Find your fit.</h2></div><p>Thoughtful teams are looking<br className="desktop-break" /> for people like you.</p></div>
              <form className="search-panel" onSubmit={(event) => { event.preventDefault(); setJobPage(0); loadJobs(); }}>
                <label className="search-field query-field"><Search size={17} /><span><small>KEYWORDS</small><input name="q" value={filters.q} onChange={changeFilter} placeholder="Role, skill or company" /></span></label>
                <span className="search-divider"></span>
                <label className="search-field"><MapPin size={17} /><span><small>WHERE</small><input name="location" value={filters.location} onChange={changeFilter} placeholder="City or remote" /></span></label>
                <button className="button button-dark search-submit" type="submit">Search roles <ArrowRight size={16} /></button>
              </form>

              <div className="results-toolbar">
                <div><h3>Open opportunities <span className="count-pill">{loadingJobs ? "..." : searchCount}</span></h3><span className="results-subtitle">A little inspiration for wherever you're headed.</span></div>
                <button className="filter-toggle" onClick={() => document.querySelector(".filter-row")?.classList.toggle("filter-row-open")}><Filter size={15} /> Refine search <ChevronDown size={14} /></button>
              </div>
              <div className="filter-row">
                <select name="category" value={filters.category} onChange={changeFilter} aria-label="Filter by category"><option value="">All fields</option>{categories.map((item) => <option key={item}>{item}</option>)}</select>
                <select name="employmentType" value={filters.employmentType} onChange={changeFilter} aria-label="Filter by employment type"><option value="">Any commitment</option>{jobTypes.map((item) => <option key={item} value={item}>{label(item)}</option>)}</select>
                <select name="workMode" value={filters.workMode} onChange={changeFilter} aria-label="Filter by work mode"><option value="">Any workplace</option>{workModes.map((item) => <option key={item} value={item}>{label(item)}</option>)}</select>
                <input className="salary-filter" type="number" min="0" name="minSalary" value={filters.minSalary} onChange={changeFilter} placeholder="Minimum salary" aria-label="Minimum salary" />
                <input className="salary-filter" type="number" min="0" name="maxSalary" value={filters.maxSalary} onChange={changeFilter} placeholder="Maximum salary" aria-label="Maximum salary" />
                <button className="clear-filters" onClick={() => setFilters({ q: "", location: "", employmentType: "", workMode: "", category: "", minSalary: "", maxSalary: "" })}>Clear all</button>
              </div>
              {error && <div className="inline-error" role="alert">{error}<button onClick={() => setError("")} aria-label="Dismiss error"><X size={14} /></button></div>}
              {loadingJobs ? <div className="loading-state"><span className="spinner"></span>Finding good fits...</div> : jobs.length === 0 ? (
                <div className="empty-jobs"><div className="empty-icon"><BriefcaseBusiness size={22} /></div><h3>No matching roles just yet</h3><p>Try broadening your filters, or check back soon for new opportunities.</p></div>
              ) : (
                <div className="jobs-grid">{jobs.map((job, index) => <JobCard key={job.id} job={job} index={index} onSelect={() => setSelectedJob(job)} />)}</div>
              )}
              {totalPages > 1 && <div className="pagination"><button disabled={jobPage === 0} onClick={() => setJobPage((pageNumber) => pageNumber - 1)}><ArrowLeft size={15} /> Previous</button><span>Page {jobPage + 1} of {totalPages}</span><button disabled={jobPage + 1 >= totalPages} onClick={() => setJobPage((pageNumber) => pageNumber + 1)}>Next <ArrowRight size={15} /></button></div>}
            </section>
          </>
        )}

        {page === "applications" && <ApplicationsPage applications={applications} onResume={handleResumeDownload} />}

        {page === "employer" && (
          <section className="workspace-page">
            <div className="workspace-heading"><div><span className="eyebrow">EMPLOYER STUDIO</span><h1>Build your next<br /><em>great team.</em></h1><p>Good work starts with a good match.</p></div><button className="button button-dark" onClick={() => setJobDialog(true)}>Post a role <ArrowRight size={16} /></button></div>
            <div className="workspace-summary"><span><BriefcaseBusiness size={17} /> {employerJobs.filter((job) => job.status === "PUBLISHED").length} open roles</span><span><Users size={17} /> {employerJobs.length} total postings</span><span><ShieldCheck size={17} /> Your team workspace</span></div>
            {employerJobs.length === 0 ? <div className="empty-jobs"><div className="empty-icon"><Building2 size={22} /></div><h3>Your next great hire starts here</h3><p>Write a thoughtful job post and meet people who are ready to do meaningful work.</p><button className="button button-dark" onClick={() => setJobDialog(true)}>Create your first role <ArrowRight size={15} /></button></div> : (
              <div className="employer-list">{employerJobs.map((job) => <EmployerJob key={job.id} job={job} onApplicants={() => openApplicants(job)} onClose={() => closeJob(job)} />)}</div>
            )}
          </section>
        )}

        {page === "applicants" && (
          <section className="workspace-page">
            <button className="back-link" onClick={() => setView("employer")}><ArrowLeft size={15} /> Hiring dashboard</button>
            <div className="section-title"><span className="eyebrow">CANDIDATE PIPELINE</span><h1>{selectedEmployerJob?.title || "Applicants"}</h1><p>{applicants.length} thoughtful {applicants.length === 1 ? "application" : "applications"} so far.</p></div>
            {applicants.length === 0 ? <div className="empty-jobs"><div className="empty-icon"><Users size={22} /></div><h3>Good things take time</h3><p>New applications for this role will show up here.</p></div> : (
              <div className="applicant-list">{applicants.map((application) => <ApplicantCard key={application.id} application={application} onStatus={changeApplicationStatus} onResume={() => handleResumeDownload(application, true)} />)}</div>
            )}
          </section>
        )}
      </main>

      <footer className="site-footer"><a className="brand footer-brand" href="#" onClick={(event) => { event.preventDefault(); setView("jobs"); }}><span className="brand-symbol"><BriefcaseBusiness size={17} /></span><span>talent<span>bridge</span><i>.</i></span></a><span>Good work is out there. Let's find it.</span><span>© {new Date().getFullYear()} TalentBridge</span></footer>

      {authDialog && <Modal onClose={() => { setAuthDialog(""); setError(""); }}>
        <div className="modal-top"><span className="eyebrow">{authDialog === "login" ? "WELCOME BACK" : "A BETTER WAY FORWARD"}</span><button className="icon-button" onClick={() => setAuthDialog("")} aria-label="Close"><X size={19} /></button></div>
        <h2>{authDialog === "login" ? "Good to see you." : "Let's get you started."}</h2><p className="modal-lead">{authDialog === "login" ? "Sign in to pick up where you left off." : "Create your account and find your people."}</p>
        <form className="form-stack" onSubmit={submitAuth}>
          {authDialog === "register" && <>
            <label>Full name<input name="fullName" autoComplete="name" required maxLength="100" placeholder="Your name" /></label>
            <label>I am here as<select name="role" onChange={(event) => setAuthEmployer(event.target.value === "EMPLOYER")}><option value="CANDIDATE">A candidate</option><option value="EMPLOYER">An employer</option></select></label>
            {authEmployer && <label>Company name<input name="companyName" required maxLength="120" placeholder="Your company" /></label>}
          </>}
          <label>Email address<input name="email" type="email" autoComplete="email" required maxLength="254" placeholder="you@example.com" /></label>
          <label>Password<input name="password" type="password" autoComplete={authDialog === "login" ? "current-password" : "new-password"} required minLength={authDialog === "login" ? 1 : 10} maxLength="72" placeholder={authDialog === "login" ? "Your password" : "At least 10 characters"} /></label>
          {authDialog === "register" && <p className="form-hint">For an employer account, enter your company name. Passwords are securely hashed.</p>}
          {error && <div className="form-error" role="alert">{error}</div>}
          <button className="button button-dark button-full" type="submit">{authDialog === "login" ? "Sign in" : "Create account"} <ArrowRight size={16} /></button>
        </form>
        <p className="modal-switch">{authDialog === "login" ? "New to TalentBridge?" : "Already have an account?"} <button onClick={() => { setError(""); setAuthEmployer(false); setAuthDialog(authDialog === "login" ? "register" : "login"); }}>{authDialog === "login" ? "Create an account" : "Sign in"}</button></p>
      </Modal>}

      {jobDialog && <Modal onClose={() => setJobDialog(false)} wide>
        <div className="modal-top"><span className="eyebrow">MAKE A GOOD INTRODUCTION</span><button className="icon-button" onClick={() => setJobDialog(false)} aria-label="Close"><X size={19} /></button></div>
        <h2>Post a thoughtful role.</h2><p className="modal-lead">Clear details help the right people find you.</p>
        <form className="form-stack job-form" onSubmit={submitJob}>
          <label>Job title<input name="title" required maxLength="140" placeholder="e.g. Senior Product Designer" /></label>
          <div className="form-two"><label>Location<input name="location" required maxLength="120" placeholder="City, country or Remote" /></label><label>Category<select name="category" required>{categories.map((item) => <option key={item}>{item}</option>)}</select></label></div>
          <div className="form-two"><label>Employment type<select name="employmentType" required>{jobTypes.map((item) => <option key={item} value={item}>{label(item)}</option>)}</select></label><label>Workplace<select name="workMode" required>{workModes.map((item) => <option key={item} value={item}>{label(item)}</option>)}</select></label></div>
          <div className="form-two"><label>Salary from (annual USD)<input name="minSalary" type="number" min="0" step="1000" placeholder="e.g. 80000" /></label><label>Salary up to (annual USD)<input name="maxSalary" type="number" min="0" step="1000" placeholder="e.g. 120000" /></label></div>
          <label>About this role<textarea name="description" required maxLength="10000" rows="6" placeholder="Share the work, the team, and what success could look like." /></label>
          {error && <div className="form-error" role="alert">{error}</div>}
          <button className="button button-dark button-full" type="submit">Publish role <ArrowRight size={16} /></button>
        </form>
      </Modal>}

      {applyJob && <Modal onClose={() => setApplyJob(null)}>
        <div className="modal-top"><span className="eyebrow">MAKE YOUR MOVE</span><button className="icon-button" onClick={() => setApplyJob(null)} aria-label="Close"><X size={19} /></button></div>
        <h2>Apply to {applyJob.companyName}.</h2><p className="modal-lead">{applyJob.title} · {applyJob.location}</p>
        <form className="form-stack" onSubmit={submitApplication}>
          <label className="upload-field"><FileText size={20} /><span><strong>Attach your resume</strong><small>PDF only · Up to 10 MB</small></span><input name="resume" type="file" accept="application/pdf,.pdf" required /></label>
          <label>A note for the team <span className="optional">(optional)</span><textarea name="coverLetter" maxLength="2000" rows="4" placeholder="What caught your eye about this role?" /></label>
          {error && <div className="form-error" role="alert">{error}</div>}
          <button className="button button-dark button-full" type="submit">Send application <ArrowRight size={16} /></button>
          <p className="form-hint"><ShieldCheck size={14} /> Your resume is only shared with the hiring team for this role.</p>
        </form>
      </Modal>}

      {selectedJob && <Modal onClose={() => setSelectedJob(null)} wide>
        <div className="modal-top"><span className="eyebrow">A CLOSER LOOK</span><button className="icon-button" onClick={() => setSelectedJob(null)} aria-label="Close"><X size={19} /></button></div>
        <div className="job-detail-header"><span className="company-mark">{initials(selectedJob.companyName)}</span><div><h2>{selectedJob.title}</h2><p>{selectedJob.companyName} · {selectedJob.location}</p></div></div>
        <div className="detail-pills"><span><BriefcaseBusiness size={14} /> {label(selectedJob.employmentType)}</span><span><Globe2 size={14} /> {label(selectedJob.workMode)}</span><span><Building2 size={14} /> {selectedJob.category}</span><span><Clock3 size={14} /> {timeAgo(selectedJob.createdAt)}</span></div>
        <div className="salary-line">{salary(selectedJob)} <small>annual</small></div>
        <div className="job-description">{selectedJob.description.split("\n").map((paragraph, index) => <p key={index}>{paragraph}</p>)}</div>
        <div className="detail-footer">{user?.role === "CANDIDATE" ? <button className="button button-dark" onClick={() => { setApplyJob(selectedJob); setSelectedJob(null); }}>Apply for this role <ArrowRight size={16} /></button> : user?.role === "EMPLOYER" ? <span className="form-hint">Employer accounts can browse roles, but applications are for candidates.</span> : <button className="button button-dark" onClick={() => { setSelectedJob(null); setAuthDialog("login"); }}>Sign in to apply <ArrowRight size={16} /></button>}</div>
      </Modal>}

      {notice && <div className="toast" role="status"><Check size={16} /> {notice}</div>}
    </div>
  );
}

function Modal({ children, onClose, wide = false }) {
  useEffect(() => {
    const closeOnEscape = (event) => {
      if (event.key === "Escape") onClose();
    };
    window.addEventListener("keydown", closeOnEscape);
    return () => window.removeEventListener("keydown", closeOnEscape);
  }, [onClose]);
  return <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}><section className={`modal ${wide ? "modal-wide" : ""}`} role="dialog" aria-modal="true">{children}</section></div>;
}

function JobCard({ job, index, onSelect }) {
  return <article className={`job-card job-card-${index % 3}`}>
    <div className="job-card-top"><span className="company-mark">{initials(job.companyName)}</span><span className="job-age">{timeAgo(job.createdAt)}</span></div>
    <button className="job-card-title" onClick={onSelect}><h3>{job.title}</h3><ArrowUpRight size={16} /></button>
    <p className="company-name">{job.companyName}</p>
    <div className="job-meta"><span><MapPin size={14} />{job.location}</span><span><BriefcaseBusiness size={14} />{label(job.employmentType)}</span></div>
    <div className="job-card-bottom"><span className="salary-label">{salary(job)}<small> / year</small></span><button className="arrow-link" onClick={onSelect} aria-label={`View ${job.title}`}><ArrowUpRight size={17} /></button></div>
  </article>;
}

function ApplicationsPage({ applications, onResume }) {
  return <section className="workspace-page">
    <div className="section-title"><span className="eyebrow">YOUR JOURNEY</span><h1>My applications.</h1><p>Every opportunity starts somewhere. See where yours are headed.</p></div>
    {applications.length === 0 ? <div className="empty-jobs"><div className="empty-icon"><FileText size={22} /></div><h3>Your next chapter starts with a search</h3><p>When you apply for a role, its progress will be easy to find here.</p></div> : (
      <div className="application-list">{applications.map((application) => <article className="application-card" key={application.id}>
        <span className="company-mark">{initials(application.companyName)}</span>
        <div className="application-info"><h3>{application.jobTitle}</h3><p>{application.companyName}</p><small>Applied {new Date(application.appliedAt).toLocaleDateString()}</small></div>
        <span className={`status-pill status-${application.status.toLowerCase()}`}>{label(application.status)}</span>
        <button className="button button-outline button-small" onClick={() => onResume(application)}><FileText size={14} /> Resume</button>
      </article>)}</div>
    )}
  </section>;
}

function EmployerJob({ job, onApplicants, onClose }) {
  return <article className="employer-job-card">
    <span className="company-mark"><BriefcaseBusiness size={18} /></span>
    <div className="employer-job-info"><h3>{job.title}</h3><p>{job.location} · {label(job.employmentType)} · {salary(job)}</p><span className={`status-pill ${job.status === "PUBLISHED" ? "status-published" : "status-closed"}`}>{label(job.status)}</span></div>
    <div className="employer-job-actions"><button className="button button-outline button-small" onClick={onApplicants}><Users size={14} /> Applicants</button>{job.status === "PUBLISHED" && <button className="button button-quiet button-small" onClick={onClose}>Close role</button>}</div>
  </article>;
}

function ApplicantCard({ application, onStatus, onResume }) {
  return <article className="applicant-card">
    <span className="avatar applicant-avatar">{initials(application.candidateName)}</span>
    <div className="applicant-info"><h3>{application.candidateName}</h3><p>{application.candidateEmail}</p><small>Applied {new Date(application.appliedAt).toLocaleDateString()}</small>{application.coverLetter && <blockquote>{application.coverLetter}</blockquote>}</div>
    <button className="button button-outline button-small" onClick={onResume}><FileText size={14} /> Resume</button>
    <select value={application.status} onChange={(event) => onStatus(application.id, event.target.value)} aria-label={`Status for ${application.candidateName}`}>{["APPLIED", ...applicationStatuses].map((status) => <option key={status} value={status}>{label(status)}</option>)}</select>
  </article>;
}

export default App;
