/* ============================================================
   NoteNest — Admin Dashboard Controller
   ============================================================ */

(async function initAdmin() {
  const admin = await NoteNestAPI.requireAdmin();
  if (!admin) return;

  NoteNestUI.renderNavbar('admin', admin);
  NoteNestUI.renderFooter();

  document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.getAttribute('data-tab');
      document.querySelectorAll('.tab-btn').forEach(b => b.classList.toggle('active', b === btn));
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.toggle('active', p.id === `tab-${target}`));
    });
  });

  async function loadStats() {
    try {
      const s = await NoteNestAPI.request('/api/admin/stats');
      document.getElementById('adm-users').textContent = String(s.totalUsers);
      document.getElementById('adm-users-sub').textContent = `${s.activeUsers} active · ${s.totalStudents} students`;
      document.getElementById('adm-notes').textContent = String(s.totalNotes);
      document.getElementById('adm-notes-sub').textContent = `${s.activeNotes} active · ${s.hiddenNotes} hidden`;
      document.getElementById('adm-downloads').textContent = String(s.totalDownloads);
      document.getElementById('adm-requests').textContent = String(s.openRequests);
      document.getElementById('adm-subjects-sub').textContent = `${s.totalSubjects} subjects indexed`;
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    }
  }

  async function loadNotes() {
    const el = document.getElementById('admin-notes-container');
    try {
      const data = await NoteNestAPI.request('/api/admin/notes?page=0&size=50');
      if (!data.content.length) {
        el.innerHTML = `<div class="empty-state"><h3 class="empty-title">No notes uploaded yet</h3></div>`;
        return;
      }
      el.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Title</th><th>Subject</th><th>Uploader</th><th>Downloads</th><th>Status</th><th>Actions</th></tr>
            </thead>
            <tbody>
              ${data.content.map(n => {
                const isActive = n.status === 'ACTIVE';
                return `
                  <tr>
                    <td><a class="text-gold" href="/note-detail.html?id=${encodeURIComponent(n.id)}">${NoteNestUI.escapeHtml(n.title)}</a></td>
                    <td class="font-mono">${NoteNestUI.escapeHtml(n.subjectCode)}</td>
                    <td>${NoteNestUI.escapeHtml(n.uploaderName)}</td>
                    <td class="font-mono">${NoteNestUI.escapeHtml(n.downloadCount)}</td>
                    <td>${isActive ? '<span class="badge badge-success">Active</span>' : '<span class="badge badge-danger">Hidden</span>'}</td>
                    <td class="flex-gap">
                      <button type="button" class="btn btn-ghost btn-sm" data-note-toggle="${NoteNestUI.escapeHtml(n.id)}" data-next="${isActive ? 'HIDDEN' : 'ACTIVE'}">
                        ${isActive ? 'Hide' : 'Restore'}
                      </button>
                      <button type="button" class="btn btn-danger btn-sm" data-note-del="${NoteNestUI.escapeHtml(n.id)}">Delete</button>
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      `;

      el.querySelectorAll('[data-note-toggle]').forEach(btn => {
        btn.addEventListener('click', async () => {
          const id = btn.getAttribute('data-note-toggle');
          const next = btn.getAttribute('data-next');
          try {
            await NoteNestAPI.request(`/api/admin/notes/${encodeURIComponent(id)}/status?status=${next}`, {
              method: 'PATCH'
            });
            NoteNestUI.showToast(`Note marked ${next}.`, 'success');
            await Promise.all([loadStats(), loadNotes()]);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });

      el.querySelectorAll('[data-note-del]').forEach(btn => {
        btn.addEventListener('click', async () => {
          if (!confirm('Permanently delete this note and its stored file?')) return;
          try {
            await NoteNestAPI.request(`/api/admin/notes/${encodeURIComponent(btn.getAttribute('data-note-del'))}`, {
              method: 'DELETE'
            });
            NoteNestUI.showToast('Note deleted.', 'success');
            await Promise.all([loadStats(), loadNotes()]);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      el.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
    }
  }

  async function loadUsers() {
    const el = document.getElementById('admin-users-container');
    try {
      const users = await NoteNestAPI.request('/api/admin/users');
      el.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Name</th><th>Email</th><th>Role</th><th>Semester</th><th>Score</th><th>Status</th><th>Action</th></tr>
            </thead>
            <tbody>
              ${users.map(u => {
                const isSelf = u.id === admin.id;
                return `
                  <tr>
                    <td style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(u.fullName)}</td>
                    <td class="font-mono" style="font-size:0.8rem;">${NoteNestUI.escapeHtml(u.email)}</td>
                    <td>${u.role === 'ADMIN' ? '<span class="badge badge-gold">Admin</span>' : '<span class="badge badge-muted">Student</span>'}</td>
                    <td>Sem ${NoteNestUI.escapeHtml(u.semester)}</td>
                    <td class="font-mono text-gold">${NoteNestUI.escapeHtml(u.contributionScore)}</td>
                    <td>${u.active ? '<span class="badge badge-success">Active</span>' : '<span class="badge badge-danger">Disabled</span>'}</td>
                    <td>
                      ${isSelf
                        ? '<span class="text-sm text-muted">Current Admin</span>'
                        : `<button type="button" class="btn btn-sm ${u.active ? 'btn-danger' : 'btn-outline-gold'}" data-user-toggle="${NoteNestUI.escapeHtml(u.id)}" data-active="${!u.active}">
                            ${u.active ? 'Deactivate' : 'Activate'}
                          </button>`}
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      `;

      el.querySelectorAll('[data-user-toggle]').forEach(btn => {
        btn.addEventListener('click', async () => {
          const id = btn.getAttribute('data-user-toggle');
          const active = btn.getAttribute('data-active');
          try {
            await NoteNestAPI.request(`/api/admin/users/${encodeURIComponent(id)}/status?active=${active}`, {
              method: 'PATCH'
            });
            NoteNestUI.showToast(active === 'true' ? 'User reactivated.' : 'User deactivated.', 'success');
            await Promise.all([loadStats(), loadUsers()]);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      el.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
    }
  }

  async function loadSubjects() {
    const el = document.getElementById('admin-subjects-container');
    try {
      const subjects = await NoteNestAPI.request('/api/subjects');
      el.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Code</th><th>Name</th><th>Department</th><th>Semester</th><th>Action</th></tr>
            </thead>
            <tbody>
              ${subjects.map(s => `
                <tr>
                  <td class="font-mono text-gold">${NoteNestUI.escapeHtml(s.code)}</td>
                  <td style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(s.name)}</td>
                  <td>${NoteNestUI.escapeHtml(s.department)}</td>
                  <td>Sem ${NoteNestUI.escapeHtml(s.semester)}</td>
                  <td><button type="button" class="btn btn-danger btn-sm" data-subj-del="${NoteNestUI.escapeHtml(s.id)}">Delete</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;

      el.querySelectorAll('[data-subj-del]').forEach(btn => {
        btn.addEventListener('click', async () => {
          if (!confirm('Delete this subject? (Subjects with existing notes cannot be removed.)')) return;
          try {
            await NoteNestAPI.request(`/api/subjects/${encodeURIComponent(btn.getAttribute('data-subj-del'))}`, {
              method: 'DELETE'
            });
            NoteNestUI.showToast('Subject deleted.', 'success');
            await Promise.all([loadStats(), loadSubjects()]);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      el.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
    }
  }

  document.getElementById('add-subject-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await NoteNestAPI.request('/api/subjects', {
        method: 'POST',
        body: {
          name: document.getElementById('subj-name').value.trim(),
          code: document.getElementById('subj-code').value.trim().toUpperCase(),
          department: document.getElementById('subj-dept').value.trim(),
          semester: Number(document.getElementById('subj-sem').value),
          description: document.getElementById('subj-desc').value.trim()
        }
      });
      e.target.reset();
      NoteNestUI.showToast('Subject added to catalog.', 'success');
      await Promise.all([loadStats(), loadSubjects()]);
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    }
  });

  await Promise.all([loadStats(), loadNotes(), loadUsers(), loadSubjects()]);
})();
