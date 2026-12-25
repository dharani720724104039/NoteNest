/* ============================================================
   NoteNest — Profile, History & Leaderboard Controller
   ============================================================ */

(async function initProfile() {
  let user = await NoteNestAPI.requireAuth();
  if (!user) return;

  NoteNestUI.renderNavbar('profile', user);
  NoteNestUI.renderFooter();

  function renderProfileHeader() {
    document.getElementById('profile-avatar').textContent = NoteNestUI.initials(user.fullName);
    document.getElementById('profile-role').textContent = user.role === 'ADMIN' ? 'Administrator' : 'Student Scholar';
    document.getElementById('profile-name').textContent = user.fullName;
    document.getElementById('profile-meta').textContent =
      `${user.email} · ${user.department} · Semester ${user.semester} · Joined ${NoteNestUI.formatDate(user.createdAt)}`;
    document.getElementById('profile-bio').textContent = user.bio || '';
    document.getElementById('profile-score').textContent = String(user.contributionScore);

    document.getElementById('edit-name').value = user.fullName;
    document.getElementById('edit-dept').value = user.department;
    document.getElementById('edit-semester').value = String(user.semester);
    document.getElementById('edit-bio').value = user.bio || '';
  }

  renderProfileHeader();

  // Tabs
  document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-tab');
      document.querySelectorAll('.tab-btn').forEach(b => b.classList.toggle('active', b === btn));
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.toggle('active', p.id === `tab-${target}`));
    });
  });

  // Load My Uploads
  const uploadsEl = document.getElementById('my-uploads-container');
  try {
    const notes = await NoteNestAPI.request('/api/users/me/notes');
    if (!notes.length) {
      uploadsEl.innerHTML = `
        <div class="empty-state">
          <h3 class="empty-title">No uploads yet</h3>
          <p class="empty-desc">Share your first lecture PDF or handwritten scan to earn +10 contribution points.</p>
          <a href="/upload.html" class="btn btn-gold">Upload Notes</a>
        </div>
      `;
    } else {
      uploadsEl.innerHTML = `<div class="notes-grid">${notes.map(NoteNestUI.renderNoteCard).join('')}</div>`;
    }
  } catch (err) {
    uploadsEl.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
  }

  // Load Download History
  const downloadsEl = document.getElementById('my-downloads-container');
  try {
    const downloads = await NoteNestAPI.request('/api/users/me/downloads?limit=30');
    if (!downloads.length) {
      downloadsEl.innerHTML = `
        <div class="empty-state">
          <h3 class="empty-title">No downloads yet</h3>
          <p class="empty-desc">Notes you download from the archive will appear here for quick access.</p>
          <a href="/dashboard.html" class="btn btn-outline-gold">Browse Archive</a>
        </div>
      `;
    } else {
      downloadsEl.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Note Title</th><th>Subject</th><th>Semester</th><th>Downloaded On</th><th></th></tr>
            </thead>
            <tbody>
              ${downloads.map(d => `
                <tr>
                  <td style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(d.noteTitle)}</td>
                  <td><span class="font-mono text-gold">${NoteNestUI.escapeHtml(d.subjectCode)}</span> &middot; ${NoteNestUI.escapeHtml(d.subjectName)}</td>
                  <td>Sem ${NoteNestUI.escapeHtml(d.semester)}</td>
                  <td>${NoteNestUI.escapeHtml(NoteNestUI.formatDate(d.downloadedAt))}</td>
                  <td><a class="btn btn-ghost btn-sm" href="/note-detail.html?id=${encodeURIComponent(d.noteId)}">Open</a></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    }
  } catch (err) {
    downloadsEl.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
  }

  // Load Public Leaderboard (no emails exposed!)
  const lbEl = document.getElementById('leaderboard-container');
  try {
    const leaders = await NoteNestAPI.request('/api/users/leaderboard');
    if (!leaders.length) {
      lbEl.innerHTML = `<p class="text-muted text-sm">No ranked scholars yet.</p>`;
    } else {
      lbEl.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Rank</th><th>Scholar</th><th>Department</th><th>Semester</th><th>Uploads</th><th>Score</th></tr>
            </thead>
            <tbody>
              ${leaders.map(e => `
                <tr ${e.userId === user.id ? 'style="background:rgba(212,175,55,0.06);"' : ''}>
                  <td class="font-mono text-gold">#${NoteNestUI.escapeHtml(e.rank)}</td>
                  <td style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(e.fullName)}${e.userId === user.id ? ' <span class="badge badge-gold">You</span>' : ''}</td>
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

  // Save Profile Changes
  document.getElementById('profile-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('save-profile-btn');
    btn.disabled = true;
    try {
      user = await NoteNestAPI.request('/api/users/me', {
        method: 'PUT',
        body: {
          fullName: document.getElementById('edit-name').value.trim(),
          department: document.getElementById('edit-dept').value.trim(),
          semester: Number(document.getElementById('edit-semester').value),
          bio: document.getElementById('edit-bio').value.trim()
        }
      });
      renderProfileHeader();
      NoteNestUI.renderNavbar('profile', user);
      NoteNestUI.showToast('Profile updated successfully.', 'success');
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });
})();
