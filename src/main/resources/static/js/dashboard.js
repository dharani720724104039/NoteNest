/* ============================================================
   NoteNest — Student Dashboard & Search Controller
   ============================================================ */

(async function initDashboard() {
  const user = await NoteNestAPI.requireAuth();
  if (!user) return;

  NoteNestUI.renderNavbar('dashboard', user);
  NoteNestUI.renderFooter();

  document.getElementById('welcome-heading').textContent = `Welcome, ${user.fullName.split(' ')[0]}`;
  document.getElementById('stat-score').textContent = String(user.contributionScore);

  const params = new URLSearchParams(window.location.search);
  if (params.get('denied') === 'admin') {
    NoteNestUI.showToast('Administrator privileges are required to view the Admin console.', 'error');
  }

  let currentPage = 0;
  const pageSize = 9;
  let totalPages = 1;

  const subjectEl = document.getElementById('filter-subject');
  const semesterEl = document.getElementById('filter-semester');
  const typeEl = document.getElementById('filter-type');
  const keywordEl = document.getElementById('filter-keyword');
  const notesContainer = document.getElementById('notes-container');
  const paginationEl = document.getElementById('pagination');
  const prevBtn = document.getElementById('prev-page');
  const nextBtn = document.getElementById('next-page');
  const pageInfo = document.getElementById('page-info');

  // Load real subjects, my uploads count, and open requests count in parallel
  try {
    const [subjects, myNotes, openRequests] = await Promise.all([
      NoteNestAPI.request('/api/subjects'),
      NoteNestAPI.request('/api/users/me/notes'),
      NoteNestAPI.request('/api/requests?status=OPEN')
    ]);
    NoteNestUI.populateSubjectSelect(subjectEl, subjects, 'All subjects');
    document.getElementById('stat-uploads').textContent = String(myNotes.length);
    document.getElementById('stat-requests').textContent = String(openRequests.length);

    if (params.get('subjectId')) {
      subjectEl.value = params.get('subjectId');
    }
  } catch (err) {
    NoteNestUI.showToast(err.message || 'Could not load dashboard metadata.', 'error');
  }

  async function loadNotes(page = 0) {
    currentPage = page;
    notesContainer.innerHTML = `
      <div class="notes-grid">
        <div class="skeleton skeleton-card"></div>
        <div class="skeleton skeleton-card"></div>
        <div class="skeleton skeleton-card"></div>
      </div>
    `;

    const query = new URLSearchParams();
    query.set('page', String(page));
    query.set('size', String(pageSize));
    if (subjectEl.value) query.set('subjectId', subjectEl.value);
    if (semesterEl.value) query.set('semester', semesterEl.value);
    if (typeEl.value) query.set('noteType', typeEl.value);
    if (keywordEl.value.trim()) query.set('keyword', keywordEl.value.trim());

    try {
      const data = await NoteNestAPI.request(`/api/notes?${query.toString()}`);
      document.getElementById('stat-archive').textContent = String(data.totalElements);
      totalPages = Math.max(data.totalPages || 1, 1);

      if (!data.content || !data.content.length) {
        notesContainer.innerHTML = `
          <div class="empty-state">
            <div class="empty-icon">${NoteNestUI.ICONS.search}</div>
            <h3 class="empty-title">No matching notes found</h3>
            <p class="empty-desc">Try broadening your filters, upload this study material yourself, or post a request for classmates.</p>
            <div class="flex-gap" style="justify-content:center;">
              <a href="/upload.html" class="btn btn-gold">Upload Notes</a>
              <a href="/requests.html" class="btn btn-outline-gold">Request Material</a>
            </div>
          </div>
        `;
        paginationEl.classList.add('hidden');
        return;
      }

      notesContainer.innerHTML = `<div class="notes-grid">${data.content.map(NoteNestUI.renderNoteCard).join('')}</div>`;

      if (totalPages > 1) {
        paginationEl.classList.remove('hidden');
        pageInfo.textContent = `Page ${data.page + 1} of ${totalPages}`;
        prevBtn.disabled = data.page <= 0;
        nextBtn.disabled = data.page >= totalPages - 1;
      } else {
        paginationEl.classList.add('hidden');
      }
    } catch (err) {
      notesContainer.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
      paginationEl.classList.add('hidden');
    }
  }

  document.getElementById('filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    loadNotes(0);
  });

  document.getElementById('filter-reset').addEventListener('click', () => {
    keywordEl.value = '';
    subjectEl.value = '';
    semesterEl.value = '';
    typeEl.value = '';
    loadNotes(0);
  });

  prevBtn.addEventListener('click', () => {
    if (currentPage > 0) loadNotes(currentPage - 1);
  });

  nextBtn.addEventListener('click', () => {
    if (currentPage < totalPages - 1) loadNotes(currentPage + 1);
  });

  await loadNotes(0);
})();
