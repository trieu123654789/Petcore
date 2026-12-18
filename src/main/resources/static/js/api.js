const API_BASE = '/api';

const api = {
    getToken() { return localStorage.getItem('petcore_token'); },

    setToken(token) { localStorage.setItem('petcore_token', token); },

    clearToken() { localStorage.removeItem('petcore_token'); },

    isLoggedIn() { return !!this.getToken(); },

    getUserId() { return localStorage.getItem('petcore_userId'); },

    async request(method, path, data = null) {
        const headers = { 'Content-Type': 'application/json' };
        const token = this.getToken();
        if (token) headers['Authorization'] = `Bearer ${token}`;

        const opts = { method, headers };
        if (data) opts.body = JSON.stringify(data);

        const res = await fetch(`${API_BASE}${path}`, opts);
        const json = await res.json();

        if (res.status === 401) {
            this.clearToken();
            window.location.href = '/';
            throw new Error('Unauthorized');
        }
        if (!json.success && !res.ok) throw new Error(json.message || 'Request failed');
        return json;
    },

    // Auth
    login(email, password) { return this.request('POST', '/auth/login', { email, password }); },
    register(data) { return this.request('POST', '/auth/register', data); },

    // Products
    getProducts(params = {}) {
        const q = new URLSearchParams(params).toString();
        return this.request('GET', `/products?${q}`);
    },
    getProduct(id) { return this.request('GET', `/products/${id}`); },
    getCategories() { return this.request('GET', '/categories'); },
    getBrands() { return this.request('GET', '/brands'); },

    // Cart
    getCart() { return this.request('GET', '/cart'); },
    addToCart(productId, quantity = 1) { return this.request('POST', '/cart/items', { productId, quantity }); },
    updateCartItem(cartItemId, quantity) { return this.request('PUT', `/cart/items/${cartItemId}`, { quantity }); },
    removeCartItem(cartItemId) { return this.request('DELETE', `/cart/items/${cartItemId}`); },
    clearCart() { return this.request('DELETE', '/cart'); },

    // Orders
    placeOrder(data) { return this.request('POST', '/orders', data); },
    getOrders() { return this.request('GET', '/orders'); },
    getOrder(id) { return this.request('GET', `/orders/${id}`); },
    cancelOrder(id) { return this.request('POST', `/orders/${id}/cancel`); },

    // Pets
    getPets() { return this.request('GET', '/pets'); },
    createPet(data) { return this.request('POST', '/pets', data); },
    getPet(id) { return this.request('GET', `/pets/${id}`); },
    updatePet(id, data) { return this.request('PUT', `/pets/${id}`, data); },
    deletePet(id) { return this.request('DELETE', `/pets/${id}`); },
    getWeightHistory(petId) { return this.request('GET', `/pets/${petId}/weight-history`); },
    addWeightRecord(petId, weight, recordedAt) { return this.request('POST', `/pets/${petId}/weight`, { weight, recordedAt }); },

    // Chatbot
    createSession(petId) { return this.request('POST', '/chat/session', { petId }); },
    sendMessage(data) { return this.request('POST', '/chat/message', data); },
    getSessions() { return this.request('GET', '/chat/sessions'); },
    getMessages(sessionId) { return this.request('GET', `/chat/sessions/${sessionId}/messages`); },
    deleteSession(sessionId) { return this.request('DELETE', `/chat/sessions/${sessionId}`); },
    rateMessage(messageId, ratingScore) { return this.request('POST', `/chat/messages/${messageId}/rate`, { ratingScore }); },

    // Care Schedules
    getSchedules() { return this.request('GET', '/care-schedules'); },
    createSchedule(data) { return this.request('POST', '/care-schedules', data); },
    updateScheduleStatus(id, status) { return this.request('PUT', `/care-schedules/${id}/status`, { status }); },

    // Wishlist
    getWishlist() { return this.request('GET', '/wishlist'); },
    addToWishlist(productId) { return this.request('POST', `/wishlist/${productId}`); },
    removeFromWishlist(productId) { return this.request('DELETE', `/wishlist/${productId}`); },
    checkWishlist(productId) { return this.request('GET', `/wishlist/check/${productId}`); },

    // User
    getProfile() { return this.request('GET', '/user/profile'); },
    updateProfile(data) { return this.request('PUT', '/user/profile', data); },
    changePassword(data) { return this.request('POST', '/user/change-password', data); },
};
