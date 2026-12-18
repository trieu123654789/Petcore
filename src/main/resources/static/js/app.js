(function () {
    'use strict';

    function getPage() {
        const p = window.location.pathname;
        if (p.includes('shop')) return 'shop';
        if (p.includes('product')) return 'product';
        if (p.includes('dashboard')) return 'dashboard';
        if (p.includes('chatbot')) return 'chatbot';
        return 'index';
    }

    const page = getPage();

    /* ════════════════════════════════════════
       GLOBAL: runs on ALL pages
    ════════════════════════════════════════ */
    document.addEventListener('DOMContentLoaded', function () {
        if (api.isLoggedIn()) syncCartBadge();

        /* ── User dropdown (works on ALL pages with #headerUserMenu) ── */
        const userTrigger = document.getElementById('userMenuTrigger');
        const userDropdown = document.getElementById('userDropdown');
        const loggedOut = document.getElementById('userDropdownLoggedOut');
        const loggedIn = document.getElementById('userDropdownLoggedIn');

        function refreshUserDropdown() {
            if (!userDropdown) return;
            if (api.isLoggedIn()) {
                if (loggedOut) loggedOut.style.display = 'none';
                if (loggedIn) loggedIn.style.display = 'block';
                const name = localStorage.getItem('petcore_userName') || 'User';
                const email = localStorage.getItem('petcore_userEmail') || '';
                const nameEl = document.getElementById('ddUserName');
                const emailEl = document.getElementById('ddUserEmail');
                if (nameEl) nameEl.textContent = name;
                if (emailEl) emailEl.textContent = email;
            } else {
                if (loggedOut) loggedOut.style.display = 'block';
                if (loggedIn) loggedIn.style.display = 'none';
            }
        }

        if (userTrigger && userDropdown) {
            userTrigger.addEventListener('click', function (e) {
                e.preventDefault();
                e.stopPropagation();
                refreshUserDropdown();
                userDropdown.style.display = userDropdown.style.display === 'none' ? 'block' : 'none';
            });
            document.addEventListener('click', function (e) {
                if (!e.target.closest('#headerUserMenu')) {
                    userDropdown.style.display = 'none';
                }
            });
        }

        const ddLogin = document.getElementById('dropdownLoginBtn');
        const ddRegister = document.getElementById('dropdownRegisterBtn');
        const ddLogout = document.getElementById('dropdownLogoutBtn');
        if (ddLogin) ddLogin.addEventListener('click', function (e) {
            e.preventDefault();
            showLoginModal();
        });
        if (ddRegister) ddRegister.addEventListener('click', function (e) {
            e.preventDefault();
            showLoginModal();
        });
        if (ddLogout) ddLogout.addEventListener('click', function (e) {
            e.preventDefault();
            localStorage.clear();
            document.cookie.split(';').forEach(c => {
                document.cookie = c.replace(/^ +/, '').replace(/=.*/, '=;expires=' + new Date().toUTCString() + ';path=/');
            });
            window.location.href = 'index.html';
        });

        refreshUserDropdown();

        /* ── Fallback: pages without user dropdown ── */
        if (!userDropdown) {
            document.querySelectorAll('[data-action="login"], .icon-action-btn[title="My Account"], .icon-action-btn[title="Tài khoản"]').forEach(trigger => {
                trigger.addEventListener('click', function (e) {
                    e.preventDefault();
                    if (api.isLoggedIn()) {
                        window.location.href = 'dashboard.html';
                        return;
                    }
                    showLoginModal();
                });
            });
        }

        /* ── Update title when logged in ── */
        if (api.isLoggedIn()) {
            document.querySelectorAll('[data-action="login"], .icon-action-btn[title="My Account"], .icon-action-btn[title="Tài khoản"]').forEach(trigger => {
                trigger.title = 'Tài khoản của tôi';
            });
        }

        /* ── Search ── */
        const searchInput = document.getElementById('header-search-input');
        if (searchInput) {
            searchInput.addEventListener('keydown', function (e) {
                if (e.key === 'Enter' && this.value.trim()) {
                    window.location.href = `shop.html?keyword=${encodeURIComponent(this.value.trim())}`;
                }
            });
        }

        /* ── Cart rendering (reusable) ── */
        async function renderCartItems() {
            if (!api.isLoggedIn()) return;
            try {
                const res = await api.getCart();
                const data = extractData(res);
                const items = data.items || data.cartItems || data || [];
                const list = document.getElementById('cart-items-list');
                const totalRow = document.getElementById('cart-total-row');
                const totalPrice = document.getElementById('cart-total-price');
                const checkoutBtn = document.getElementById('checkout-btn');
                if (!list) return;

                if (!items.length) {
                    list.innerHTML = '<div class="text-center py-5 text-muted"><iconify-icon icon="mdi:cart-outline" style="font-size:3rem;opacity:.3;"></iconify-icon><p class="mt-3 small">Giỏ hàng trống</p></div>';
                    if (totalRow) totalRow.style.display = 'none';
                    if (checkoutBtn) checkoutBtn.style.display = 'none';
                } else {
                    let total = 0;
                    list.innerHTML = items.map(item => {
                        const qty = item.quantity || item.qty || 1;
                        const p = item.priceAtAdd || item.price || item.salePrice || 0;
                        total += Number(p) * qty;
                        const img = item.productImage || item.imageUrl || 'images/item' + (((item.productId || 1) % 16) + 1) + '.jpg';
                        const name = item.productName || item.name || 'Product';
                        return '<div class="cart-product-item">' +
                            '<img src="' + img + '" alt="' + esc(name) + '" class="cart-thumb">' +
                            '<div class="cart-product-info">' +
                                '<h6>' + esc(name) + '</h6>' +
                                '<div class="cart-qty-control">' +
                                    '<button class="cart-qty-btn" onclick="updateCartItem(' + item.cartItemId + ',' + (qty - 1) + ')">−</button>' +
                                    '<span class="cart-qty-value">' + qty + '</span>' +
                                    '<button class="cart-qty-btn" onclick="updateCartItem(' + item.cartItemId + ',' + (qty + 1) + ')">+</button>' +
                                '</div>' +
                            '</div>' +
                            '<div class="cart-product-right">' +
                                '<button class="cart-remove-btn" onclick="removeCartItem(' + item.cartItemId + ')" title="Xóa">' +
                                    '<iconify-icon icon="mdi:close"></iconify-icon>' +
                                '</button>' +
                                '<span class="cart-product-price">' + Number(p * qty).toLocaleString('vi-VN') + 'đ</span>' +
                            '</div>' +
                        '</div>';
                    }).join('');
                    if (totalRow) totalRow.style.display = 'flex';
                    if (totalPrice) totalPrice.textContent = Number(total).toLocaleString('vi-VN') + 'đ';
                    if (checkoutBtn) checkoutBtn.style.display = 'block';
                }
            } catch (e) { /* silent */ }
        }
        window.renderCartItems = renderCartItems;

        /* ── Cart offcanvas sync on open (ALL pages) ── */
        const cartOffcanvas = document.getElementById('offcanvasCart');
        if (cartOffcanvas) {
            cartOffcanvas.addEventListener('show.bs.offcanvas', function () {
                renderCartItems();
            });
        }
    });

    /* ── Cart actions ── */
    window.removeCartItem = async function(cartItemId) {
        if (!api.isLoggedIn()) return;
        try {
            const res = await api.removeCartItem(cartItemId);
            if (res && res.success) {
                showToast('Đã xóa sản phẩm khỏi giỏ hàng', 'success');
                renderCartItems();
                syncCartBadge();
            }
        } catch (e) { showToast('Lỗi khi xóa sản phẩm', 'error'); }
    };

    window.updateCartItem = async function(cartItemId, quantity) {
        if (!api.isLoggedIn()) return;
        if (quantity <= 0) {
            removeCartItem(cartItemId);
            return;
        }
        try {
            const res = await api.updateCartItem(cartItemId, quantity);
            if (res && res.success) {
                renderCartItems();
                syncCartBadge();
            } else {
                showToast(res?.message || 'Lỗi cập nhật số lượng', 'error');
            }
        } catch (e) { showToast('Lỗi cập nhật số lượng', 'error'); }
    };

    /* ── Extract data helpers (must be before syncCartBadge uses extractData) ── */
    function extractData(json) {
        return json.data || json.content || json.products || json;
    }

    function extractItems(json) {
        const d = extractData(json);
        if (Array.isArray(d)) return d;
        if (d.items) return d.items;
        if (d.cartItems) return d.cartItems;
        return [];
    }

    function esc(s) {
        const d = document.createElement('div');
        d.textContent = s || '';
        return d.innerHTML;
    }

    function getPrimaryImage(p) {
        if (p.images && p.images.length > 0) {
            const primary = p.images.find(i => i.isPrimary);
            return primary ? primary.imageUrl : p.images[0].imageUrl;
        }
        return p.imageUrl || '';
    }

    window.extractData = extractData;
    window.extractItems = extractItems;

    /* ── Toast ── */
    function showToast(message, type) {
        let t = document.getElementById('app-toast');
        if (!t) {
            t = document.createElement('div');
            t.id = 'app-toast';
            t.className = 'app-toast';
            document.body.appendChild(t);
        }
        t.textContent = message;
        t.className = 'app-toast ' + (type || 'success');
        t.classList.add('show');
        clearTimeout(t._timer);
        t._timer = setTimeout(() => t.classList.remove('show'), 3000);
    }

    function showError(msg) { showToast(msg, 'error'); }
    function showSuccess(msg) { showToast(msg, 'success'); }

    /* ── Cart badge sync ── */
    async function syncCartBadge() {
        if (!api.isLoggedIn()) return;
        try {
            const res = await api.getCart();
            const data = extractData(res);
            const items = data.items || data.cartItems || (Array.isArray(data) ? data : []);
            const count = items.reduce((s, i) => s + (i.quantity || i.qty || 1), 0);
            document.querySelectorAll('.cart-badge-float, .cart-badge-xs, .cart-count-badge, #cart-badge')
                .forEach(el => { if (el.id !== 'notif-badge') { el.textContent = count; el.style.display = count > 0 ? '' : 'none'; } });
        } catch (e) { /* silent */ }
    }

    /* ── Extract product ID from URL ── */
    function getProductId() {
        const p = new URLSearchParams(window.location.search);
        return p.get('id') || p.get('productId');
    }

    /* ════════════════════════════════════════
       PAGE: index.html (Home)
    ════════════════════════════════════════ */
    if (page === 'index') {
        document.addEventListener('DOMContentLoaded', function () {
            if (api.isLoggedIn()) syncCartBadge();

            async function loadFeaturedProducts() {
                try {
                    const res = await api.getProducts({ page: 0, size: 8 });
                    const products = extractItems(res);
                    if (!products || !products.length) return;

                    const carousel = document.querySelector('.products-carousel .swiper-wrapper');
                    const bestSelling = document.querySelector('.bestselling-swiper .swiper-wrapper');
                    if (!carousel && !bestSelling) return;

                    let cards = '';
                    products.forEach((p, i) => {
                        const id = p.id || p.productId;
                        const name = p.name || p.productName || 'Product';
                        const price = p.price || p.salePrice || 0;
                        const oldPrice = p.originalPrice || null;
                    const img = getPrimaryImage(p) || p.thumbnail || `images/item${(i % 16) + 1}.jpg`;
                        const rating = p.rating || p.averageRating || 5;
                        const reviews = p.reviewCount || p.reviews || 0;
                        const stars = '★'.repeat(Math.round(rating)) + '☆'.repeat(5 - Math.round(rating));
                        const badgeHtml = p.isNew ? '<div class="pcard-badge pcard-badge-new">New</div>' :
                            (p.salePrice ? '<div class="pcard-badge pcard-badge-sale">Sale</div>' : '');
                        const oldHtml = oldPrice ? `<span class="pcard-price-old">${Number(oldPrice).toLocaleString('vi-VN')}đ</span>` : '';

                        cards += `
                        <div class="swiper-slide">
                            <div class="pcard">
                                ${badgeHtml}
                                <div class="pcard-img-wrap">
                                    <a href="product.html?id=${id}"><img src="${img}" alt="${esc(name)}" loading="lazy"></a>
                                    <div class="pcard-hover-overlay">
                                        <a href="product.html?id=${id}" class="pcard-quick-view">Quick View</a>
                                        <a href="#" class="pcard-wish"><iconify-icon icon="mdi:heart-outline"></iconify-icon></a>
                                    </div>
                                </div>
                                <div class="pcard-body">
                                    <a href="product.html?id=${id}" class="pcard-name">${esc(name)}</a>
                                    <div class="pcard-stars">${stars} <span class="pcard-review-count">(${reviews})</span></div>
                                    <div class="pcard-footer">
                                        <span class="pcard-price">${Number(price).toLocaleString('vi-VN')}đ</span>
                                        ${oldHtml}
                                        <button class="pcard-add-btn" data-id="${id}"><iconify-icon icon="mdi:cart-plus"></iconify-icon> Add</button>
                                    </div>
                                </div>
                            </div>
                        </div>`;
                    });

                    if (carousel) carousel.innerHTML = cards;
                    if (bestSelling) bestSelling.innerHTML = cards;
                } catch (e) { /* API unavailable, keep static content */ }
            }

            loadFeaturedProducts();
        });
    }

    /* ════════════════════════════════════════
       PAGE: dashboard.html
    ════════════════════════════════════════ */
    if (page === 'dashboard') {
        document.addEventListener('DOMContentLoaded', async function () {
            if (!api.isLoggedIn()) {
                showToast('Please login to access dashboard', 'error');
                return;
            }
            syncCartBadge();

            const petList = document.getElementById('petSelectorList');
            const activePetName = document.getElementById('activePetName');
            const scheduleTbody = document.querySelector('#scheduleTable tbody');
            const newWeightInput = document.getElementById('newWeightInput');
            const btnLogWeight = document.getElementById('btnLogWeight');
            const nutriKcal = document.getElementById('nutriKcal');
            const nutriProtein = document.getElementById('nutriProtein');
            const nutriFat = document.getElementById('nutriFat');
            const nutriFiber = document.getElementById('nutriFiber');

            let pets = [];
            let currentPetId = null;
            let weightRecords = [];

            async function loadPets() {
                try {
                    const res = await api.getPets();
                    pets = extractItems(res);
                    renderPetList();
                    if (pets.length) {
                        selectPet(pets[0].id || pets[0].petId);
                    }
                } catch (e) {
                    showError('Failed to load pets');
                }
            }

            function renderPetList() {
                if (!petList) return;
                petList.innerHTML = pets.map(p => {
                    const id = p.id || p.petId;
                    const name = p.name || 'Pet';
                    const species = p.species || '';
                    const age = p.dateOfBirth ? Math.floor((Date.now() - new Date(p.dateOfBirth).getTime()) / 31557600000) : '?';
                    const avatar = species === 'DOG' ? '🦮' : (species === 'CAT' ? '🐈' : '🐾');
                    const speciesLabel = species === 'DOG' ? 'Chó' : (species === 'CAT' ? 'Mèo' : 'Khác');
                    return `
                    <div class="pet-sel-card" data-id="${id}" data-name="${name}">
                        <div class="pet-avatar">${avatar}</div>
                        <div class="pet-sel-info">
                            <h6>${name}</h6>
                            <p>${speciesLabel} · ${age} tuổi</p>
                        </div>
                    </div>`;
                }).join('');

                petList.querySelectorAll('.pet-sel-card').forEach(card => {
                    card.addEventListener('click', function () {
                        petList.querySelectorAll('.pet-sel-card').forEach(c => c.classList.remove('active'));
                        this.classList.add('active');
                        selectPet(this.dataset.id);
                    });
                });
            }

            async function selectPet(petId) {
                if (!petId) return;
                currentPetId = petId;
                const pet = pets.find(p => (p.id || p.petId) == petId);
                if (pet && activePetName) activePetName.textContent = pet.name || 'Pet';
                await loadWeightHistory(petId);
                await loadSchedules(petId);

                if (pet && nutriKcal) {
                    const w = pet.currentWeight || pet.weight || 10;
                    const rer = 70 * Math.pow(w, 0.75);
                    const der = Math.round(rer * 1.5);
                    nutriKcal.textContent = der.toLocaleString() + ' kcal';
                    if (nutriProtein) nutriProtein.textContent = Math.round(der * 0.05) + 'g';
                    if (nutriFat) nutriFat.textContent = Math.round(der * 0.02) + 'g';
                    if (nutriFiber) nutriFiber.textContent = Math.round(der * 0.008) + 'g';
                }
            }

            async function loadWeightHistory(petId) {
                try {
                    const res = await api.getWeightHistory(petId);
                    weightRecords = extractItems(res);
                } catch (e) {
                    weightRecords = [];
                }
                renderWeightChart();
            }

            function renderWeightChart() {
                const line = document.getElementById('chartLinePath');
                const area = document.getElementById('chartAreaPath');
                const ptsGrp = document.getElementById('chartPointsGroup');
                const lblsGrp = document.getElementById('chartLabelsGroup');
                if (!line || !ptsGrp) return;

                const records = weightRecords.length ? weightRecords : [
                    { weight: 24 }, { weight: 25 }, { weight: 26.2 }, { weight: 27 }, { weight: 27.8 }, { weight: 28 }
                ];
                const weights = records.map(r => r.weight || r.value || 0).filter(w => w > 0);
                if (!weights.length) return;

                const minW = Math.min(...weights) * 0.9;
                const maxW = Math.max(...weights) * 1.1;
                const heightScale = (w) => 180 - ((w - minW) / (maxW - minW)) * 140;

                const points = weights.map((w, i) => {
                    const x = 50 + i * (500 / Math.max(weights.length - 1, 1));
                    const y = heightScale(w);
                    return { x, y, weight: w };
                });

                const lineD = points.map((p, i) => `${i === 0 ? 'M' : 'L'}${p.x},${p.y}`).join(' ');
                line.setAttribute('d', lineD);
                const last = points[points.length - 1];
                const first = points[0];
                area.setAttribute('d', `${lineD} L${last.x},200 L${first.x},200 Z`);

                ptsGrp.innerHTML = points.map(p =>
                    `<circle class="chart-point" cx="${p.x}" cy="${p.y}" data-weight="${p.weight}"></circle>`
                ).join('');

                lblsGrp.innerHTML = points.map((p, i) =>
                    `<text class="chart-lbl" x="${p.x}" y="200">T${i + 1}</text>` +
                    `<text class="chart-lbl" x="${p.x}" y="${p.y - 14}" style="font-weight:700;fill:var(--ink);">${p.weight}kg</text>`
                ).join('');
            }

            async function loadSchedules(petId) {
                if (!scheduleTbody) return;
                try {
                    const res = await api.getSchedules();
                    let schedules = extractItems(res);
                    if (petId) schedules = schedules.filter(s => (s.petId || s.pet_id) == petId);
                    renderScheduleTable(schedules);
                } catch (e) {
                    scheduleTbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">No schedules found</td></tr>`;
                }
            }

            function renderScheduleTable(schedules) {
                if (!scheduleTbody) return;
                if (!schedules || !schedules.length) {
                    scheduleTbody.innerHTML = `<tr><td colspan="5" class="text-center text-muted py-3">No schedules found</td></tr>`;
                    return;
                }
                scheduleTbody.innerHTML = schedules.map(s => {
                    const id = s.id || s.scheduleId;
                    const status = s.status || 'pending';
                    const statusClass = status === 'completed' ? 'completed' : (status === 'pending' ? 'pending' : 'overdue');
                    const statusText = status === 'completed' ? '✓ Completed' : '⚠️ Pending';
                    const date = s.scheduledDate || s.date || '';
                    return `
                    <tr>
                        <td><strong>${s.title || s.name || 'Task'}</strong></td>
                        <td>${date}</td>
                        <td><span class="status-badge ${statusClass}">${statusText}</span></td>
                        <td>${s.notes || '-'}</td>
                        <td>${status === 'pending' ? `<button class="btn-action-done" data-id="${id}">Mark Done</button>` : '—'}</td>
                    </tr>`;
                }).join('');

                scheduleTbody.querySelectorAll('.btn-action-done').forEach(btn => {
                    btn.addEventListener('click', async function () {
                        const sid = this.dataset.id;
                        try {
                            await api.updateScheduleStatus(sid, 'completed');
                            showSuccess('Schedule updated!');
                            loadSchedules(currentPetId);
                        } catch (e) {
                            showError('Failed to update');
                        }
                    });
                });
            }

            /* ── Log weight ── */
            if (btnLogWeight) {
                btnLogWeight.addEventListener('click', async function () {
                    const val = parseFloat(newWeightInput.value);
                    if (!val || val <= 0) return;
                    if (!currentPetId) return;
                    try {
                        const today = new Date().toISOString().split('T')[0];
                        await api.addWeightRecord(currentPetId, val, today);
                        showSuccess('Weight recorded!');
                        newWeightInput.value = '';
                        loadWeightHistory(currentPetId);
                    } catch (e) {
                        showError(e.message || 'Failed to record weight');
                    }
                });
            }

            /* ── Add Pet Modal ── */
            const modal = document.getElementById('addPetModal');
            const btnOpen = document.getElementById('btnOpenAddPet');
            const btnClose = document.getElementById('btnCloseModal');
            const btnCancel = document.getElementById('btnCancelModal');
            const form = document.getElementById('addPetForm');

            if (btnOpen && modal) {
                btnOpen.addEventListener('click', () => modal.classList.add('open'));
                const closeModal = () => modal.classList.remove('open');
                if (btnClose) btnClose.addEventListener('click', closeModal);
                if (btnCancel) btnCancel.addEventListener('click', closeModal);
                if (form) {
                    form.addEventListener('submit', async function (e) {
                        e.preventDefault();
                        const name = document.getElementById('petName')?.value.trim();
                        const species = document.getElementById('petType')?.value;
                        const breed = document.getElementById('petBreed')?.value.trim();
                        const weight = parseFloat(document.getElementById('petWeight')?.value);
                        const age = parseFloat(document.getElementById('petAge')?.value);
                        if (!name || !species || !weight) return;

                        try {
                            const dob = age ? new Date(Date.now() - age * 31557600000).toISOString().split('T')[0] : null;
                            const res = await api.createPet({
                                name, species, breed: breed || species,
                                    gender: 'MALE', dateOfBirth: dob,
                                    currentWeight: weight, activityLevel: 'MEDIUM', healthNote: ''
                            });
                            showSuccess('Pet added!');
                            form.reset();
                            closeModal();
                            await loadPets();
                        } catch (e) {
                            showError(e.message || 'Failed to add pet');
                        }
                    });
                }
            }

            await loadPets();
        });
    }

    /* ════════════════════════════════════════
       PAGE: chatbot.html
    ════════════════════════════════════════ */
    if (page === 'chatbot') {
        document.addEventListener('DOMContentLoaded', async function () {
            if (api.isLoggedIn()) syncCartBadge();

            const petProfileList = document.getElementById('petProfileList');
            const messagesContainer = document.getElementById('chatMessages');
            const chatInput = document.getElementById('chatInput');
            const sendBtn = document.getElementById('sendBtn');
            const typingContainer = document.getElementById('typingContainer');
            const sessionList = document.getElementById('sessionList');
            const btnNewChat = document.getElementById('btnNewChat');

            const SESSION_KEY = 'petcore_chat_sessionId';
            let currentSessionId = localStorage.getItem(SESSION_KEY) || null;
            let currentPetId = null;
            let currentPetInfo = { name: 'Pet' };

            function renderMarkdown(text) {
                if (!text) return '';
                let html = text
                    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
                    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
                    .replace(/\*(.+?)\*/g, '<em>$1</em>')
                    .replace(/`(.+?)`/g, '<code>$1</code>');
                const lines = html.split('\n');
                let result = '';
                let inList = false;
                let listType = '';
                for (let line of lines) {
                    const trimmed = line.trim();
                    if (/^[\-\*]\s+/.test(trimmed)) {
                        if (!inList || listType !== 'ul') { if (inList) result += '</' + listType + '>'; result += '<ul>'; inList = true; listType = 'ul'; }
                        result += '<li>' + trimmed.replace(/^[\-\*]\s+/, '') + '</li>';
                    } else if (/^\d+\.\s+/.test(trimmed)) {
                        if (!inList || listType !== 'ol') { if (inList) result += '</' + listType + '>'; result += '<ol>'; inList = true; listType = 'ol'; }
                        result += '<li>' + trimmed.replace(/^\d+\.\s+/, '') + '</li>';
                    } else {
                        if (inList) { result += '</' + listType + '>'; inList = false; }
                        if (trimmed === '') { result += '<br>'; }
                        else if (/^#{1,3}\s+/.test(trimmed)) { result += '<div style="font-weight:700;margin:6px 0 2px">' + trimmed.replace(/^#{1,3}\s+/, '') + '</div>'; }
                        else { result += '<p style="margin:2px 0">' + trimmed + '</p>'; }
                    }
                }
                if (inList) result += '</' + listType + '>';
                return result;
            }

            function appendUserMessage(text, time) {
                const t = time || new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
                messagesContainer.insertAdjacentHTML('beforeend', `
                <div class="msg-row msg-user">
                    <div class="msg-avatar">🧑</div>
                    <div class="msg-bubble">
                        ${escHtml(text)}
                        <span class="msg-time">${t}</span>
                    </div>
                </div>`);
                messagesContainer.scrollTop = messagesContainer.scrollHeight;
            }

            function appendBotMessage(text, products, msgId, time) {
                const t = time || new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
                let productsHtml = '';
                if (products && products.length) {
                    productsHtml = '<div class="chat-products">' + products.map(p =>
                        `<div class="chat-product-card" onclick="window.open('product.html?id=${p.productId}','_blank')">
                            <img src="${p.imageUrl || 'images/item1.jpg'}" class="chat-product-img" onerror="this.src='images/item1.jpg'">
                            <div class="chat-product-body">
                                <div class="chat-product-name">${escHtml(p.name)}</div>
                                <div class="chat-product-cat">${escHtml(p.category || '')}</div>
                                <div class="chat-product-price">${p.price || ''}</div>
                            </div>
                            <button class="chat-product-btn" onclick="event.stopPropagation();window.location.href='product.html?id=${p.productId}'">Xem sản phẩm</button>
                        </div>`
                    ).join('') + '</div>';
                }
                let ratingHtml = '';
                if (msgId) {
                    ratingHtml = `<div class="msg-rating" data-msgid="${msgId}">
                        <span>Hữu ích?</span>
                        <button class="msg-rate-btn" data-score="1" onclick="rateMsg(${msgId},1,this)">👍</button>
                        <button class="msg-rate-btn" data-score="0" onclick="rateMsg(${msgId},0,this)">👎</button>
                    </div>`;
                }
                messagesContainer.insertAdjacentHTML('beforeend', `
                <div class="msg-row">
                    <div class="msg-avatar">🩺</div>
                    <div class="msg-bubble">
                        <div class="msg-content">${renderMarkdown(text)}</div>
                        ${productsHtml}
                        ${ratingHtml}
                        <span class="msg-time">${t}</span>
                    </div>
                </div>`);
                messagesContainer.scrollTop = messagesContainer.scrollHeight;
            }

            function escHtml(s) {
                const d = document.createElement('div');
                d.textContent = s || '';
                return d.innerHTML;
            }

            window.rateMsg = async function (msgId, score, btn) {
                const container = btn.closest('.msg-rating');
                container.querySelectorAll('.msg-rate-btn').forEach(b => b.classList.remove('active'));
                btn.classList.add('active');
                try { await api.rateMessage(msgId, score); } catch (e) { /* silent */ }
            };

            window.deleteSession = async function (sid) {
                if (!confirm('Xóa cuộc trò chuyện này?')) return;
                try {
                    await api.deleteSession(sid);
                    if (sid == currentSessionId) {
                        currentSessionId = null;
                        localStorage.removeItem(SESSION_KEY);
                        messagesContainer.innerHTML = '';
                        appendBotMessage('Đã xóa cuộc trò chuyện. Hãy chọn thú cưng để bắt đầu mới.');
                    }
                    await loadSessions();
                } catch (e) { alert('Lỗi khi xóa'); }
            };

            /* ── Session History ── */
            async function loadSessions() {
                if (!sessionList || !api.isLoggedIn()) return;
                try {
                    const res = await api.getSessions();
                    const sessions = extractItems(res);
                    if (!sessions || !sessions.length) return;
                    const titleEl = sessionList.querySelector('.session-list-title');
                    sessionList.innerHTML = '';
                    if (titleEl) sessionList.appendChild(titleEl);
                    else { const t = document.createElement('div'); t.className = 'session-list-title'; t.textContent = 'Lịch sử trò chuyện'; sessionList.appendChild(t); }

                    sessions.forEach(s => {
                        const sid = s.id || s.sessionId;
                        const petName = s.pet ? s.pet.name : 'Tư vấn chung';
                        const startedAt = s.startedAt ? new Date(s.startedAt) : new Date();
                        const timeStr = startedAt.toLocaleDateString('vi-VN') + ' ' + startedAt.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
                        const isActive = sid == currentSessionId;
                        const div = document.createElement('div');
                        div.className = 'session-item' + (isActive ? ' active' : '');
                        div.dataset.sid = sid;
                        div.dataset.petname = petName;
                        div.innerHTML = `<span class="session-item-icon">💬</span><div class="session-item-info"><div class="session-item-title">${escHtml(petName)}</div><div class="session-item-time">${timeStr}</div></div><button class="session-delete-btn" title="Xóa" onclick="event.stopPropagation();deleteSession(${sid})">✕</button>`;
                        div.addEventListener('click', () => resumeSession(sid, petName));
                        sessionList.appendChild(div);
                    });
                } catch (e) { /* silent */ }
            }

            async function resumeSession(sid, petName) {
                currentSessionId = sid;
                localStorage.setItem(SESSION_KEY, sid);
                messagesContainer.innerHTML = '';
                appendBotMessage(`Đã kết nối lại cuộc trò chuyện với **${petName}**. Bạn cần tư vấn gì?`);
                sessionList.querySelectorAll('.session-item').forEach(i => i.classList.toggle('active', i.dataset.sid == sid));
                try {
                    const res = await api.getMessages(sid);
                    const messages = extractItems(res);
                    if (messages && messages.length) {
                        messagesContainer.innerHTML = '';
                        messages.forEach(m => {
                            const time = m.createdAt ? new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '';
                            if (m.sender === 'USER') {
                                appendUserMessage(m.content, time);
                            } else {
                                appendBotMessage(m.content, null, m.messageId, time);
                            }
                        });
                    }
                } catch (e) { /* silent */ }
            }

            async function loadPets() {
                if (!petProfileList) return;
                try {
                    const res = await api.getPets();
                    const pets = extractItems(res);
                    if (!pets || !pets.length) return;

                    petProfileList.innerHTML = pets.map((p, i) => {
                        const id = p.id || p.petId;
                        const name = p.name || 'Pet';
                        const species = p.species || '';
                        const breed = p.breed || '';
                        const weight = p.currentWeight || p.weight || 0;
                        const age = p.dateOfBirth ? Math.floor((Date.now() - new Date(p.dateOfBirth).getTime()) / 31557600000) : '?';
                        const avatar = species === 'DOG' ? '🦮' : (species === 'CAT' ? '🐈' : '🐾');
                        const speciesLabel = species === 'DOG' ? 'Chó' : (species === 'CAT' ? 'Mèo' : 'Khác');
                        return `
                        <div class="chat-pet-card ${i === 0 ? 'active' : ''}" data-id="${id}" data-name="${name}" data-species="${species}" data-breed="${breed}" data-weight="${weight}" data-age="${age}">
                            <div class="chat-pet-avatar">${avatar}</div>
                            <div class="chat-pet-info">
                                <h6>${name}</h6>
                                <p>${speciesLabel} · ${age} tuổi</p>
                            </div>
                        </div>`;
                    }).join('');

                    const first = pets[0];
                    currentPetId = first.id || first.petId;
                    currentPetInfo = first;

                    petProfileList.querySelectorAll('.chat-pet-card').forEach(card => {
                        card.addEventListener('click', function () {
                            petProfileList.querySelectorAll('.chat-pet-card').forEach(c => c.classList.remove('active'));
                            this.classList.add('active');
                            currentPetId = this.dataset.id;
                            currentPetInfo = { name: this.dataset.name, species: this.dataset.species, breed: this.dataset.breed, weight: this.dataset.weight, age: this.dataset.age };
                            const calcWeight = document.getElementById('calc-pet-weight');
                            if (calcWeight) calcWeight.value = this.dataset.weight;
                            const calcBox = document.getElementById('calcResultBox');
                            if (calcBox) calcBox.style.display = 'none';
                            createNewSession();
                        });
                    });

                    if (!currentSessionId) {
                        await createNewSession();
                    } else {
                        await resumeSession(currentSessionId, currentPetInfo.name);
                    }
                    await loadSessions();
                } catch (e) { /* pets unavailable */ }
            }

            async function createNewSession() {
                if (!currentPetId) return;
                try {
                    const res = await api.createSession(currentPetId);
                    const data = extractData(res);
                    currentSessionId = data.id || data.sessionId || data;
                    localStorage.setItem(SESSION_KEY, currentSessionId);
                    messagesContainer.innerHTML = '';
                    appendBotMessage(`Xin chào! Tôi là **Dr. PetCore**. Tôi đang tư vấn cho bé **${currentPetInfo.name || 'thú cưng'}**. Bạn cần hỏi gì?`);
                    await loadSessions();
                } catch (e) {
                    appendBotMessage('Xin chào! Tôi là Dr. PetCore AI. Tôi có thể giúp gì cho bạn?');
                }
            }

            if (btnNewChat) {
                btnNewChat.addEventListener('click', () => {
                    currentSessionId = null;
                    localStorage.removeItem(SESSION_KEY);
                    messagesContainer.innerHTML = '';
                    createNewSession();
                });
            }

            async function sendMessage(text) {
                if (!text.trim()) return;
                appendUserMessage(text);
                chatInput.value = '';
                if (typingContainer) typingContainer.style.display = 'block';
                messagesContainer.scrollTop = messagesContainer.scrollHeight;

                try {
                    const res = await api.sendMessage({
                        sessionId: currentSessionId,
                        petId: currentPetId,
                        message: text
                    });
                    if (typingContainer) typingContainer.style.display = 'none';
                    const data = extractData(res);
                    if (data.sessionId && data.sessionId !== currentSessionId) {
                        currentSessionId = data.sessionId;
                        localStorage.setItem(SESSION_KEY, currentSessionId);
                    }
                    const reply = data.reply || data.response || data.message || data.content || 'Cảm ơn câu hỏi của bạn!';
                    appendBotMessage(reply, data.products, data.messageId);
                    if (data.sessionId) await loadSessions();
                } catch (e) {
                    if (typingContainer) typingContainer.style.display = 'none';
                    appendBotMessage('Đã có lỗi xảy ra. Vui lòng thử lại sau.');
                }
            }

            if (sendBtn) {
                sendBtn.addEventListener('click', () => sendMessage(chatInput ? chatInput.value : ''));
            }
            if (chatInput) {
                chatInput.addEventListener('keydown', (e) => {
                    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendMessage(chatInput.value); }
                });
            }

            /* ── Suggestion chips ── */
            document.querySelectorAll('.sug-chip').forEach(chip => {
                chip.addEventListener('click', function () {
                    const text = this.dataset.text || this.textContent.trim();
                    sendMessage(text);
                });
            });

            /* ── Portion Calculator ── */
            const btnCalc = document.getElementById('btnCalculate');
            if (btnCalc) {
                btnCalc.addEventListener('click', function () {
                    const weight = parseFloat(document.getElementById('calc-pet-weight')?.value) || 10;
                    const factor = parseFloat(document.getElementById('calc-activity')?.value) || 1.5;
                    const kcalFood = parseFloat(document.getElementById('calc-kcal')?.value) || 3800;
                    const rer = 70 * Math.pow(weight, 0.75);
                    const der = rer * factor;
                    const portionGrams = Math.round((der / kcalFood) * 1000);
                    const resultBox = document.getElementById('calcResultBox');
                    const resultVal = document.getElementById('calcResultVal');
                    if (resultVal) resultVal.textContent = `${portionGrams}g - ${Math.round(portionGrams * 1.15)}g / ngày`;
                    if (resultBox) resultBox.style.display = 'block';
                });
            }

            await loadPets();
        });
    }

    /* ════════════════════════════════════════
       LOGIN / REGISTER MODAL
    ════════════════════════════════════════ */
    function showLoginModal() {
        let modal = document.getElementById('authModal');
        if (modal) { modal.classList.add('open'); return; }

        modal = document.createElement('div');
        modal.id = 'authModal';
        modal.className = 'auth-modal-wrap';
        modal.innerHTML = `
        <div class="auth-modal">
            <div class="auth-modal-hdr">
                <h5>Welcome to PetCore</h5>
                <button class="auth-modal-close" id="authModalClose">&times;</button>
            </div>
            <div class="auth-modal-body">
                <div class="auth-tabs">
                    <button class="auth-tab active" data-tab="login">Login</button>
                    <button class="auth-tab" data-tab="register">Register</button>
                </div>
                <form id="loginForm" class="auth-form">
                    <div class="auth-field">
                        <label>Email</label>
                        <input type="email" id="loginEmail" placeholder="your@email.com" required>
                    </div>
                    <div class="auth-field">
                        <label>Password</label>
                        <input type="password" id="loginPassword" placeholder="Enter password" required>
                    </div>
                    <button type="submit" class="auth-submit">Login</button>
                    <p class="auth-error" id="loginError"></p>
                </form>
                <form id="registerForm" class="auth-form" style="display:none;">
                    <div class="auth-field">
                        <label>Full Name</label>
                        <input type="text" id="regName" placeholder="Your name" required>
                    </div>
                    <div class="auth-field">
                        <label>Email</label>
                        <input type="email" id="regEmail" placeholder="your@email.com" required>
                    </div>
                    <div class="auth-field">
                        <label>Password</label>
                        <input type="password" id="regPassword" placeholder="Min 6 characters" required>
                    </div>
                    <div class="auth-field">
                        <label>Phone</label>
                        <input type="tel" id="regPhone" placeholder="Phone number">
                    </div>
                    <button type="submit" class="auth-submit">Create Account</button>
                    <p class="auth-error" id="registerError"></p>
                </form>
            </div>
        </div>`;
        document.body.appendChild(modal);

        requestAnimationFrame(() => modal.classList.add('open'));

        document.getElementById('authModalClose').addEventListener('click', () => modal.classList.remove('open'));
        modal.addEventListener('click', function (e) { if (e.target === this) this.classList.remove('open'); });

        document.querySelectorAll('.auth-tab').forEach(tab => {
            tab.addEventListener('click', function () {
                document.querySelectorAll('.auth-tab').forEach(t => t.classList.remove('active'));
                this.classList.add('active');
                document.getElementById('loginForm').style.display = this.dataset.tab === 'login' ? '' : 'none';
                document.getElementById('registerForm').style.display = this.dataset.tab === 'register' ? '' : 'none';
            });
        });

        document.getElementById('loginForm').addEventListener('submit', async function (e) {
            e.preventDefault();
            const email = document.getElementById('loginEmail').value;
            const password = document.getElementById('loginPassword').value;
            const errEl = document.getElementById('loginError');
            try {
                const res = await api.login(email, password);
                const data = extractData(res);
                api.setToken(data.token || data.accessToken || res.token);
                if (data.userId || data.id) localStorage.setItem('petcore_userId', data.userId || data.id);
                if (data.fullName || data.name) localStorage.setItem('petcore_userName', data.fullName || data.name);
                if (data.email) localStorage.setItem('petcore_userEmail', data.email);
                if (data.role) localStorage.setItem('petcore_role', data.role);
                showSuccess('Đăng nhập thành công!');
                modal.classList.remove('open');
                setTimeout(() => {
                    if (data.role === 'ADMIN') {
                        localStorage.setItem('admin_token', data.token || data.accessToken || res.token);
                        document.cookie = `admin_token=${data.token || data.accessToken || res.token}; path=/admin; max-age=86400; SameSite=Lax`;
                        window.location.href = '/admin/dashboard';
                    } else {
                        window.location.href = 'dashboard.html';
                    }
                }, 500);
            } catch (e) {
                errEl.textContent = e.message || 'Đăng nhập thất bại';
            }
        });

        document.getElementById('registerForm').addEventListener('submit', async function (e) {
            e.preventDefault();
            const fullName = document.getElementById('regName').value;
            const email = document.getElementById('regEmail').value;
            const password = document.getElementById('regPassword').value;
            const phone = document.getElementById('regPhone').value;
            const errEl = document.getElementById('registerError');
            try {
                const res = await api.register({ fullName, email, password, phone });
                const data = extractData(res);
                api.setToken(data.token || data.accessToken || res.token);
                if (data.userId || data.id) localStorage.setItem('petcore_userId', data.userId || data.id);
                if (data.fullName || data.name) localStorage.setItem('petcore_userName', data.fullName || data.name);
                if (data.email) localStorage.setItem('petcore_userEmail', data.email);
                if (data.role) localStorage.setItem('petcore_role', data.role);
                showSuccess('Tạo tài khoản thành công!');
                modal.classList.remove('open');
                setTimeout(() => window.location.href = 'dashboard.html', 500);
            } catch (e) {
                errEl.textContent = e.message || 'Đăng ký thất bại';
            }
        });
    }

    /* ── Expose for inline scripts ── */
    window.petcore = { api, showToast, syncCartBadge, showLoginModal };

})();
