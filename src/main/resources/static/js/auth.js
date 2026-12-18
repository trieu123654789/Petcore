/**
 * PetCore Auth Utility — js/auth.js
 * Shared authentication module used across all pages.
 */
(function (global) {
  'use strict';

  const API_BASE = '/api';
  const TOKEN_KEY = 'petcore_token';
  const USER_KEY  = 'petcore_user';

  /* ─────────────────── Storage helpers ─────────────────── */
  function getToken()  { return localStorage.getItem(TOKEN_KEY); }
  function getUser()   { try { return JSON.parse(localStorage.getItem(USER_KEY)); } catch { return null; } }
  function setSession(token, user) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    localStorage.setItem('waggy_user', JSON.stringify({ name: user.fullName || user.name, email: user.email }));
    document.cookie = 'petcore_token=' + token + '; path=/; max-age=86400; SameSite=Lax';
  }
  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem('waggy_user');
    document.cookie = 'petcore_token=; path=/; max-age=0';
  }
  function isLoggedIn() { return !!getToken() && !!getUser(); }

  /* ─────────────────── API helpers ─────────────────── */
  async function apiFetch(path, options = {}) {
    const token = getToken();
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (token) headers['Authorization'] = 'Bearer ' + token;
    const res = await fetch(API_BASE + path, { ...options, headers });
    if (res.status === 401) { clearSession(); throw new Error('Phiên đăng nhập đã hết hạn'); }
    return res.json();
  }

  async function login(email, password) {
    const res = await apiFetch('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    });
    if (res && res.success && res.data) {
      const d = res.data;
      setSession(d.token, { userId: d.userId, fullName: d.fullName, email: d.email, role: d.role });
      const params = new URLSearchParams(window.location.search);
      const redirect = params.get('redirect');
      if (d.role === 'ADMIN') {
        window.location.href = '/admin/dashboard';
      } else if (redirect && !redirect.startsWith('/admin')) {
        window.location.href = redirect;
      } else {
        window.location.href = 'index.html';
      }
      return { success: true };
    }
    return { success: false, message: (res && res.message) || 'Đăng nhập thất bại' };
  }

  async function register(fullName, email, password, phone) {
    const res = await apiFetch('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ fullName, email, password, phone })
    });
    if (res && res.success && res.data) {
      const d = res.data;
      setSession(d.token, { userId: d.userId, fullName: d.fullName, email: d.email, role: d.role });
      return { success: true };
    }
    return { success: false, message: (res && res.message) || 'Đăng ký thất bại' };
  }

  function logout() { clearSession(); window.location.href = 'index.html'; }

  function logoutAdmin() { clearSession(); window.location.href = 'index.html'; }

  /* ─────────────────── Auth guard ─────────────────── */
  function requireLogin(redirectUrl) {
    if (!isLoggedIn()) {
      window.location.href = redirectUrl || ('login.html?redirect=' + encodeURIComponent(window.location.pathname));
      return false;
    }
    return true;
  }
  function requireAdmin() {
    const user = getUser();
    if (!isLoggedIn() || !user || user.role !== 'ADMIN') {
      window.location.href = 'index.html';
      return false;
    }
    return true;
  }

  /* ─────────────────── Header state renderer ─────────────────── */
  function renderHeaderAuthState() {
    const user = getUser();
    // Account icon
    const accountBtns = document.querySelectorAll('[data-auth-account]');
    accountBtns.forEach(btn => {
      if (user) {
        btn.href = 'account.html';
        btn.title = user.fullName || 'Tài khoản';
        const icon = btn.querySelector('iconify-icon');
        if (icon) icon.setAttribute('icon', 'healthicons:person');
      } else {
        btn.href = 'login.html';
        btn.title = 'Đăng nhập';
      }
    });

    // Wishlist icon
    const wishBtns = document.querySelectorAll('[data-auth-wishlist]');
    wishBtns.forEach(btn => {
      btn.addEventListener('click', function(e) {
        if (!isLoggedIn()) {
          e.preventDefault();
          e.stopPropagation();
          showAuthToast('Vui lòng đăng nhập để xem danh sách yêu thích', 'login.html?redirect=' + encodeURIComponent(window.location.pathname));
        }
      });
    });

    // Cart icon
    const cartBtns = document.querySelectorAll('[data-auth-cart]');
    cartBtns.forEach(btn => {
      btn.addEventListener('click', function(e) {
        if (!isLoggedIn()) {
          e.preventDefault();
          e.stopPropagation();
          showCartAuthScreen();
        }
      });
    });

    // Dynamic user menu (if exists)
    const userMenuEl = document.getElementById('header-user-menu');
    if (userMenuEl) {
      if (user) {
        userMenuEl.innerHTML = `
          <a href="account.html" class="header-nav-link">${user.fullName ? user.fullName.split(' ')[0] : 'Tài khoản'}</a>`;
      } else {
        userMenuEl.innerHTML = `<a href="login.html" class="header-nav-link">Đăng nhập</a>`;
      }
    }
  }

  /* ─────────────────── Cart auth screen ─────────────────── */
  function showCartAuthScreen() {
    const cartBody = document.querySelector('#offcanvasCart .offcanvas-body');
    if (!cartBody) return;
    cartBody.innerHTML = `
      <div class="text-center py-5" id="cart-auth-screen">
        <div style="width:80px;height:80px;border-radius:50%;background:linear-gradient(135deg,var(--copper-soft),var(--copper));display:flex;align-items:center;justify-content:center;margin:0 auto 1.5rem;font-size:2.5rem;">🛒</div>
        <h5 style="font-family:var(--display-font);font-weight:500;margin-bottom:.5rem;">Giỏ hàng</h5>
        <p style="color:var(--stone);font-size:.9rem;margin-bottom:2rem;">Vui lòng đăng nhập để sử dụng giỏ hàng và mua sắm nhé!</p>
        <a href="login.html?redirect=${encodeURIComponent(window.location.pathname)}" class="waggy-btn waggy-btn-primary w-100">
          <iconify-icon icon="tabler:login" style="margin-right:.4rem;vertical-align:middle;"></iconify-icon>Đăng nhập ngay
        </a>
        <a href="register.html" class="waggy-btn waggy-btn-ghost w-100 mt-2">Tạo tài khoản miễn phí 🐾</a>
      </div>`;
    // Show the offcanvas
    const offcanvas = document.getElementById('offcanvasCart');
    if (offcanvas && window.bootstrap) {
      const bs = bootstrap.Offcanvas.getOrCreateInstance(offcanvas);
      bs.show();
    }
  }

  /* ─────────────────── Auth gate screen (for full pages) ─────────────────── */
  function showLoginGate(container, opts = {}) {
    const {
      icon = '🤖',
      title = 'Tính năng chỉ dành cho thành viên',
      description = 'Đăng nhập để truy cập tính năng này.',
      benefits = [],
      gradientColors = 'linear-gradient(135deg, var(--ink) 0%, #2c2015 60%, #3d2c1e 100%)',
      light = false
    } = opts;

    const benefitsHtml = benefits.map(b => `
      <div style="display:flex;align-items:center;gap:.75rem;padding:.75rem 1rem;background:${light ? 'rgba(184,112,63,.06)' : 'rgba(247,241,230,.06)'};border:1px solid ${light ? 'rgba(184,112,63,.15)' : 'rgba(247,241,230,.1)'};border-radius:12px;backdrop-filter:blur(8px);">
        <span style="font-size:1.3rem;">${b.icon}</span>
        <div>
          <div style="font-weight:600;font-size:.88rem;color:${light ? 'var(--ink)' : 'var(--paper)'};">${b.title}</div>
          <div style="font-size:.78rem;color:${light ? 'var(--stone)' : 'rgba(247,241,230,.55)'};">${b.desc}</div>
        </div>
      </div>`).join('');

    container.innerHTML = `
      <div style="min-height:${light ? 'auto' : '70vh'};display:flex;align-items:center;justify-content:center;padding:${light ? '2rem 1rem' : '3rem 1rem'};">
        <div style="text-align:center;max-width:520px;width:100%;">
          <!-- Animated icon -->
          <div class="auth-gate-icon" style="width:120px;height:120px;border-radius:50%;background:${gradientColors};display:flex;align-items:center;justify-content:center;margin:0 auto 2rem;font-size:3.5rem;box-shadow:0 20px 60px rgba(184,112,63,.25);animation:gatePulse 2s ease-in-out infinite;">
            ${icon}
          </div>
          <h2 style="font-family:var(--display-font);font-size:clamp(1.6rem,3vw,2.2rem);font-weight:500;color:var(--ink);margin-bottom:.75rem;">${title}</h2>
          <p style="color:var(--stone);font-size:1rem;line-height:1.7;margin-bottom:2rem;">${description}</p>
          ${benefits.length ? `<div style="display:flex;flex-direction:column;gap:.75rem;margin-bottom:2.5rem;text-align:left;">${benefitsHtml}</div>` : ''}
          <div style="display:flex;flex-direction:column;gap:.75rem;max-width:320px;margin:0 auto;">
            <a href="login.html?redirect=${encodeURIComponent(window.location.pathname)}" class="waggy-btn waggy-btn-primary" style="padding:.85rem;font-size:1rem;">
              <iconify-icon icon="tabler:login" style="margin-right:.5rem;vertical-align:middle;"></iconify-icon>Đăng nhập để sử dụng
            </a>
            <a href="register.html" class="waggy-btn waggy-btn-ghost" style="padding:.75rem;">
              Tạo tài khoản miễn phí 🐾
            </a>
          </div>
        </div>
      </div>
      <style>
        @keyframes gatePulse {
          0%,100% { transform:scale(1); box-shadow:0 20px 60px rgba(184,112,63,.25); }
          50% { transform:scale(1.05); box-shadow:0 28px 80px rgba(184,112,63,.4); }
        }
      </style>`;
  }

  /* ─────────────────── Toast notification ─────────────────── */
  function showAuthToast(msg, redirectUrl) {
    let toast = document.getElementById('auth-toast');
    if (!toast) {
      toast = document.createElement('div');
      toast.id = 'auth-toast';
      toast.style.cssText = `position:fixed;bottom:2rem;left:50%;transform:translateX(-50%) translateY(100px);background:var(--ink);color:var(--paper);padding:.85rem 1.5rem;border-radius:999px;font-size:.88rem;font-weight:600;z-index:99999;transition:transform .35s cubic-bezier(.16,1,.3,1),opacity .35s;opacity:0;display:flex;align-items:center;gap:.75rem;box-shadow:0 8px 32px rgba(0,0,0,.3);max-width:90vw;`;
      document.body.appendChild(toast);
    }
    toast.innerHTML = `<iconify-icon icon="tabler:lock" style="font-size:1.1rem;color:var(--copper-soft);"></iconify-icon><span>${msg}</span>${redirectUrl ? `<a href="${redirectUrl}" style="color:var(--copper-soft);font-weight:700;white-space:nowrap;text-decoration:none;margin-left:.5rem;">Đăng nhập →</a>` : ''}`;
    requestAnimationFrame(() => { toast.style.opacity = '1'; toast.style.transform = 'translateX(-50%) translateY(0)'; });
    setTimeout(() => { toast.style.opacity = '0'; toast.style.transform = 'translateX(-50%) translateY(100px)'; }, 4000);
  }

  /* ─────────────────── Toast success/error ─────────────────── */
  function showToast(msg, type = 'success') {
    let toast = document.getElementById('pc-toast');
    if (!toast) {
      toast = document.createElement('div');
      toast.id = 'pc-toast';
      toast.style.cssText = `position:fixed;bottom:2rem;right:2rem;padding:.85rem 1.5rem;border-radius:12px;font-size:.88rem;font-weight:600;z-index:99999;transition:transform .35s cubic-bezier(.16,1,.3,1),opacity .35s;opacity:0;transform:translateY(20px);display:flex;align-items:center;gap:.6rem;box-shadow:0 8px 32px rgba(0,0,0,.15);max-width:360px;`;
      document.body.appendChild(toast);
    }
    const isSuccess = type === 'success';
    toast.style.background = isSuccess ? 'rgba(91,107,77,.95)' : 'rgba(231,76,60,.9)';
    toast.style.color = '#fff';
    toast.innerHTML = `<iconify-icon icon="${isSuccess ? 'tabler:check' : 'tabler:x'}" style="font-size:1.1rem;"></iconify-icon><span>${msg}</span>`;
    requestAnimationFrame(() => { toast.style.opacity = '1'; toast.style.transform = 'translateY(0)'; });
    setTimeout(() => { toast.style.opacity = '0'; toast.style.transform = 'translateY(20px)'; }, 3500);
  }

  /* ─────────────────── Public API ─────────────────── */
  global.PetCoreAuth = {
    API_BASE,
    getToken,
    getUser,
    isLoggedIn,
    login,
    register,
    logout,
    logoutAdmin,
    clearSession,
    setSession,
    apiFetch,
    requireLogin,
    requireAdmin,
    renderHeaderAuthState,
    showCartAuthScreen,
    showLoginGate,
    showAuthToast,
    showToast
  };

})(window);
