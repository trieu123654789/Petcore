const API_BASE = '/api';

const AdminApp = {
  getToken() {
    return localStorage.getItem('petcore_token');
  },

  setToken(token) {
    localStorage.setItem('petcore_token', token);
  },

  getUser() {
    const raw = localStorage.getItem('petcore_user');
    if (raw) return JSON.parse(raw);
    const raw2 = localStorage.getItem('admin_user');
    return raw2 ? JSON.parse(raw2) : null;
  },

  setUser(user) {
    localStorage.setItem('petcore_user', JSON.stringify(user));
  },

  logout() {
    localStorage.removeItem('petcore_token');
    localStorage.removeItem('petcore_user');
    localStorage.removeItem('admin_user');
    localStorage.removeItem('admin_token');
    document.cookie = 'petcore_token=; path=/; max-age=0';
    document.cookie = 'admin_token=; path=/; max-age=0';
    window.location.href = '/index.html';
  },

  checkAuth() {
    const token = this.getToken();
    if (!token) {
      window.location.href = '/login.html?redirect=/admin/dashboard';
      return false;
    }
    const user = this.getUser();
    if (!user || user.role !== 'ADMIN') {
      window.location.href = '/index.html';
      return false;
    }
    return true;
  },

  async api(endpoint, options = {}) {
    const token = this.getToken();
    const headers = { 'Content-Type': 'application/json', ...options.headers };
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const res = await fetch(`${API_BASE}${endpoint}`, { ...options, headers });
    const data = await res.json();
    if (!res.ok && (res.status === 401 || res.status === 403)) {
      this.logout();
      return null;
    }
    return data;
  },

  async login(email, password) {
    const res = await fetch(`${API_BASE}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password })
    });
    const data = await res.json();
    if (data.success) {
      this.setToken(data.data.token);
      this.setUser({ email: data.data.email, fullName: data.data.fullName, role: data.data.role });
    }
    return data;
  },

  formatCurrency(amount) {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount);
  },

  formatDate(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('vi-VN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' });
  },

  formatDateShort(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return d.toLocaleDateString('vi-VN', { year: 'numeric', month: '2-digit', day: '2-digit' });
  },

  statusBadge(status) {
    const cls = (status || '').toLowerCase();
    return `<span class="badge badge-${cls}">${status}</span>`;
  },

  showAlert(container, msg, type = 'error') {
    container.innerHTML = `<div class="alert alert-${type}">${msg}</div>`;
    setTimeout(() => { container.innerHTML = ''; }, 4000);
  },

  confirm(msg) {
    return new Promise((resolve) => {
      if (confirm(msg)) resolve(true);
      else resolve(false);
    });
  }
};

function initSidebar() {
  if (!AdminApp.checkAuth()) return;

  const toggle = document.querySelector('.mobile-toggle');
  const sidebar = document.querySelector('.sidebar');
  const overlay = document.querySelector('.sidebar-overlay');
  if (toggle && sidebar) {
    toggle.addEventListener('click', () => {
      sidebar.classList.toggle('open');
      if (overlay) overlay.classList.toggle('show');
    });
    if (overlay) {
      overlay.addEventListener('click', () => {
        sidebar.classList.remove('open');
        overlay.classList.remove('show');
      });
    }
  }
  const user = AdminApp.getUser();
  if (user) {
    const avatarEl = document.querySelector('.admin-name');
    const avatarCircle = document.querySelector('.avatar-circle');
    if (avatarEl) avatarEl.textContent = user.fullName || user.email;
    if (avatarCircle) avatarCircle.textContent = (user.fullName || user.email || 'A').charAt(0).toUpperCase();
  }
  const logoutBtn = document.getElementById('logoutBtn');
  if (logoutBtn) {
    logoutBtn.addEventListener('click', (e) => {
      e.preventDefault();
      AdminApp.logout();
    });
  }
}

document.addEventListener('DOMContentLoaded', initSidebar);
