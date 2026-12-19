'use strict';

const STATUSES = [
  ['WISHLIST', 'Wishlist'],
  ['APPLIED', 'Applied'],
  ['INTERVIEW', 'Interview'],
  ['OFFER', 'Offer'],
  ['REJECTED', 'Rejected'],
];

const $ = (selector) => document.querySelector(selector);

let token = localStorage.getItem('token');
let username = localStorage.getItem('username');
let applications = [];
let registering = false;
let toastTimer;

/** Builds DOM nodes with textContent only, so user input is never parsed as HTML. */
function el(tag, props = {}, ...children) {
  const node = document.createElement(tag);
  for (const [key, value] of Object.entries(props)) {
    if (key === 'class') node.className = value;
    else if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
    else node.setAttribute(key, value);
  }
  node.append(...children);
  return node;
}

async function api(path, options = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`/api${path}`, { ...options, headers });

  if (res.status === 401 && !path.startsWith('/auth/')) {
    signOut();
    throw new Error('Your session expired. Sign in again.');
  }
  if (res.status === 204) return null;

  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    const details = data.fieldErrors
      ? Object.entries(data.fieldErrors).map(([f, m]) => `${f}: ${m}`).join('. ')
      : '';
    throw new Error([data.message || 'Something went wrong.', details].filter(Boolean).join(' - '));
  }
  return data;
}

function toast(message) {
  const node = $('#toast');
  node.textContent = message;
  node.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { node.hidden = true; }, 4000);
}

/* ---------- auth ---------- */

function setAuthMode(isRegister) {
  registering = isRegister;
  $('#email-row').hidden = !isRegister;
  $('#auth-submit').textContent = isRegister ? 'Create account' : 'Sign in';
  $('#auth-toggle').textContent = isRegister ? 'Have an account? Sign in' : 'New here? Create an account';
  $('#auth-error').textContent = '';
}

$('#auth-toggle').addEventListener('click', () => setAuthMode(!registering));

$('#auth-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const f = event.target.elements;
  const body = { username: f.username.value.trim(), password: f.password.value };
  if (registering) body.email = f.email.value.trim();
  try {
    const data = await api(registering ? '/auth/register' : '/auth/login', {
      method: 'POST',
      body: JSON.stringify(body),
    });
    token = data.token;
    username = data.username;
    localStorage.setItem('token', token);
    localStorage.setItem('username', username);
    event.target.reset();
    render();
  } catch (err) {
    $('#auth-error').textContent = err.message;
  }
});

function signOut() {
  token = null;
  username = null;
  localStorage.removeItem('token');
  localStorage.removeItem('username');
  applications = [];
  render();
}

$('#logout-btn').addEventListener('click', signOut);

/* ---------- board ---------- */

function render() {
  $('#auth').hidden = Boolean(token);
  $('#board-view').hidden = !token;
  if (token) {
    $('#who').textContent = username;
    loadApplications();
  }
}

async function loadApplications() {
  try {
    const page = await api('/applications?size=100');
    applications = page.items;
    renderBoard();
  } catch (err) {
    toast(err.message);
  }
}

function renderBoard() {
  const board = $('#board');
  board.replaceChildren();

  for (const [value, label] of STATUSES) {
    const items = applications.filter((a) => a.status === value);
    const column = el('section', { class: `column s-${value.toLowerCase()}` },
      el('h2', {}, label, el('span', { class: 'count' }, String(items.length))));
    if (items.length === 0) column.append(el('p', { class: 'empty' }, 'No applications here yet.'));
    items.forEach((a) => column.append(card(a)));
    board.append(column);
  }

  const interviews = applications.filter((a) => a.status === 'INTERVIEW').length;
  const offers = applications.filter((a) => a.status === 'OFFER').length;
  $('#summary').textContent = applications.length === 0
    ? 'Add your first application to get started.'
    : `${applications.length} applications, ${interviews} at interview, ${offers} offers`;
}

