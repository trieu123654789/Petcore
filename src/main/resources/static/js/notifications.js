/* ── Notifications Panel (shared across all pages) ── */
(function () {
  'use strict';

  /* Inject notification panel HTML + CSS */
  var style = document.createElement('style');
  style.textContent = '#notif-panel{position:fixed;top:60px;right:20px;width:340px;max-height:400px;background:var(--paper);border:1px solid var(--line);border-radius:var(--radius-md);box-shadow:0 8px 32px rgba(0,0,0,.12);z-index:9999;display:none;overflow:hidden}#notif-panel.show{display:block}.notif-header{padding:.75rem 1rem;border-bottom:1px solid var(--line);font-weight:600;font-size:.88rem;display:flex;justify-content:space-between;align-items:center}.notif-list{max-height:320px;overflow-y:auto}.notif-item{padding:.75rem 1rem;border-bottom:1px solid var(--line);cursor:pointer;transition:background .15s}.notif-item:hover{background:var(--paper-soft)}.notif-item.unread{border-left:3px solid var(--copper)}.notif-title{font-size:.82rem;font-weight:600;margin-bottom:.15rem}.notif-msg{font-size:.75rem;color:var(--stone);line-height:1.4}.notif-time{font-size:.68rem;color:var(--stone);margin-top:.2rem}.notif-empty{text-align:center;padding:2rem;color:var(--stone);font-size:.85rem}';
  document.head.appendChild(style);

  var panelHtml = '<div id="notif-panel">' +
    '<div class="notif-header"><span>Thông báo</span>' +
    '<a href="#" onclick="PetCoreNotif.markAllRead();return false;" style="font-size:.75rem;color:var(--copper);text-decoration:none;">Đọc tất cả</a></div>' +
    '<div class="notif-list" id="notif-list"><div class="notif-empty">Đang tải...</div></div></div>';
  document.body.insertAdjacentHTML('beforeend', panelHtml);

  var panelOpen = false;

  function toggle() {
    var panel = document.getElementById('notif-panel');
    panelOpen = !panelOpen;
    panel.classList.toggle('show', panelOpen);
    if (panelOpen) load();
  }

  document.addEventListener('click', function (e) {
    var panel = document.getElementById('notif-panel');
    var bell = document.getElementById('notif-bell');
    if (panel && !panel.contains(e.target) && bell && !bell.contains(e.target)) {
      panel.classList.remove('show');
      panelOpen = false;
    }
  });

  async function load() {
    if (!window.PetCoreAuth || !PetCoreAuth.isLoggedIn()) return;
    try {
      var res = await fetch('/api/notifications', { headers: { 'Authorization': 'Bearer ' + PetCoreAuth.getToken() } });
      var data = await res.json();
      var list = document.getElementById('notif-list');
      if (!data.success || !data.data || data.data.length === 0) {
        list.innerHTML = '<div class="notif-empty">Chưa có thông báo</div>';
        return;
      }
      list.innerHTML = data.data.slice(0, 20).map(function (n) {
        var time = n.createdAt ? new Date(n.createdAt).toLocaleString('vi-VN') : '';
        var icons = { ORDER: '\uD83D\uDCE6', PROMOTION: '\uD83C\uDF89', SYSTEM: '\uD83D\uDD14', REVIEW: '\u2B50' };
        var icon = icons[n.type] || '\uD83D\uDD14';
        var linkAttr = n.linkUrl ? "'" + n.linkUrl.replace(/'/g, "\\'") + "'" : 'null';
        return '<div class="notif-item ' + (n.isRead ? '' : 'unread') + '" onclick="PetCoreNotif.read(' + n.notificationId + ',' + linkAttr + ')">' +
          '<div class="notif-title">' + icon + ' ' + n.title + '</div>' +
          '<div class="notif-msg">' + n.message + '</div>' +
          '<div class="notif-time">' + time + '</div></div>';
      }).join('');
      badge();
    } catch (e) {}
  }

  async function read(id, link) {
    await fetch('/api/notifications/' + id + '/read', { method: 'PUT', headers: { 'Authorization': 'Bearer ' + PetCoreAuth.getToken() } });
    if (link) window.location.href = link;
    load();
  }

  async function markAllRead() {
    await fetch('/api/notifications/read-all', { method: 'PUT', headers: { 'Authorization': 'Bearer ' + PetCoreAuth.getToken() } });
    load();
  }

  async function badge() {
    if (!PetCoreAuth.isLoggedIn()) return;
    try {
      var res = await fetch('/api/notifications/unread-count', { headers: { 'Authorization': 'Bearer ' + PetCoreAuth.getToken() } });
      var data = await res.json();
      var el = document.getElementById('notif-badge');
      var count = data.data.count;
      if (el && data.success && data.data && count > 0) {
        el.textContent = count > 99 ? '99+' : count;
        el.style.display = 'flex';
        el.style.alignItems = 'center';
        el.style.justifyContent = 'center';
      } else if (el) {
        el.style.display = 'none';
      }
    } catch (e) {}
  }

  window.PetCoreNotif = { toggle: toggle, read: read, markAllRead: markAllRead, badge: badge };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () { if (PetCoreAuth && PetCoreAuth.isLoggedIn()) badge(); });
  } else {
    if (PetCoreAuth && PetCoreAuth.isLoggedIn()) badge();
  }
})();
