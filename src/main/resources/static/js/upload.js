/* ============================================================
   NoteNest — Upload & Duplicate Detection Controller
   ============================================================ */

(async function initUpload() {
  const user = await NoteNestAPI.requireAuth();
  if (!user) return;

  NoteNestUI.renderNavbar('upload', user);
  NoteNestUI.renderFooter();

  const subjectSelect = document.getElementById('subjectId');
  const customSubjectGroup = document.getElementById('custom-subject-group');
  const customSubjectInput = document.getElementById('customSubjectName');
  const semesterSelect = document.getElementById('semester');
  const noteTypeSelect = document.getElementById('noteType');
  const dropzone = document.getElementById('dropzone');
  const fileInput = document.getElementById('file-input');
  const selectedBox = document.getElementById('selected-file-box');
  const alertBox = document.getElementById('upload-alert');

  const MAX_BYTES = 10 * 1024 * 1024;
  const ALLOWED_EXT = ['pdf', 'jpg', 'jpeg', 'png', 'webp'];
  let selectedFile = null;

  semesterSelect.value = String(user.semester || 4);

  let subjectsList = [];
  try {
    subjectsList = await NoteNestAPI.request('/api/subjects');
    NoteNestUI.populateSubjectSelect(subjectSelect, subjectsList, 'Select subject...', true);
  } catch (err) {
    NoteNestUI.showToast(err.message || 'Could not load subjects.', 'error');
  }

  // Toggle "Enter Subject Name" when "Other" is chosen & sync semester for existing subjects
  subjectSelect.addEventListener('change', () => {
    const isOther = subjectSelect.value === '__OTHER__';
    customSubjectGroup.classList.toggle('hidden', !isOther);
    customSubjectInput.required = isOther;
    if (isOther) {
      customSubjectInput.focus();
    } else {
      customSubjectInput.value = '';
      const match = subjectsList.find(s => String(s.id) === subjectSelect.value);
      if (match) semesterSelect.value = String(match.semester);
    }
  });

  function showAlert(html, type = 'danger') {
    alertBox.className = `alert alert-${type}`;
    alertBox.innerHTML = html;
    alertBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  function handlePickedFile(file) {
    alertBox.className = 'hidden';
    if (!file) return;

    const ext = (file.name.split('.').pop() || '').toLowerCase();
    if (!ALLOWED_EXT.includes(ext)) {
      showAlert(`${NoteNestUI.ICONS.alert}<span>Only PDF, JPG, JPEG, PNG, and WEBP files are accepted.</span>`, 'danger');
      fileInput.value = '';
      return;
    }
    if (file.size > MAX_BYTES) {
      showAlert(`${NoteNestUI.ICONS.alert}<span>File is ${NoteNestUI.escapeHtml(NoteNestUI.formatBytes(file.size))}. Maximum allowed size is <strong>10 MB</strong>.</span>`, 'danger');
      fileInput.value = '';
      return;
    }

    selectedFile = file;
    noteTypeSelect.value = ext === 'pdf' ? 'PDF' : 'HANDWRITTEN';

    selectedBox.className = 'file-preview-pill';
    selectedBox.innerHTML = `
      <div class="flex-gap">
        <span style="width:18px;height:18px;color:var(--gold);">${NoteNestUI.ICONS.file}</span>
        <div>
          <div style="color:var(--text-primary);font-weight:500;">${NoteNestUI.escapeHtml(file.name)}</div>
          <div class="text-sm text-muted font-mono">${NoteNestUI.escapeHtml(NoteNestUI.formatBytes(file.size))}</div>
        </div>
      </div>
      <button type="button" class="btn btn-ghost btn-sm" id="clear-file-btn">Remove</button>
    `;
    document.getElementById('clear-file-btn').addEventListener('click', () => {
      selectedFile = null;
      fileInput.value = '';
      selectedBox.className = 'file-preview-pill hidden';
    });
  }

  dropzone.addEventListener('click', () => fileInput.click());
  dropzone.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      fileInput.click();
    }
  });
  fileInput.addEventListener('change', () => handlePickedFile(fileInput.files[0]));

  ['dragenter', 'dragover'].forEach(evt => {
    dropzone.addEventListener(evt, (e) => {
      e.preventDefault();
      dropzone.classList.add('dragover');
    });
  });
  ['dragleave', 'drop'].forEach(evt => {
    dropzone.addEventListener(evt, (e) => {
      e.preventDefault();
      dropzone.classList.remove('dragover');
    });
  });
  dropzone.addEventListener('drop', (e) => {
    if (e.dataTransfer && e.dataTransfer.files.length) {
      handlePickedFile(e.dataTransfer.files[0]);
    }
  });

  document.getElementById('upload-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertBox.className = 'hidden';

    if (!selectedFile) {
      showAlert(`${NoteNestUI.ICONS.alert}<span>Please select or drop a PDF or handwritten note image before uploading.</span>`, 'danger');
      return;
    }
    const isOther = subjectSelect.value === '__OTHER__';
    if (!subjectSelect.value) {
      showAlert(`${NoteNestUI.ICONS.alert}<span>Please choose a subject or select "Other" to enter one.</span>`, 'danger');
      return;
    }
    if (isOther && customSubjectInput.value.trim().length < 2) {
      showAlert(`${NoteNestUI.ICONS.alert}<span>Please enter a subject name (at least 2 characters).</span>`, 'danger');
      customSubjectInput.focus();
      return;
    }

    const formData = new FormData();
    formData.append('file', selectedFile);
    formData.append('title', document.getElementById('title').value.trim());
    formData.append('topic', document.getElementById('topic').value.trim());
    formData.append('description', document.getElementById('description').value.trim());
    formData.append('semester', semesterSelect.value);
    if (isOther) {
      formData.append('customSubjectName', customSubjectInput.value.trim());
    } else {
      formData.append('subjectId', subjectSelect.value);
    }
    formData.append('noteType', noteTypeSelect.value);

    const btn = document.getElementById('upload-submit');
    btn.disabled = true;
    btn.textContent = 'Verifying & Uploading...';

    try {
      const created = await NoteNestAPI.request('/api/notes', {
        method: 'POST',
        body: formData
      });
      NoteNestUI.showToast('Note uploaded! You earned +10 contribution points.', 'success');
      setTimeout(() => {
        window.location.href = `/note-detail.html?id=${encodeURIComponent(created.id)}`;
      }, 650);
    } catch (err) {
      if (err.status === 409 && err.details && err.details.existingNoteId) {
        const d = err.details;
        showAlert(`
          ${NoteNestUI.ICONS.shield}
          <div>
            <strong>Duplicate Note Detected (SHA-256 Match)</strong><br>
            <span>This exact file was already shared as <em>&ldquo;${NoteNestUI.escapeHtml(d.title)}&rdquo;</em> (${NoteNestUI.escapeHtml(d.subjectName)}) by ${NoteNestUI.escapeHtml(d.uploaderName)} on ${NoteNestUI.escapeHtml(NoteNestUI.formatDate(d.uploadedAt))}.</span>
            <div class="mt-1">
              <a class="btn btn-outline-gold btn-sm" href="/note-detail.html?id=${encodeURIComponent(d.existingNoteId)}">View Existing Note</a>
            </div>
          </div>
        `, 'gold');
      } else {
        showAlert(`${NoteNestUI.ICONS.alert}<span>${NoteNestUI.escapeHtml(err.message)}</span>`, 'danger');
      }
      btn.disabled = false;
      btn.textContent = 'Upload & Publish Note';
    }
  });
})();