function card(a) {
  const meta = el('p', { class: 'meta' });
  const parts = [a.location, a.appliedDate ? `Applied ${a.appliedDate}` : null].filter(Boolean);
  meta.append(parts.join(', '));
  if (a.jobUrl && /^https?:\/\//.test(a.jobUrl)) {
    if (parts.length) meta.append(' - ');
    meta.append(el('a', { href: a.jobUrl, target: '_blank', rel: 'noopener noreferrer' }, 'Job posting'));
  }

  const statusSelect = el('select', {
    'aria-label': `Status for ${a.company}`,
    onchange: (e) => saveApplication(a.id, { ...toRequest(a), status: e.target.value }),
  });
  fillStatuses(statusSelect, a.status);

  return el('article', { class: 'card' },
    el('h3', {}, a.company),
    el('p', { class: 'role' }, a.role),
    meta,
    a.notes ? el('p', { class: 'notes' }, a.notes) : '',
    el('div', { class: 'row' },
      statusSelect,
      el('button', { type: 'button', onclick: () => openForm(a) }, 'Edit'),
      el('button', { type: 'button', class: 'danger', onclick: () => removeApplication(a) }, 'Delete')));
}

function toRequest(a) {
  return {
    company: a.company, role: a.role, location: a.location, jobUrl: a.jobUrl,
    status: a.status, appliedDate: a.appliedDate, notes: a.notes,
  };
}

function fillStatuses(select, selected) {
  select.replaceChildren(...STATUSES.map(([value, label]) => {
    const option = el('option', { value }, label);
    option.selected = value === selected;
    return option;
  }));
}

async function saveApplication(id, body) {
  try {
    await api(id ? `/applications/${id}` : '/applications', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(body),
    });
    await loadApplications();
    return true;
  } catch (err) {
    toast(err.message);
    await loadApplications();
    return false;
  }
}

async function removeApplication(a) {
  if (!window.confirm(`Delete your application to ${a.company}?`)) return;
  try {
    await api(`/applications/${a.id}`, { method: 'DELETE' });
    await loadApplications();
  } catch (err) {
    toast(err.message);
  }
}

/* ---------- add / edit dialog ---------- */

function openForm(a) {
  const form = $('#app-form');
  const f = form.elements;
  form.reset();
  fillStatuses(f.status, a ? a.status : 'APPLIED');
  $('#dialog-title').textContent = a ? 'Edit application' : 'Add application';
  $('#form-error').textContent = '';
  f.appId.value = a ? a.id : '';
  f.company.value = a ? a.company : '';
  f.role.value = a ? a.role : '';
  f.location.value = a && a.location ? a.location : '';
  f.jobUrl.value = a && a.jobUrl ? a.jobUrl : '';
  f.appliedDate.value = a && a.appliedDate ? a.appliedDate : '';
  f.notes.value = a && a.notes ? a.notes : '';
  $('#dialog').showModal();
  f.company.focus();
}

$('#add-btn').addEventListener('click', () => openForm(null));
$('#cancel-btn').addEventListener('click', () => $('#dialog').close());

$('#app-form').addEventListener('submit', async (event) => {
  event.preventDefault();
  const f = event.target.elements;
  const body = {
    company: f.company.value.trim(),
    role: f.role.value.trim(),
    location: f.location.value.trim() || null,
    jobUrl: f.jobUrl.value.trim() || null,
    status: f.status.value,
    appliedDate: f.appliedDate.value || null,
    notes: f.notes.value.trim() || null,
  };
  const id = f.appId.value;
  try {
    await api(id ? `/applications/${id}` : '/applications', {
      method: id ? 'PUT' : 'POST',
      body: JSON.stringify(body),
    });
    $('#dialog').close();
    await loadApplications();
  } catch (err) {
    $('#form-error').textContent = err.message;
  }
});

setAuthMode(false);
render();
