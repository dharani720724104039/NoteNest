/* ============================================================
   NoteNest — Landing Page Controller (100% Real API Data)
   ============================================================ */

(async function initLanding() {
  const user = await NoteNestAPI.getCurrentUser();
  NoteNestUI.renderNavbar('home', user);
  NoteNestUI.renderFooter();

  if (user) {
    const heroCta = document.getElementById('hero-cta');
    if (heroCta) {
      heroCta.innerHTML = `
        <a href="/dashboard.html" class="btn btn-gold btn-lg">Open Student Archive</a>
        <a href="/upload.html" class="btn btn-outline-gold btn-lg">Contribute a Note</a>
      `;
    }
  }

  // 1. Load real public subjects from MySQL
  const subjectsGrid = document.getElementById('subjects-grid');
  const metricSubjects = document.getElementById('metric-subjects');
  try {
    const subjects = await NoteNestAPI.request('/api/subjects');
    metricSubjects.textContent = String(subjects.length);

    if (!subjects.length) {
      subjectsGrid.innerHTML = `
        <div class="empty-state" style="grid-column: 1 / -1;">
          <h3 class="empty-title">No subjects configured yet</h3>
          <p class="empty-desc">An administrator can add college subjects from the Admin console.</p>
        </div>
      `;
    } else {
      subjectsGrid.innerHTML = subjects.slice(0, 8).map(s => `
        <a href="/dashboard.html?subjectId=${encodeURIComponent(s.id)}" class="subject-item">
          <div>
            <div class="subject-code">${NoteNestUI.escapeHtml(s.code)}</div>
            <div class="subject-name">${NoteNestUI.escapeHtml(s.name)}</div>
          </div>
          <div class="subject-meta">
            <span>Semester ${NoteNestUI.escapeHtml(s.semester)}</span>
            <span>${NoteNestUI.escapeHtml(s.department)}</span>
          </div>
        </a>
      `).join('');
    }
  } catch (err) {
    metricSubjects.textContent = '—';
    subjectsGrid.innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${NoteNestUI.escapeHtml(err.message)}</div>`;
  }

  // 2. Load real recent notes & leaderboard ONLY if signed in (respects strict auth security!)
  const recentEl = document.getElementById('recent-notes-container');
  const lbEl = document.getElementById('leaderboard-container');

  if (!user) {
    recentEl.innerHTML = `
      <div class="panel-gold flex-between">
        <div style="max-width: 600px;">
          <span class="eyebrow">Members Archive</span>
          <h3 class="font-display" style="font-size:1.75rem;margin-top:8px;">Sign in to browse, preview &amp; download real notes</h3>
          <p class="text-muted text-sm mt-1">
            To protect student contributions and prevent unauthorized scraping, all uploaded PDFs,
            handwritten scans, and live leaderboard entries require an active student session.
          </p>
        </div>
        <div class="flex-gap">
          <a href="/login.html" class="btn btn-gold">Sign In</a>
          <a href="/register.html" class="btn btn-outline-gold">Register Free</a>
        </div>
      </div>
    `;
    lbEl.innerHTML = `
      <p class="text-muted text-sm">
        Contribution scores are calculated automatically: <span class="text-gold font-mono">+10</span> upload &middot;
        <span class="text-gold font-mono">+5</span> fulfill request &middot;
        <span class="text-gold font-mono">+3</span> new rating &middot;
        <span class="text-gold font-mono">+2</span> unique download.
      </p>
    `;
    return;
  }

  try {
    const notes = await NoteNestAPI.request('/api/notes/recent?limit=6');
    if (!notes.length) {
      recentEl.innerHTML = `
        <div class="empty-state">
          <div class="empty-icon">${NoteNestUI.ICONS.upload}</div>
          <h3 class="empty-title">Be the first to share a note</h3>
          <p class="empty-desc">No notes have been uploaded yet. Contribute your first PDF or handwritten scan to earn +10 points.</p>
          <a href="/upload.html" class="btn btn-gold">Upload First Note</a>
        </div>
      `;
    } else {
      recentEl.innerHTML = `<div class="notes-grid">${notes.map(NoteNestUI.renderNoteCard).join('')}</div>`;
    }
  } catch (err) {
    recentEl.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
  }

  try {
    const leaders = await NoteNestAPI.request('/api/users/leaderboard');
    if (!leaders.length) {
      lbEl.innerHTML = `<p class="text-muted text-sm">Leaderboard entries will appear as students contribute notes.</p>`;
    } else {
      lbEl.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Rank</th>
                <th>Scholar</th>
                <th>Department</th>
                <th>Semester</th>
                <th>Uploads</th>
                <th>Score</th>
              </tr>
            </thead>
            <tbody>
              ${leaders.slice(0, 5).map(e => `
                <tr>
                  <td class="font-mono text-gold">#${NoteNestUI.escapeHtml(e.rank)}</td>
                  <td style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(e.fullName)}</td>
                  <td>${NoteNestUI.escapeHtml(e.department)}</td>
                  <td>Sem ${NoteNestUI.escapeHtml(e.semester)}</td>
                  <td class="font-mono">${NoteNestUI.escapeHtml(e.notesUploaded)}</td>
                  <td class="font-mono text-gold" style="font-weight:600;">${NoteNestUI.escapeHtml(e.contributionScore)} pts</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    }
  } catch (err) {
    lbEl.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
  }
})();
