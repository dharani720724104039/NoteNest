/* ============================================================
   NoteNest — Shared API Client (Session + CSRF Aware)
   ============================================================ */

const NoteNestAPI = (() => {
  let cachedUser = undefined;

  function getCookie(name) {
    const escaped = name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const match = document.cookie.match(new RegExp('(?:^|;\\s*)' + escaped + '=([^;]*)'));
    return match ? decodeURIComponent(match[1]) : null;
  }

  async function ensureCsrfToken() {
    let token = getCookie('XSRF-TOKEN');
    if (token) return token;

    const res = await fetch('/api/auth/csrf', {
      method: 'GET',
      credentials: 'same-origin',
      headers: { 'Accept': 'application/json' }
    });
    if (!res.ok) {
      throw new Error('Could not initialize security token. Please refresh the page.');
    }
    const data = await res.json();
    return getCookie('XSRF-TOKEN') || data.token;
  }

  async function request(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const isMutating = ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method);
    const headers = new Headers(options.headers || {});
    headers.set('Accept', 'application/json');

    let body = options.body;
    if (body && !(body instanceof FormData) && typeof body !== 'string') {
      headers.set('Content-Type', 'application/json');
      body = JSON.stringify(body);
    }

    if (isMutating) {
      const csrfToken = await ensureCsrfToken();
      if (csrfToken) {
        headers.set('X-XSRF-TOKEN', csrfToken);
      }
    }

    const res = await fetch(url, {
      ...options,
      method,
      headers,
      body,
      credentials: 'same-origin'
    });

    if (res.status === 204) {
      return null;
    }

    const contentType = res.headers.get('content-type') || '';
    const payload = contentType.includes('application/json')
      ? await res.json()
      : null;

    if (!res.ok) {
      const err = new Error(
        (payload && payload.message) || `Request failed (${res.status}).`
      );
      err.status = res.status;
      err.error = payload && payload.error;
      err.fieldErrors = payload && payload.fieldErrors;
      err.details = payload && payload.details;
      throw err;
    }

    return payload;
  }

  async function getCurrentUser(forceRefresh = false) {
    if (!forceRefresh && cachedUser !== undefined) {
      return cachedUser;
    }
    try {
      cachedUser = await request('/api/auth/me');
      return cachedUser;
    } catch (err) {
      if (err.status === 401 || err.status === 403) {
        cachedUser = null;
        return null;
      }
      throw err;
    }
  }

  function clearUserCache() {
    cachedUser = undefined;
  }

  async function requireAuth() {
    const user = await getCurrentUser(true);
    if (!user) {
      const next = encodeURIComponent(window.location.pathname + window.location.search);
      window.location.replace(`/login.html?next=${next}`);
      return null;
    }
    return user;
  }

  async function requireAdmin() {
    const user = await requireAuth();
    if (!user) return null;
    if (user.role !== 'ADMIN') {
      window.location.replace('/dashboard.html?denied=admin');
      return null;
    }
    return user;
  }

  async function logout() {
    await request('/api/auth/logout', { method: 'POST' });
    clearUserCache();
    window.location.href = '/login.html?loggedOut=1';
  }

  return {
    request,
    ensureCsrfToken,
    getCurrentUser,
    clearUserCache,
    requireAuth,
    requireAdmin,
    logout
  };
})();
