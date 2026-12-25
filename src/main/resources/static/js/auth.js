/* ============================================================
   NoteNest — Login & Registration Handlers
   ============================================================ */

(async function initAuth() {
  const existingUser = await NoteNestAPI.getCurrentUser();
  if (existingUser) {
    window.location.replace('/dashboard.html');
    return;
  }

  NoteNestUI.renderNavbar('', null);
  NoteNestUI.bindPasswordToggles();
  // Pre-warm CSRF cookie for clean first submission
  try { await NoteNestAPI.ensureCsrfToken(); } catch {}

  const alertBox = document.getElementById('auth-alert');
  const params = new URLSearchParams(window.location.search);

  function showAlert(message, type = 'danger') {
    if (!alertBox) return;
    alertBox.className = `alert alert-${type}`;
    const icon = type === 'success' ? NoteNestUI.ICONS.check : NoteNestUI.ICONS.alert;
    alertBox.innerHTML = `${icon}<span>${NoteNestUI.escapeHtml(message)}</span>`;
  }

  if (params.get('loggedOut') === '1') {
    showAlert('You have been signed out securely.', 'success');
  } else if (params.get('registered') === '1') {
    showAlert('Account created successfully. Please sign in to continue.', 'success');
  }

  const loginForm = document.getElementById('login-form');
  if (loginForm) {
    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      NoteNestUI.setFieldErrors(null);
      alertBox.className = 'hidden';

      const btn = document.getElementById('login-submit');
      btn.disabled = true;
      btn.textContent = 'Signing in...';

      try {
        await NoteNestAPI.request('/api/auth/login', {
          method: 'POST',
          body: {
            email: document.getElementById('email').value.trim(),
            password: document.getElementById('password').value
          }
        });
        NoteNestAPI.clearUserCache();
        const nextUrl = params.get('next');
        const safeNext = nextUrl && nextUrl.startsWith('/') && !nextUrl.startsWith('//')
          ? nextUrl : '/dashboard.html';
        window.location.href = safeNext;
      } catch (err) {
        NoteNestUI.setFieldErrors(err.fieldErrors);
        showAlert(err.message || 'Sign in failed. Please check your credentials.', 'danger');
        btn.disabled = false;
        btn.textContent = 'Sign In';
      }
    });
  }

  const registerForm = document.getElementById('register-form');
  if (registerForm) {
    registerForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      NoteNestUI.setFieldErrors(null);
      alertBox.className = 'hidden';

      const btn = document.getElementById('register-submit');
      btn.disabled = true;
      btn.textContent = 'Creating account...';

      try {
        await NoteNestAPI.request('/api/auth/register', {
          method: 'POST',
          body: {
            fullName: document.getElementById('fullName').value.trim(),
            email: document.getElementById('email').value.trim(),
            department: document.getElementById('department').value.trim(),
            semester: Number(document.getElementById('semester').value),
            password: document.getElementById('password').value
          }
        });
        window.location.href = '/login.html?registered=1';
      } catch (err) {
        NoteNestUI.setFieldErrors(err.fieldErrors);
        showAlert(err.message || 'Registration failed. Please check your inputs.', 'danger');
        btn.disabled = false;
        btn.textContent = 'Create Student Account';
      }
    });
  }
})();
