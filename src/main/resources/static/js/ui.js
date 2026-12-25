/* ============================================================
   NoteNest — Shared UI Components, Icons & XSS Safety
   ============================================================ */

const NoteNestUI = (() => {
  const ICONS = {
    crest: `<svg viewBox="0 0 36 36" width="32" height="32" fill="none" stroke="currentColor" stroke-width="1.4" aria-hidden="true">
      <rect x="7" y="8" width="16" height="21" rx="1.5" opacity="0.55"/>
      <rect x="13" y="6" width="16" height="21" rx="1.5" fill="#0B0B0D"/>
      <path d="M18 12h6M18 16h6M18 20h4" stroke-linecap="round"/>
      <path d="M21 2l2 2.2L21 6.4 19 4.2 21 2z" fill="currentColor" stroke="none"/>
    </svg>`,
    search: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>`,
    upload: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 16V4m0 0l-4 4m4-4l4 4"/><path d="M4 17v2a2 2 0 002 2h12a2 2 0 002-2v-2"/></svg>`,
    download: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 4v12m0 0l-4-4m4 4l4-4"/><path d="M4 17v2a2 2 0 002 2h12a2 2 0 002-2v-2"/></svg>`,
    starFill: `<svg viewBox="0 0 24 24" fill="currentColor"><path d="M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.4l-5.8 3.1 1.1-6.5-4.7-4.6 6.5-.9L12 2.6z"/></svg>`,
    starEmpty: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><path d="M12 2.6l2.9 5.9 6.5.9-4.7 4.6 1.1 6.5L12 17.4l-5.8 3.1 1.1-6.5-4.7-4.6 6.5-.9L12 2.6z"/></svg>`,
    shield: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"><path d="M12 3l7 3v6c0 4.5-3 7.8-7 9-4-1.2-7-4.5-7-9V6l7-3z"/><path d="M9 12l2 2 4-4" stroke-linecap="round"/></svg>`,
    check: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6L9 17l-5-5"/></svg>`,
    alert: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 8v4m0 4h.01"/></svg>`,
    file: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"><path d="M14 2H7a2 2 0 00-2 2v16a2 2 0 002 2h10a2 2 0 002-2V7l-5-5z"/><path d="M14 2v5h5"/></svg>`,
    lock: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V8a4 4 0 018 0v3"/></svg>`,
    menu: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h16"/></svg>`,
    plus: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>`,
    trash: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/></svg>`,
    arrowRight: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14m-5-5l5 5-5 5"/></svg>`,
    award: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6"><circle cx="12" cy="9" r="6"/><path d="M9 14.5L7.5 22l4.5-2.5L16.5 22 15 14.5"/></svg>`,
    eye: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2.2 12S5.8 5.5 12 5.5 21.8 12 21.8 12 18.2 18.5 12 18.5 2.2 12 2.2 12z"/><circle cx="12" cy="12" r="3"/></svg>`,
    eyeOff: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 3l18 18"/><path d="M10.6 6.2A9.9 9.9 0 0112 6c6.2 0 9.8 6 9.8 6a17.5 17.5 0 01-3.1 4.1"/><path d="M6.4 6.6A17.7 17.7 0 002.2 12s3.6 6.5 9.8 6.5c1.6 0 3.1-.4 4.4-1"/><path d="M9.9 9.9a3 3 0 004.2 4.2"/></svg>`
  };

  function escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function initials(name) {
    if (!name) return 'N';
    return name.trim().split(/\s+/).slice(0, 2).map(p => p[0]).join('').toUpperCase();
  }

  function formatBytes(bytes) {
    if (!bytes || bytes < 1024) return `${bytes || 0} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  function formatDate(iso) {
    if (!iso) return '—';
    try {
      return new Date(iso).toLocaleDateString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric'
      });
    } catch {
      return '—';
    }
  }

  function renderStars(avg) {
    const rounded = Math.round(Number(avg) || 0);
    let html = '<span class="star-row" aria-label="Rating ' + escapeHtml(Number(avg || 0).toFixed(1)) + ' out of 5">';
    for (let i = 1; i <= 5; i++) {
      html += `<span style="color:${i <= rounded ? 'var(--gold)' : 'var(--text-dim)'}">${i <= rounded ? ICONS.starFill : ICONS.starEmpty}</span>`;
    }
    html += '</span>';
    return html;
  }

  function ensureToastContainer() {
    let container = document.getElementById('toast-container');
    if (!container) {
      container = document.createElement('div');
      container.id = 'toast-container';
      container.className = 'toast-container';
      container.setAttribute('aria-live', 'polite');
      document.body.appendChild(container);
    }
    return container;
  }

  function showToast(message, type = 'info') {
    const container = ensureToastContainer();
    const toast = document.createElement('div');
    toast.className = `toast toast-${type}`;
    const icon = type === 'success' ? ICONS.check : type === 'error' ? ICONS.alert : ICONS.award;
    toast.innerHTML = `<span style="width:16px;height:16px;flex-shrink:0;color:${type === 'success' ? 'var(--success)' : type === 'error' ? 'var(--danger)' : 'var(--gold)'}">${icon}</span><span>${escapeHtml(message)}</span>`;
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transition = 'opacity 220ms ease';
      setTimeout(() => toast.remove(), 240);
    }, 3800);
  }

  function renderNavbar(activeKey, user) {
    const mount = document.getElementById('navbar-mount');
    if (!mount) return;

    const navItems = user
      ? [
          { key: 'dashboard', label: 'Archive', href: '/dashboard.html' },
          { key: 'upload', label: 'Contribute', href: '/upload.html' },
          { key: 'requests', label: 'Requests', href: '/requests.html' },
          { key: 'profile', label: 'Profile', href: '/profile.html' },
          ...(user.role === 'ADMIN' ? [{ key: 'admin', label: 'Admin', href: '/admin.html' }] : [])
        ]
      : [
          { key: 'home', label: 'Overview', href: '/index.html' },
          { key: 'subjects', label: 'Disciplines', href: '/index.html#subjects' },
          { key: 'standards', label: 'Standards', href: '/index.html#standards' }
        ];

    const linksHtml = navItems.map(item =>
      `<li><a class="nav-link${activeKey === item.key ? ' active' : ''}" href="${item.href}">${escapeHtml(item.label)}</a></li>`
    ).join('');

    const actionsHtml = user
      ? `
        <a href="/profile.html" class="nav-user-pill" title="View profile">
          <span class="nav-avatar">${escapeHtml(initials(user.fullName))}</span>
          <span>${escapeHtml(user.fullName.split(' ')[0])}</span>
          <span class="nav-score">${escapeHtml(user.contributionScore)} pts</span>
        </a>
        <button type="button" class="btn btn-ghost btn-sm" id="nav-logout-btn">Sign Out</button>
      `
      : `
        <a class="btn btn-ghost btn-sm" href="/login.html">Sign In</a>
        <a class="btn btn-gold btn-sm" href="/register.html">Join NoteNest</a>
      `;

    mount.innerHTML = `
      <header class="navbar">
        <div class="container navbar-inner">
          <a href="${user ? '/dashboard.html' : '/index.html'}" class="brand">
            <span class="brand-mark">${ICONS.crest}</span>
            <span class="brand-text">
              <span class="brand-name">NoteNest</span>
              <span class="brand-tag">Academic Exchange</span>
            </span>
          </a>

          <button type="button" class="nav-toggle" id="nav-toggle-btn" aria-label="Toggle navigation">
            ${ICONS.menu}
          </button>

          <div class="nav-menu" id="nav-menu">
            <ul class="nav-links">${linksHtml}</ul>
            <div class="nav-actions">${actionsHtml}</div>
          </div>
        </div>
      </header>
    `;

    const toggle = document.getElementById('nav-toggle-btn');
    const menu = document.getElementById('nav-menu');
    if (toggle && menu) {
      toggle.addEventListener('click', () => menu.classList.toggle('open'));
    }

    const logoutBtn = document.getElementById('nav-logout-btn');
    if (logoutBtn) {
      logoutBtn.addEventListener('click', async () => {
        try {
          await NoteNestAPI.logout();
        } catch (err) {
          showToast(err.message || 'Sign out failed.', 'error');
        }
      });
    }
  }

  function renderFooter() {
    const mount = document.getElementById('footer-mount');
    if (!mount) return;
    mount.innerHTML = `
      <footer class="footer">
        <div class="container">
          <div class="footer-grid">
            <div>
              <div class="brand">
                <span class="brand-mark">${ICONS.crest}</span>
                <span class="brand-text">
                  <span class="brand-name">NoteNest</span>
                  <span class="brand-tag">Academic Exchange</span>
                </span>
              </div>
              <p class="text-muted text-sm mt-2" style="max-width:340px;">
                A curated university exchange for lecture PDFs and handwritten study folios,
                protected by SHA-256 duplicate verification and session-backed security.
              </p>
            </div>
            <div>
              <div class="footer-heading">Platform</div>
              <ul class="footer-links">
                <li><a href="/dashboard.html">Browse Archive</a></li>
                <li><a href="/upload.html">Contribute Notes</a></li>
                <li><a href="/requests.html">Material Requests</a></li>
                <li><a href="/profile.html">Scholar Profile</a></li>
              </ul>
            </div>
            <div>
              <div class="footer-heading">Integrity</div>
              <ul class="footer-links">
                <li>BCrypt Password Protection</li>
                <li>CSRF &amp; Session Guarded APIs</li>
                <li>10 MB Magic-Byte Verified Uploads</li>
                <li>SHA-256 Duplicate Prevention</li>
              </ul>
            </div>
          </div>
          <div class="footer-bottom">
            <span>&copy; ${new Date().getFullYear()} NoteNest &mdash; Smart Notes Exchange Platform.</span>
            <span class="font-mono" style="color:var(--gold);font-size:0.74rem;">BUILT FOR SCHOLARS</span>
          </div>
        </div>
      </footer>
    `;
  }

  function populateSubjectSelect(selectEl, subjects, placeholder = 'All subjects', includeOther = false) {
    if (!selectEl) return;
    let html = `<option value="">${escapeHtml(placeholder)}</option>` +
      subjects.map(s =>
        `<option value="${escapeHtml(s.id)}">${escapeHtml(s.code)} — ${escapeHtml(s.name)} (Sem ${escapeHtml(s.semester)})</option>`
      ).join('');
    if (includeOther) {
      html += `<option value="__OTHER__">Other</option>`;
    }
    selectEl.innerHTML = html;
  }

  function bindPasswordToggles(root = document) {
    root.querySelectorAll('.password-toggle[data-target]').forEach(btn => {
      if (btn.dataset.bound === '1') return;
      btn.dataset.bound = '1';
      btn.innerHTML = ICONS.eye;
      btn.setAttribute('aria-label', 'Show password');
      btn.setAttribute('aria-pressed', 'false');

      btn.addEventListener('click', (e) => {
        e.preventDefault();
        const targetId = btn.getAttribute('data-target');
        const input = document.getElementById(targetId);
        if (!input) return;

        const isHidden = input.type === 'password';
        input.type = isHidden ? 'text' : 'password';
        btn.innerHTML = isHidden ? ICONS.eyeOff : ICONS.eye;
        btn.setAttribute('aria-label', isHidden ? 'Hide password' : 'Show password');
        btn.setAttribute('aria-pressed', isHidden ? 'true' : 'false');
      });
    });
  }

  function renderNoteCard(note) {
    const typeBadge = note.noteType === 'PDF'
      ? '<span class="badge badge-gold">PDF</span>'
      : '<span class="badge badge-info">Handwritten</span>';

    const avg = Number(note.averageRating || 0).toFixed(1);
    return `
      <a href="/note-detail.html?id=${encodeURIComponent(note.id)}" class="note-card">
        <div class="note-card-top">
          <span class="subject-code">${escapeHtml(note.subjectCode)} &middot; SEM ${escapeHtml(note.semester)}</span>
          ${typeBadge}
        </div>
        <h3 class="note-card-title">${escapeHtml(note.title)}</h3>
        <p class="note-card-topic">${escapeHtml(note.topic)}</p>
        <p class="note-card-subject">${escapeHtml(note.subjectName)}</p>
        <div class="note-card-footer">
          <span>${escapeHtml(note.uploaderName)}</span>
          <span class="note-stats">
            <span class="note-stat" title="Average rating">${ICONS.starFill}${escapeHtml(avg)}</span>
            <span class="note-stat" title="Downloads">${ICONS.download}${escapeHtml(note.downloadCount)}</span>
          </span>
        </div>
      </a>
    `;
  }

  function setFieldErrors(fieldErrors) {
    document.querySelectorAll('[data-error-for]').forEach(el => {
      el.textContent = '';
    });
    if (!fieldErrors) return;
    Object.entries(fieldErrors).forEach(([field, msg]) => {
      const target = document.querySelector(`[data-error-for="${field}"]`);
      if (target) target.textContent = msg;
    });
  }

  return {
    ICONS,
    escapeHtml,
    initials,
    formatBytes,
    formatDate,
    renderStars,
    showToast,
    renderNavbar,
    renderFooter,
    populateSubjectSelect,
    bindPasswordToggles,
    renderNoteCard,
    setFieldErrors
  };
})();
