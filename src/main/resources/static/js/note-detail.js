/* ============================================================
   NoteNest — Authenticated Note Preview, Download & Reviews
   ============================================================ */

(async function initNoteDetail() {
  const user = await NoteNestAPI.requireAuth();
  if (!user) return;

  NoteNestUI.renderNavbar('dashboard', user);
  NoteNestUI.renderFooter();

  const params = new URLSearchParams(window.location.search);
  const noteId = params.get('id');
  const errBox = document.getElementById('detail-error');
  const contentBox = document.getElementById('detail-content');

  if (!noteId || !/^\d+$/.test(noteId)) {
    errBox.className = 'alert alert-danger';
    errBox.textContent = 'Invalid note ID. Please choose a note from the archive.';
    return;
  }

  let currentNote = null;
  let selectedStars = 0;

  function renderStarPicker(value) {
    const picker = document.getElementById('star-picker');
    picker.innerHTML = '';
    for (let i = 1; i <= 5; i++) {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `star-btn${i <= value ? ' active' : ''}`;
      btn.setAttribute('aria-label', `${i} star${i > 1 ? 's' : ''}`);
      btn.innerHTML = i <= value ? NoteNestUI.ICONS.starFill : NoteNestUI.ICONS.starEmpty;
      btn.addEventListener('click', () => {
        selectedStars = i;
        renderStarPicker(i);
      });
      picker.appendChild(btn);
    }
  }

  async function loadNote() {
    try {
      currentNote = await NoteNestAPI.request(`/api/notes/${encodeURIComponent(noteId)}`);
      document.title = `${currentNote.title} — NoteNest`;
      document.getElementById('note-eyebrow').textContent =
        `${currentNote.subjectCode} · Semester ${currentNote.semester} · ${currentNote.noteType}`;
      document.getElementById('note-title').textContent = currentNote.title;
      document.getElementById('note-topic').textContent = currentNote.topic;

      // Download link (authenticated via session cookie)
      const downloadBtn = document.getElementById('download-btn');
      downloadBtn.href = `/api/notes/${encodeURIComponent(currentNote.id)}/download`;
      downloadBtn.classList.remove('hidden');

      // Refresh download count slightly after clicking download
      downloadBtn.onclick = () => {
        setTimeout(() => loadNote(), 1200);
      };

      // Delete button only for owner or ADMIN
      const canDelete = currentNote.uploaderId === user.id || user.role === 'ADMIN';
      const deleteBtn = document.getElementById('delete-btn');
      if (canDelete) {
        deleteBtn.classList.remove('hidden');
        deleteBtn.onclick = async () => {
          if (!confirm('Delete this note permanently? This also removes the uploaded file.')) return;
          try {
            await NoteNestAPI.request(`/api/notes/${encodeURIComponent(currentNote.id)}`, {
              method: 'DELETE'
            });
            NoteNestUI.showToast('Note deleted.', 'success');
            setTimeout(() => { window.location.href = '/dashboard.html'; }, 500);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        };
      }

      // Authenticated inline preview (same-origin cookie sent automatically!)
      const stage = document.getElementById('preview-stage');
      const previewUrl = `/api/notes/${encodeURIComponent(currentNote.id)}/preview`;
      if (currentNote.mimeType === 'application/pdf') {
        stage.innerHTML = `<iframe class="preview-frame" src="${previewUrl}" title="PDF Preview of ${NoteNestUI.escapeHtml(currentNote.title)}"></iframe>`;
      } else {
        stage.innerHTML = `<img class="preview-image" src="${previewUrl}" alt="${NoteNestUI.escapeHtml(currentNote.title)}">`;
      }

      // Metadata sidebar (escaped!)
      const statusBadge = currentNote.status === 'ACTIVE'
        ? '<span class="badge badge-success">Active</span>'
        : '<span class="badge badge-danger">Hidden</span>';

      document.getElementById('meta-list').innerHTML = `
        <div class="meta-item"><span class="meta-key">Subject</span><span class="meta-val">${NoteNestUI.escapeHtml(currentNote.subjectName)}</span></div>
        <div class="meta-item"><span class="meta-key">Code</span><span class="meta-val font-mono text-gold">${NoteNestUI.escapeHtml(currentNote.subjectCode)}</span></div>
        <div class="meta-item"><span class="meta-key">Semester</span><span class="meta-val">Semester ${NoteNestUI.escapeHtml(currentNote.semester)}</span></div>
        <div class="meta-item"><span class="meta-key">Uploaded By</span><span class="meta-val">${NoteNestUI.escapeHtml(currentNote.uploaderName)}</span></div>
        <div class="meta-item"><span class="meta-key">Uploaded On</span><span class="meta-val">${NoteNestUI.escapeHtml(NoteNestUI.formatDate(currentNote.createdAt))}</span></div>
        <div class="meta-item"><span class="meta-key">File</span><span class="meta-val font-mono" style="font-size:0.78rem;">${NoteNestUI.escapeHtml(currentNote.originalFilename)}</span></div>
        <div class="meta-item"><span class="meta-key">Size</span><span class="meta-val font-mono">${NoteNestUI.escapeHtml(NoteNestUI.formatBytes(currentNote.fileSize))}</span></div>
        <div class="meta-item"><span class="meta-key">Downloads</span><span class="meta-val font-mono">${NoteNestUI.escapeHtml(currentNote.downloadCount)}</span></div>
        <div class="meta-item"><span class="meta-key">Status</span><span class="meta-val">${statusBadge}</span></div>
      `;

      const descEl = document.getElementById('note-description');
      descEl.textContent = currentNote.description || 'No additional description provided.';

      // Rating summary
      const avg = Number(currentNote.averageRating || 0).toFixed(1);
      document.getElementById('rating-summary').textContent =
        `${avg} / 5 (${currentNote.ratingCount} review${currentNote.ratingCount === 1 ? '' : 's'})`;

      // Show rating form OR self-rating notice
      const isOwner = currentNote.uploaderId === user.id;
      document.getElementById('self-rating-notice').classList.toggle('hidden', !isOwner);
      document.getElementById('rating-form').classList.toggle('hidden', isOwner);
      if (!isOwner) renderStarPicker(selectedStars);

      contentBox.classList.remove('hidden');
    } catch (err) {
      errBox.className = 'alert alert-danger';
      errBox.textContent = err.message || 'Could not load this note.';
    }
  }

  async function loadReviews() {
    const listEl = document.getElementById('reviews-list');
    try {
      const reviews = await NoteNestAPI.request(`/api/notes/${encodeURIComponent(noteId)}/ratings`);
      // Pre-fill current user's existing review if present
      const mine = reviews.find(r => r.userId === user.id);
      if (mine && selectedStars === 0) {
        selectedStars = mine.stars;
        document.getElementById('review-text').value = mine.reviewText || '';
        document.getElementById('rating-submit').textContent = 'Update Review';
        renderStarPicker(selectedStars);
      }

      if (!reviews.length) {
        listEl.innerHTML = `<p class="text-muted text-sm">No reviews yet. Be the first student to rate this note.</p>`;
        return;
      }

      listEl.innerHTML = reviews.map(r => {
        const canRemove = r.userId === user.id || user.role === 'ADMIN';
        return `
          <div class="review-item">
            <div class="review-head">
              <div>
                <span class="review-author">${NoteNestUI.escapeHtml(r.userName)}</span>
                <span class="review-date">&middot; ${NoteNestUI.escapeHtml(NoteNestUI.formatDate(r.updatedAt))}</span>
              </div>
              <div class="flex-gap">
                ${NoteNestUI.renderStars(r.stars)}
                ${canRemove ? `<button type="button" class="btn btn-ghost btn-sm" data-delete-review="${NoteNestUI.escapeHtml(r.id)}">Remove</button>` : ''}
              </div>
            </div>
            ${r.reviewText ? `<p class="review-text">${NoteNestUI.escapeHtml(r.reviewText)}</p>` : ''}
          </div>
        `;
      }).join('');

      listEl.querySelectorAll('[data-delete-review]').forEach(btn => {
        btn.addEventListener('click', async () => {
          const rid = btn.getAttribute('data-delete-review');
          try {
            await NoteNestAPI.request(`/api/notes/${encodeURIComponent(noteId)}/ratings/${encodeURIComponent(rid)}`, {
              method: 'DELETE'
            });
            NoteNestUI.showToast('Review deleted.', 'success');
            selectedStars = 0;
            document.getElementById('review-text').value = '';
            document.getElementById('rating-submit').textContent = 'Submit Review';
            await Promise.all([loadNote(), loadReviews()]);
          } catch (err) {
            NoteNestUI.showToast(err.message, 'error');
          }
        });
      });
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-danger">${NoteNestUI.escapeHtml(err.message)}</div>`;
    }
  }

  document.getElementById('rating-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    if (selectedStars < 1 || selectedStars > 5) {
      NoteNestUI.showToast('Please select between 1 and 5 stars.', 'error');
      return;
    }
    const btn = document.getElementById('rating-submit');
    btn.disabled = true;
    try {
      await NoteNestAPI.request(`/api/notes/${encodeURIComponent(noteId)}/ratings`, {
        method: 'POST',
        body: {
          stars: selectedStars,
          reviewText: document.getElementById('review-text').value.trim()
        }
      });
      NoteNestUI.showToast('Your review has been saved.', 'success');
      await Promise.all([loadNote(), loadReviews()]);
    } catch (err) {
      NoteNestUI.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  await loadNote();
  if (currentNote) {
    await loadReviews();
  }
})();
