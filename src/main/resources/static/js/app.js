/* HireFlow frontend: plain JavaScript, talks to the Spring Boot REST API.
 *
 * How auth works here (the part to know for interviews):
 *  1. Login/register returns a JWT. We store it in localStorage.
 *  2. Every API call adds the header  Authorization: Bearer <token>.
 *  3. If the API ever answers 401, the token is missing/expired -> log out.
 */

const STATUSES = ['APPLIED', 'INTERVIEW', 'OFFER', 'ACCEPTED', 'REJECTED', 'CLOSED'];

const state = {
  page: 0,
  size: 10,
  status: '',
  keyword: '',
  sortBy: 'applicationDate',
  direction: 'desc',
  totalPages: 0,
  currentId: null,
};

const $ = (sel) => document.querySelector(sel);

/* ---------------- Token storage ---------------- */

function getToken() { return localStorage.getItem('hf_token'); }

function saveSession(auth) {
  localStorage.setItem('hf_token', auth.token);
  localStorage.setItem('hf_name', auth.name || auth.email || '');
}

function clearSession() {
  localStorage.removeItem('hf_token');
  localStorage.removeItem('hf_name');
}

/* ---------------- API helper ---------------- */

async function api(path, { method = 'GET', body } = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const token = getToken();
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const res = await fetch(path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  // Token missing/expired on a protected endpoint -> back to login
  if (res.status === 401 && !path.startsWith('/auth/')) {
    logout('Your session expired. Please log in again.');
    throw new Error('Unauthorized');
  }

  if (res.status === 204) return null;

  const text = await res.text();
  let data = null;
  if (text) {
    try { data = JSON.parse(text); } catch { data = { message: text }; }
  }

  if (!res.ok) {
    // Your GlobalExceptionHandler returns { status, message, timestamp }
    throw new Error((data && (data.message || data.error)) || `Request failed (${res.status})`);
  }
  return data;
}

/* ---------------- Helpers ---------------- */

// Escape user-provided text before putting it into HTML (prevents XSS)
function esc(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

// Only allow http(s) links (blocks javascript: URLs)
function safeUrl(url) {
  try {
    const u = new URL(url);
    return u.protocol === 'http:' || u.protocol === 'https:' ? u.href : null;
  } catch { return null; }
}

function formatDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (isNaN(d)) return esc(value);
  if (String(value).length <= 10) {
    return d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
  }
  return d.toLocaleString(undefined, { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

// Today's date as YYYY-MM-DD in the user's own timezone
function localToday() {
  const d = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function badge(status) {
  return `<span class="badge badge-${esc(status)}">${esc(status)}</span>`;
}

let toastTimer;
function toast(message, isError = false) {
  const el = $('#toast');
  el.textContent = message;
  el.classList.toggle('error', isError);
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 3500);
}

function openModal(id) { $('#' + id).hidden = false; }
function closeModal(id) { $('#' + id).hidden = true; }

/* ---------------- Auth ---------------- */

function showAuth() {
  $('#app-view').hidden = true;
  $('#auth-view').hidden = false;
}

function showApp() {
  $('#auth-view').hidden = true;
  $('#app-view').hidden = false;
  $('#user-name').textContent = localStorage.getItem('hf_name') || '';
  refreshAll();
}

function logout(message) {
  clearSession();
  closeModal('modal-add');
  closeModal('modal-detail');
  showAuth();
  if (message) toast(message, true);
}

async function handleLogin(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const auth = await api('/auth/login', {
      method: 'POST',
      body: { email: f.email.value.trim(), password: f.password.value },
    });
    saveSession(auth);
    f.reset();
    showApp();
  } catch (err) { toast(err.message, true); }
}

async function handleRegister(e) {
  e.preventDefault();
  const f = e.target;
  try {
    const auth = await api('/auth/register', {
      method: 'POST',
      body: { name: f.name.value.trim(), email: f.email.value.trim(), password: f.password.value },
    });
    saveSession(auth);
    f.reset();
    showApp();
    toast('Account created. Welcome!');
  } catch (err) { toast(err.message, true); }
}

/* ---------------- Stats ---------------- */

async function loadStats() {
  try {
    const s = await api('/applications/stats');
    const byStatus = s.byStatus || {};
    $('#stats').innerHTML = `
      <div class="stat highlight"><div class="label">Total</div><div class="value">${s.total ?? 0}</div></div>
      <div class="stat highlight"><div class="label">Interviews (7 days)</div><div class="value">${s.upcomingInterviews ?? 0}</div></div>
      ${STATUSES.map((st) => `
        <div class="stat s-${st}"><div class="label">${st}</div><div class="value">${byStatus[st] ?? 0}</div></div>
      `).join('')}
    `;
  } catch (err) {
    if (err.message !== 'Unauthorized') toast('Could not load stats: ' + err.message, true);
  }
}

/* ---------------- Application list ---------------- */

async function loadApplications() {
  const params = new URLSearchParams({
    page: state.page,
    size: state.size,
    sortBy: state.sortBy,
    direction: state.direction,
  });
  if (state.status) params.set('status', state.status);
  if (state.keyword) params.set('keyword', state.keyword);

  try {
    const data = await api('/applications?' + params.toString());
    const apps = data.content || [];
    const page = data.page || { number: 0, totalPages: 1 };
    state.totalPages = page.totalPages;

    $('#app-rows').innerHTML = apps.map((a) => `
      <tr data-id="${esc(a.id)}">
        <td class="company">${esc(a.companyName)}</td>
        <td>${esc(a.jobTitle)}</td>
        <td>${badge(a.status)}</td>
        <td>${formatDate(a.applicationDate)}</td>
        <td>${formatDate(a.interviewDate)}</td>
        <td>${(a.notes || []).length}</td>
      </tr>
    `).join('');

    $('#empty-state').hidden = apps.length > 0;
    const totalPages = Math.max(page.totalPages, 1);
    $('#page-info').textContent = `Page ${page.number + 1} of ${totalPages} · ${page.totalElements ?? apps.length} total`;
    $('#prev-page').disabled = page.number <= 0;
    $('#next-page').disabled = page.number + 1 >= totalPages;
  } catch (err) {
    if (err.message !== 'Unauthorized') toast(err.message, true);
  }
}

function refreshAll() {
  loadStats();
  loadApplications();
}

/* ---------------- Add application ---------------- */

async function handleAdd(e) {
  e.preventDefault();
  const f = e.target;
  const body = {
    companyName: f.companyName.value.trim(),
    jobTitle: f.jobTitle.value.trim(),
  };
  if (f.jobPostUrl.value.trim()) body.jobPostUrl = f.jobPostUrl.value.trim();
  if (f.applicationDate.value) body.applicationDate = f.applicationDate.value;
  if (f.interviewDate.value) body.interviewDate = f.interviewDate.value;

  // Same rule as the backend: no interview before the application date
  if (body.interviewDate && body.applicationDate && body.interviewDate.slice(0, 10) < body.applicationDate) {
    toast('Interview date cannot be before the application date', true);
    return;
  }

  try {
    await api('/applications', { method: 'POST', body });
    f.reset();
    closeModal('modal-add');
    toast('Application added');
    state.page = 0;
    refreshAll();
  } catch (err) { toast(err.message, true); }
}

/* ---------------- Detail view ---------------- */

async function openDetail(id) {
  state.currentId = id;
  try {
    const app = await api('/applications/id/' + encodeURIComponent(id));
    renderDetail(app);
    openModal('modal-detail');
  } catch (err) { toast(err.message, true); }
}

function renderDetail(a) {
  $('#detail-title').innerHTML = `${esc(a.companyName)} · ${esc(a.jobTitle)}`;
  const link = safeUrl(a.jobPostUrl);
  const notes = a.notes || [];

  $('#detail-body').innerHTML = `
    <div class="detail-meta">
      <div><div class="k">Status</div>${badge(a.status)}</div>
      <div><div class="k">Applied on</div>${formatDate(a.applicationDate)}</div>
      <div><div class="k">Interview</div>${formatDate(a.interviewDate)}</div>
      <div><div class="k">Last updated</div>${formatDate(a.updatedAt)}</div>
      <div><div class="k">Job post</div>${link ? `<a href="${esc(link)}" target="_blank" rel="noopener noreferrer">Open link ↗</a>` : '—'}</div>
    </div>

    <div class="detail-section">
      <h3>Move to</h3>
      ${(a.allowedNextStatuses || []).length === 0
        ? '<p class="muted">This application is in a final state. No further status changes.</p>'
        : `<div class="status-actions">
            ${a.allowedNextStatuses.map((s) => `<button class="btn btn-ghost" data-move-to="${esc(s)}">${badge(s)}</button>`).join('')}
           </div>`}
    </div>

    <div class="detail-section">
      <h3>Notes (${notes.length})</h3>
      <ul class="notes">
        ${notes.length === 0 ? '<li class="muted">No notes yet.</li>' : notes.map((n) => `
          <li class="note">
            <div>
              <div class="note-text">${esc(n.content)}</div>
              <div class="note-date">${formatDate(n.createdAt)}</div>
            </div>
            <button class="btn btn-ghost btn-sm" data-delete-note="${esc(n.id)}">Delete</button>
          </li>
        `).join('')}
      </ul>
      <form id="note-form" class="form">
        <textarea name="content" maxlength="2000" placeholder="Add a note (e.g. HR call went well…)" required></textarea>
        <button type="submit" class="btn btn-primary">Add note</button>
      </form>
    </div>

    <div class="detail-section">
      <button id="delete-app" class="btn btn-danger">Delete application</button>
    </div>
  `;
}

async function reloadDetail() {
  const app = await api('/applications/id/' + encodeURIComponent(state.currentId));
  renderDetail(app);
}

async function handleDetailClick(e) {
  const id = state.currentId;

  const moveBtn = e.target.closest('[data-move-to]');
  if (moveBtn) {
    const status = moveBtn.dataset.moveTo;
    try {
      const updated = await api(`/applications/id/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: { status } });
      renderDetail(updated);
      toast('Status updated');
      refreshAll();
    } catch (err) { toast(err.message, true); }
  }

  const noteId = e.target.closest('[data-delete-note]')?.dataset.deleteNote;
  if (noteId) {
    try {
      await api(`/applications/id/${encodeURIComponent(id)}/notes/${encodeURIComponent(noteId)}`, { method: 'DELETE' });
      await reloadDetail();
      toast('Note deleted');
      loadApplications();
    } catch (err) { toast(err.message, true); }
  }

  if (e.target.id === 'delete-app') {
    if (!confirm('Delete this application? This cannot be undone.')) return;
    try {
      await api('/applications/id/' + encodeURIComponent(id), { method: 'DELETE' });
      closeModal('modal-detail');
      toast('Application deleted');
      refreshAll();
    } catch (err) { toast(err.message, true); }
  }
}

async function handleDetailSubmit(e) {
  if (e.target.id !== 'note-form') return;
  e.preventDefault();
  const content = e.target.content.value.trim();
  if (!content) return;
  try {
    const updated = await api(`/applications/id/${encodeURIComponent(state.currentId)}/notes`, { method: 'POST', body: { content } });
    renderDetail(updated);
    toast('Note added');
    loadApplications();
  } catch (err) { toast(err.message, true); }
}

/* ---------------- Wiring ---------------- */

function init() {
  // Status filter options
  $('#filter-status').innerHTML += STATUSES.map((s) => `<option value="${s}">${s}</option>`).join('');

  // Auth tabs
  document.querySelectorAll('.tab').forEach((tab) => {
    tab.addEventListener('click', () => {
      document.querySelectorAll('.tab').forEach((t) => t.classList.toggle('active', t === tab));
      $('#login-form').hidden = tab.dataset.tab !== 'login';
      $('#register-form').hidden = tab.dataset.tab !== 'register';
    });
  });
  $('#login-form').addEventListener('submit', handleLogin);
  $('#register-form').addEventListener('submit', handleRegister);
  $('#logout-btn').addEventListener('click', () => logout());

  // Filters (search is debounced so we don't call the API on every keystroke)
  let searchTimer;
  $('#search').addEventListener('input', (e) => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
      state.keyword = e.target.value.trim();
      state.page = 0;
      loadApplications();
    }, 350);
  });
  $('#filter-status').addEventListener('change', (e) => { state.status = e.target.value; state.page = 0; loadApplications(); });
  $('#sort-by').addEventListener('change', (e) => { state.sortBy = e.target.value; state.page = 0; loadApplications(); });
  $('#sort-dir').addEventListener('change', (e) => { state.direction = e.target.value; state.page = 0; loadApplications(); });

  // Pagination
  $('#prev-page').addEventListener('click', () => { if (state.page > 0) { state.page--; loadApplications(); } });
  $('#next-page').addEventListener('click', () => { if (state.page + 1 < state.totalPages) { state.page++; loadApplications(); } });

  // Table row -> detail
  $('#app-rows').addEventListener('click', (e) => {
    const row = e.target.closest('tr[data-id]');
    if (row) openDetail(row.dataset.id);
  });

  // Add modal
  $('#open-add').addEventListener('click', () => {
    const form = $('#add-form');
    const today = localToday();
    form.applicationDate.value = today;
    form.applicationDate.max = today;              // no future application dates
    form.interviewDate.min = today + 'T00:00';     // interview not before applying
    openModal('modal-add');
  });
  // Keep the interview picker's minimum in sync with the chosen application date
  $('#add-form').applicationDate.addEventListener('change', (e) => {
    $('#add-form').interviewDate.min = e.target.value ? e.target.value + 'T00:00' : '';
  });
  $('#add-form').addEventListener('submit', handleAdd);

  // Detail modal actions
  $('#detail-body').addEventListener('click', handleDetailClick);
  $('#detail-body').addEventListener('submit', handleDetailSubmit);

  // Close buttons + click outside + Escape
  document.querySelectorAll('[data-close]').forEach((btn) =>
    btn.addEventListener('click', () => closeModal(btn.dataset.close)));
  document.querySelectorAll('.modal').forEach((m) =>
    m.addEventListener('click', (e) => { if (e.target === m) m.hidden = true; }));
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') { closeModal('modal-add'); closeModal('modal-detail'); }
  });

  if (getToken()) showApp(); else showAuth();
}

init();
