/* ============================================================
   NoteNest — Material Requests & Fulfillment Controller
   ============================================================ */

(async function initRequests() {
  const user = await NoteNestAPI.requireAuth();
  if (!user) return;

  NoteNestUI.renderNavbar('requests', user);
  NoteNestUI.renderFooter();

  const statusFilter = document.getElementById('req-status');
  const subjectFilter = document.getElementById('req-subject');
  const semesterFilter = document.getElementById('req-semester');
  const container = document.getElementById('requests-container');

  const requestModal = document.getElementById('request-modal');
  const fulfillModal = document.getElementById('fulfill-modal');
  const newReqSubject = document.getElementById('new-req-subject');
  const reqCustomGroup = document.getElementById('req-custom-subject-group');
  const reqCustomInput = document.getElementById('reqCustomSubjectName');
  const newReqSemester = document.getElementById('new-req-semester');

  let subjects = [];
  let myActiveNotes = [];
  let activeFulfillRequestId = null;

  newReqSemester.value = String(user.semester || 4);

  async function refreshSubjects() {
    subjects = await NoteNestAPI.request('/api/subjects');
    const prevFilter = subjectFilter.value;
    NoteNestUI.populateSubjectSelect(subjectFilter, subjects, 'All subjects');
    if (prevFilter) subjectFilter.value = prevFilter;
    NoteNestUI.populateSubjectSelect(newReqSubject, subjects, 'Select subject...', true);
  }

  try {
    const [, myNotes] = await Promise.all([
      refreshSubjects(),
      NoteNestAPI.request('/api/users/me/notes')
    ]);
    myActiveNotes = myNotes.filter(n => n.status === 'ACTIVE');
  } catch (err) {
    NoteNestUI.showToast(err.message, 'error');
  }

  newReqSubject.addEventListener('change', () => {
    const isOther = newReqSubject.value === '__OTHER__';
    reqCustomGroup.classList.toggle('hidden', !isOther);
    reqCustomInput.required = isOther;
    if (isOther) {
      reqCustomInput.focus();
    } else {
      reqCustomInput.value = '';
      const match = subjects.find(s => String(s.id) === newReqSubject.value);
      if (match) newReqSemester.value = String(match.semester);
    }
  });

  function statusBadge(status) {
    if (status === 'OPEN') return '<span class="badge badge-gold">Open</span>';
    if (status === 'FULFILLED') return '<span class="badge badge-success">Fulfilled</span>';
    return '<span class="badge badge-muted">Closed</span>';
  }

  async function loadRequests() {
    container.innerHTML = `<div class="skeleton skeleton-card" style="height:120px;"></div>`;
    const query = new URLSearchParams();
    if (statusFilter.value) query.set('status', statusFilter.value);
    if (subjectFilter.value) query.set('subjectId', subjectFilter.value);
    if (semesterFilter.value) query.set('semester', semesterFilter.value);

    try {
      const list = await NoteNestAPI.request(`/api/requests?${query.toString()}`);
      if (!list.length) {
        container.innerHTML = `
          <div class="empty-state">
            <h3 class="empty-title">No requests match your filter</h3>
            <p class="empty-desc">Need notes for an upcoming lecture or exam? Post a request so classmates can help.</p>
            <button type="button" class="btn btn-gold" id="empty-new-req">Post a Request</button>
          </div>
        `;
        document.getElementById('empty-new-req').addEventListener('click', () => requestModal.classList.add('open'));
        return;
      }

      container.innerHTML = list.map(r => {
        const isOwner = r.requesterId === user.id || user.role === 'ADMIN';
        const fulfillLink = r.fulfilledNoteId
          ? `<a class="btn btn-outline-gold btn-sm" href="/note-detail.html?id=${encodeURIComponent(r.fulfilledNoteId)}">View Fulfilled Note</a>`
          : '';
        return `
          <article class="request-card">
            <div style="flex:1;">
              <div class="flex-gap mb-2">
                <span class="subject-code">${NoteNestUI.escapeHtml(r.subjectCode)} &middot; SEM ${NoteNestUI.escapeHtml(r.semester)}</span>
                ${statusBadge(r.status)}
              </div>
              <h3 class="font-display" style="font-size:1.5rem;font-weight:600;">${NoteNestUI.escapeHtml(r.title)}</h3>
              <p class="text-sm text-muted mt-1">
                Topic: <span style="color:var(--text-secondary);">${NoteNestUI.escapeHtml(r.topic)}</span>
                &middot; Requested by ${NoteNestUI.escapeHtml(r.requesterName)}
                &middot; ${NoteNestUI.escapeHtml(NoteNestUI.formatDate(r.createdAt))}
              </p>
              ${r.description ? `<p class="text-sm mt-2" style="color:var(--text-secondary);">${NoteNestUI.escapeHtml(r.description)}</p>` : ''}
            </div>
            <div class="flex-gap" style="flex-shrink:0;">
              ${fulfillLink}
              ${r.status === 'OPEN' ? `<button type="button" class="btn btn-gold btn-sm" data-fulfill="${NoteNestUI.escapeHtml(r.id)}" data-title="${NoteNestUI.escapeHtml(r.title)}">Fulfill</button>` : ''}
              ${isOwner && r.status === 'OPEN' ? `<button type="button" class="btn btn-ghost btn-sm" data-close="${NoteNestUI.escapeHtml(r.id)}">Close</button>` : ''}
              ${isOwner ? `<button type="button" class="btn btn-danger btn-sm" data-delete="${NoteNestUI.escapeHtml(r.id)}">Delete</button>` : ''}
            </div>
          </article>
        `;
      }).join('');

      container.querySelectorAll('[data-fulfill]').forEach(btn => {
        btn.addEventListener('click', () => {
          if (!myActiveNotes.length) {
            NoteNestUI.showToast('Upload your note first, then return here to fulfill this request (+5 bonus pts).', 'info');
            return;
          }
          activeFulfillRequestId = btn.getAttribute('data-fulfill');
          document.getElementById('fulfill-modal-desc').textContent =
            `Link one of your active uploaded notes to fulfill "${btn.getAttribute('data-title')}".`;
          document.getElementById('fulfill-note-select').innerHTML = myActiveNotes.map(n =>
            `<option value="${NoteNestUI.escapeHtml(n.id)}">${NoteNestUI.escapeHtml(n.subjectCode)} — ${NoteNestUI.escapeHtml(n.title)}</option>`
          ).join('');
          fulfillModal.classList.add('open');
        });
      });

      container.querySelectorAll('[data-close]').forEach(btn => {
        btn.addEventListener('click', async () => {
          try {
            await NoteNestAPI.request(`/api/requests/${encodeURIComponent(btn.getAttribute('data-close'))}/close`, {
              method: 'POST'
            });
            NoteNestUI.showToast('Request marked as closed.', 'success');
            loadRequests();
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });

      container.querySelectorAll('[data-delete]').forEach(btn => {
        btn.addEventListener('click', async () => {
          if (!confirm('Delete this request?')) return;
          try {
            await NoteNestAPI.request(`/api/requests/${encodeURIComponent(btn.getAttribute('data-delete'))}`, {
              method: 'DELETE'
            });
            NoteNestUI.showToast('Request deleted.', 'success');
            loadRequests();
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      container.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
    }
  }

  // Modal controls
  document.getElementById('open-request-modal').addEventListener('click', () => requestModal.classList.add('open'));
  ['close-request-modal', 'cancel-request-modal'].forEach(id => {
    document.getElementById(id).addEventListener('click', () => requestModal.classList.remove('open'));
  });
  ['close-fulfill-modal', 'cancel-fulfill-modal'].forEach(id => {
    document.getElementById(id).addEventListener('click', () => fulfillModal.classList.remove('open'));
  });

  document.getElementById('create-request-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const isOther = newReqSubject.value === '__OTHER__';
    if (!newReqSubject.value) {
      NoteNestUI.showToast('Please select a subject or choose "Other".', 'error');
      return;
    }
    if (isOther && reqCustomInput.value.trim().length < 2) {
      NoteNestUI.showToast('Please enter a subject name (at least 2 characters).', 'error');
      reqCustomInput.focus();
      return;
    }

    const btn = document.getElementById('submit-request-btn');
    btn.disabled = true;
    try {
      const payload = {
        title: document.getElementById('new-req-title').value.trim(),
        semester: Number(newReqSemester.value),
        topic: document.getElementById('new-req-topic').value.trim(),
        description: document.getElementById('new-req-desc').value.trim()
      };
      if (isOther) {
        payload.customSubjectName = reqCustomInput.value.trim();
      } else {
        payload.subjectId = Number(newReqSubject.value);
      }
      await NoteNestAPI.request('/api/requests', {
        method: 'POST',
        body: payload
      });
      requestModal.classList.remove('open');
      e.target.reset();
      reqCustomGroup.classList.add('hidden');
      reqCustomInput.required = false;
      NoteNestUI.showToast('Request posted for classmates!', 'success');
      if (isOther) await refreshSubjects();
      statusFilter.value = 'OPEN';
      loadRequests();
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('fulfill-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const noteId = document.getElementById('fulfill-note-select').value;
    const btn = document.getElementById('submit-fulfill-btn');
    btn.disabled = true;
    try {
      await NoteNestAPI.request(
        `/api/requests/${encodeURIComponent(activeFulfillRequestId)}/fulfill?noteId=${encodeURIComponent(noteId)}`,
        { method: 'POST' }
      );
      fulfillModal.classList.remove('open');
      NoteNestUI.showToast('Request fulfilled! Thank you for helping a classmate.', 'success');
      loadRequests();
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('req-filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    loadRequests();
  });
  document.getElementById('req-reset').addEventListener('click', () => {
    statusFilter.value = 'OPEN';
    subjectFilter.value = '';
    semesterFilter.value = '';
    loadRequests();
  });

  await loadRequests();
})();
