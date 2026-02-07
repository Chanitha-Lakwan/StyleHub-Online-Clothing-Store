(() => {
    const config = window.stylehubConfig || {};
    let featuredProducts = Array.isArray(config.featuredProducts) ? config.featuredProducts : [];
    const PRODUCT_BATCH_SIZE = Number(config.productBatchSize) || 8;
    const SHIPPING_FLAT_RATE = typeof config.shippingRate === 'number' ? config.shippingRate : 5.99;
    const productsEndpoint = typeof config.productsEndpoint === 'string' ? config.productsEndpoint : null;
    const categoryFilters = Array.isArray(config.categoryFilters) && config.categoryFilters.length
        ? config.categoryFilters
        : ['ALL'];
    const defaultVariants = {
        sizes: Array.isArray(config.defaultVariants?.sizes) && config.defaultVariants.sizes.length
            ? config.defaultVariants.sizes
            : ['XS', 'S', 'M', 'L', 'XL'],
        colors: Array.isArray(config.defaultVariants?.colors) && config.defaultVariants.colors.length
            ? config.defaultVariants.colors
            : [
                { name: 'Midnight', value: '#0f172a' },
                { name: 'Stone', value: '#cbd5f5' },
                { name: 'Rose', value: '#f472b6' }
            ]
    };

    const CART_STORAGE_KEY = 'stylehub_cart_token';
    const CART_API_BASE = '/api/cart';
    let cartToken = getOrCreateCartToken();

    const state = {
        cartItems: [],
        renderedCount: 0,
        quickView: {
            product: null,
            size: null,
            color: null,
            quantity: 1
        },
        activeCategory: (categoryFilters[0] || 'ALL').toUpperCase()
    };

    const refs = {
        cartBtn: document.getElementById('cartBtn'),
        cartSidebar: document.getElementById('cartSidebar'),
        closeCartBtn: document.getElementById('closeCartBtn'),
        overlay: document.getElementById('overlay'),
        cartCount: document.getElementById('cartCount'),
        cartItems: document.getElementById('cartItems'),
        cartSubtotal: document.getElementById('cartSubtotal'),
        cartTotal: document.getElementById('cartTotal'),
        cartShipping: document.getElementById('cartShipping'),
        checkoutBtn: document.getElementById('cartCheckoutBtn'),
        productGrid: document.getElementById('productGrid'),
        productGridEmptyState: document.getElementById('productGridEmptyState'),
        loadMoreBtn: document.getElementById('loadMoreBtn'),
        productCategoryFilters: document.getElementById('productCategoryFilters'),
        quickViewModal: document.getElementById('quickViewModal'),
        closeQuickViewBtn: document.getElementById('closeQuickViewBtn'),
        quickViewImage: document.getElementById('quickViewImage'),
        quickViewTitle: document.getElementById('quickViewTitle'),
        quickViewCategory: document.getElementById('quickViewCategory'),
        quickViewBadge: document.getElementById('quickViewBadge'),
        quickViewPrice: document.getElementById('quickViewPrice'),
        quickViewOldPrice: document.getElementById('quickViewOldPrice'),
        quickViewDescription: document.getElementById('quickViewDescription'),
        quickViewReviews: document.getElementById('quickViewReviews'),
        quickViewStars: document.getElementById('quickViewStars'),
        quickViewSizes: document.getElementById('quickViewSizes'),
        quickViewColors: document.getElementById('quickViewColors'),
        quickViewQty: document.getElementById('quickViewQty'),
        quickViewDecrease: document.getElementById('quickViewDecrease'),
        quickViewIncrease: document.getElementById('quickViewIncrease'),
        quickViewAddToCart: document.getElementById('quickViewAddToCart'),
        filterSidebarBtn: document.getElementById('filterSidebarBtn'),
        filterSidebar: document.getElementById('filterSidebar'),
        closeFilterBtn: document.getElementById('closeFilterBtn'),
        filterBtn: document.getElementById('filterBtn'),
        profileBtn: document.getElementById('profileBtn'),
        profilePanel: document.getElementById('profilePanel'),
        closeProfileBtn: document.getElementById('closeProfileBtn'),
        profileDetailsForm: document.getElementById('profileDetailsForm'),
        passwordForm: document.getElementById('passwordForm'),
        profileMessage: document.getElementById('profileMessage'),
        logoutBtn: document.getElementById('logoutBtn'),
        profileNameDisplay: document.getElementById('profileName'),
        profileEmailDisplay: document.getElementById('profileEmail'),
        checkoutModal: document.getElementById('checkoutModal'),
        closeCheckoutModal: document.getElementById('closeCheckoutModal'),
        cancelCheckoutModal: document.getElementById('cancelCheckoutModal'),
        checkoutForm: document.getElementById('checkoutForm'),
        publicFeedbackList: document.getElementById('publicFeedbackList'),
        publicFeedbackStatus: document.getElementById('publicFeedbackStatus'),
        publicFeedbackEmpty: document.getElementById('publicFeedbackEmpty')
    };

    const PROFILE_ENDPOINTS = {
        details: config.profileEndpoints?.details || '/profile/details',
        password: config.profileEndpoints?.password || '/profile/password',
        logout: config.profileEndpoints?.logout || '/auth/logout'
    };
    const CONTACT_MESSAGES_API_URL = '/api/contact/messages';

    const activePanels = new Set();
    const productRegistry = new Map();
    const pendingProductSeeds = new Map();
    const isAuthenticated = document.body.dataset.authenticated === 'true';
    let profileMessageTimeout;
    init();

    async function init() {
        hydrateServerRenderedProducts();
        syncCartFromServer();
        bindLoadMore();
        bindCategoryFilterEvents();
        bindProductGridEvents();
        bindCartEvents();
        bindQuickViewEvents();
        bindFilterEvents();
        bindProfileEvents();
        bindOverlayEvents();
        bindCheckoutEvent();
        bindContactForms();
        loadPublicFeedback();
        updateCategoryFilterUI();
        await loadInitialProducts();
    }

    function hydrateServerRenderedProducts() {
        document.querySelectorAll('[data-product-card]').forEach(card => {
            const normalized = normalizeProduct({
                id: card.dataset.productId,
                name: card.dataset.productName || card.querySelector('h3')?.textContent,
                category: card.dataset.productCategory,
                price: parseFloat(card.dataset.productPrice),
                oldPrice: card.dataset.productOldPrice ? parseFloat(card.dataset.productOldPrice) : undefined,
                rating: card.dataset.productRating ? parseFloat(card.dataset.productRating) : undefined,
                reviews: card.dataset.productReviews ? parseInt(card.dataset.productReviews, 10) : undefined,
                image: card.dataset.productImage || card.querySelector('img')?.src,
                badge: card.dataset.productBadge ? { text: card.dataset.productBadge, colorClass: card.dataset.productBadgeColor || 'bg-gray-800' } : null,
                description: card.dataset.productDescription,
                stock: card.dataset.productStock ? parseInt(card.dataset.productStock, 10) : undefined,
                sizes: parseDatasetArray(card.dataset.productSizes),
                colors: parseColorDataset(card.dataset.productColors)
            });
            registerProduct(normalized);
        });
    }

    function parseDatasetArray(value) {
        if (!value) {
            return null;
        }
        return value.split(',').map(entry => entry.trim()).filter(Boolean);
    }

    function parseColorDataset(value) {
        if (!value) {
            return null;
        }
        try {
            const parsed = JSON.parse(value);
            if (Array.isArray(parsed)) {
                return parsed;
            }
        } catch (error) {
            // fall through to comma parsing
        }
        return value.split(',').map(entry => {
            const [name, color] = entry.split(':');
            return {
                name: (name || '').trim() || 'Custom',
                value: (color || '').trim() || '#111827'
            };
        });
    }

    function registerProduct(product) {
        if (!product?.id) {
            return;
        }
        productRegistry.set(product.id, product);
    }

    function bindLoadMore() {
        refs.loadMoreBtn?.addEventListener('click', () => renderProducts());
    }

    function bindCategoryFilterEvents() {
        refs.productCategoryFilters?.addEventListener('click', event => {
            const button = event.target.closest('[data-category]');
            if (!button) return;
            const selected = (button.dataset.category || 'ALL').toUpperCase();
            if (selected === state.activeCategory) return;
            state.activeCategory = selected;
            resetProductGrid();
            renderProducts();
            updateCategoryFilterUI();
        });
    }

    function bindProductGridEvents() {
        document.body.addEventListener('click', event => {
            const quickViewButton = event.target.closest('.quick-view-btn');
            if (quickViewButton) {
                openQuickView(quickViewButton.dataset.productId);
                return;
            }
            const addButton = event.target.closest('.add-to-cart-btn');
            if (addButton) {
                const productId = addButton.dataset.productId;
                const product = getProductById(productId);
                if (!product) {
                    return;
                }
                addToCart(product.id, product.sizes[0], { ...product.colors[0] }, 1);
            }
        });
    }

    function bindCartEvents() {
        refs.cartBtn?.addEventListener('click', () => openCart());
        refs.closeCartBtn?.addEventListener('click', closeCart);
        refs.cartItems?.addEventListener('click', async event => {
            const removeBtn = event.target.closest('[data-remove]');
            if (removeBtn) {
                event.preventDefault();
                await removeCartItem(removeBtn.dataset.remove);
                return;
            }
            const qtyBtn = event.target.closest('.cart-qty-btn');
            if (qtyBtn) {
                event.preventDefault();
                await adjustCartQty(qtyBtn.dataset.cartId, qtyBtn.dataset.direction === 'increase' ? 1 : -1);
            }
        });
    }

    function bindQuickViewEvents() {
        refs.closeQuickViewBtn?.addEventListener('click', closeQuickView);
        refs.quickViewDecrease?.addEventListener('click', () => updateQuickViewQty(-1));
        refs.quickViewIncrease?.addEventListener('click', () => updateQuickViewQty(1));
        refs.quickViewAddToCart?.addEventListener('click', () => {
            const payload = state.quickView;
            if (!payload.product || !payload.size || !payload.color) {
                return;
            }
            addToCart(payload.product.id, payload.size, { ...payload.color }, payload.quantity);
            closeQuickView();
        });
        refs.quickViewSizes?.addEventListener('click', event => {
            const button = event.target.closest('.size-option');
            if (!button || !state.quickView.product) return;
            state.quickView.size = button.dataset.value;
            refs.quickViewSizes.querySelectorAll('.size-option').forEach(option => option.classList.remove('selected'));
            button.classList.add('selected');
        });
        refs.quickViewColors?.addEventListener('click', event => {
            const button = event.target.closest('.color-option');
            if (!button || !state.quickView.product) return;
            const color = state.quickView.product.colors.find(entry => entry.value === button.dataset.value);
            if (!color) return;
            state.quickView.color = { ...color };
            refs.quickViewColors.querySelectorAll('.color-option').forEach(option => option.classList.remove('selected'));
            button.classList.add('selected');
        });
    }

    function bindFilterEvents() {
        refs.filterSidebarBtn?.addEventListener('click', openFilterPanel);
        refs.filterBtn?.addEventListener('click', openFilterPanel);
        refs.closeFilterBtn?.addEventListener('click', closeFilterPanel);
    }

    function bindCheckoutEvent() {
        refs.checkoutBtn?.addEventListener('click', async () => {
            await syncCartFromServer();
            if (!state.cartItems.length) {
                alert('Your cart is empty.');
                return;
            }
            if (!refs.checkoutModal || !refs.checkoutForm) {
                return;
            }
            refs.checkoutForm.reset();
            refs.checkoutModal.classList.add('open');
            showOverlay('checkout');
        });

        refs.closeCheckoutModal?.addEventListener('click', closeCheckoutModal);
        refs.cancelCheckoutModal?.addEventListener('click', closeCheckoutModal);
        refs.checkoutModal?.addEventListener('click', event => {
            if (event.target === refs.checkoutModal) {
                closeCheckoutModal();
            }
        });

        refs.checkoutForm?.addEventListener('submit', async event => {
            event.preventDefault();
            const formData = new FormData(refs.checkoutForm);
            const fullName = String(formData.get('fullName') || '').trim();
            const email = String(formData.get('email') || '').trim();
            const phoneNumber = String(formData.get('phoneNumber') || '').trim();
            const deliveryAddress = String(formData.get('deliveryAddress') || '').trim();
            const receiptFile = formData.get('receipt');
            if (!fullName || !email || !phoneNumber || !deliveryAddress || !receiptFile || !(receiptFile instanceof File)) {
                alert('Please complete all fields and attach a payment receipt.');
                return;
            }
            try {
                await checkoutCart({
                    customerName: fullName,
                    customerEmail: email,
                    deliveryPhone: phoneNumber,
                    deliveryAddress,
                    receiptFile
                });
                closeCheckoutModal();
            } catch (error) {
                alert(error.message || 'Unable to place order.');
            }
        });
    }

    function closeCheckoutModal() {
        if (!refs.checkoutModal) return;
        refs.checkoutModal.classList.remove('open');
        hideOverlay('checkout');
    }

    function bindContactForms() {
        const forms = document.querySelectorAll('[data-contact-form]');
        if (!forms.length) {
            return;
        }
        forms.forEach(form => {
            form.addEventListener('submit', async event => {
                event.preventDefault();
                const formData = new FormData(form);
                const payload = {
                    fullName: String(formData.get('fullName') || '').trim(),
                    email: String(formData.get('email') || '').trim(),
                    phoneNumber: String(formData.get('phoneNumber') || '').trim(),
                    message: String(formData.get('message') || '').trim()
                };
                const statusEl = form.querySelector('[data-contact-status]');
                if (!payload.fullName || !payload.email || !payload.message) {
                    setContactStatus(statusEl, 'Please provide your name, email, and message.', 'error');
                    return;
                }
                payload.message = decorateContactMessage(payload.message, form, formData);
                setContactStatus(statusEl, 'Sending your message…', 'info');
                try {
                    const response = await fetch('/api/contact', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify(payload)
                    });
                    if (!response.ok) {
                        const error = await response.json().catch(() => ({}));
                        throw new Error(error.message || 'Unable to send your message right now.');
                    }
                    const data = await response.json().catch(() => ({}));
                    setContactStatus(statusEl, data.message || 'Message sent! We will be in touch shortly.', 'success');
                    form.reset();
                } catch (error) {
                    console.error(error);
                    setContactStatus(statusEl, error.message || 'Unable to send your message right now.', 'error');
                }
            });
        });
    }

    function decorateContactMessage(message, form, formData) {
        const parts = [];
        if (form?.dataset?.contactTopic) {
            parts.push(`[${form.dataset.contactTopic}]`);
        }
        const extraFields = [];
        ['experience', 'styleFocus', 'orderNumber'].forEach(field => {
            const value = String(formData.get(field) || '').trim();
            if (value) {
                const label = field.replace(/([A-Z])/g, ' $1').replace(/^\w/, char => char.toUpperCase());
                extraFields.push(`${label}: ${value}`);
            }
        });
        let composed = parts.length ? `${parts.join(' ')} ${message}` : message;
        if (extraFields.length) {
            composed = `${composed}\n\n${extraFields.join('\n')}`;
        }
        return composed;
    }

    async function loadPublicFeedback() {
        if (!refs.publicFeedbackList || !refs.publicFeedbackStatus) {
            return;
        }
        refs.publicFeedbackStatus.textContent = 'Loading thoughts…';
        refs.publicFeedbackEmpty?.classList.add('hidden');
        refs.publicFeedbackList.innerHTML = '';
        try {
            const response = await fetch(CONTACT_MESSAGES_API_URL);
            if (!response.ok) {
                throw new Error('Unable to load feedback.');
            }
            const messages = await response.json();
            const feedbackEntries = messages.filter(entry => entry.message?.startsWith('[Customer Feedback]'));
            if (!feedbackEntries.length) {
                refs.publicFeedbackStatus.textContent = 'No feedback yet';
                refs.publicFeedbackEmpty?.classList.remove('hidden');
                return;
            }
            refs.publicFeedbackStatus.textContent = `${feedbackEntries.length} shared`;
            const limited = feedbackEntries.slice(0, 3);
            refs.publicFeedbackList.innerHTML = limited.map(entry => renderFeedbackCard(entry)).join('');
        } catch (error) {
            console.error(error);
            refs.publicFeedbackStatus.textContent = error.message || 'Unable to load feedback.';
            refs.publicFeedbackEmpty?.classList.remove('hidden');
        }
    }

    function renderFeedbackCard(entry) {
        const createdAt = new Date(entry.createdAt);
        const timestamp = createdAt.toLocaleDateString(undefined, { month: 'short', day: 'numeric' });
        const message = sanitizeFeedback(entry.message?.replace('[' + 'Customer Feedback' + ']', '').trim() || '');
        return `
            <article class="border border-blue-100 rounded-2xl p-5 bg-gradient-to-r from-white to-blue-50/60">
                <div class="flex items-center justify-between mb-3">
                    <div>
                        <p class="font-semibold text-gray-900">${escapeHtml(entry.fullName)}</p>
                        <p class="text-xs text-gray-500">${escapeHtml(entry.email)}</p>
                    </div>
                    <span class="text-xs text-blue-500 font-semibold uppercase">${timestamp}</span>
                </div>
                <p class="text-gray-700 whitespace-pre-line">${message}</p>
            </article>
        `;
    }

    function sanitizeFeedback(text) {
        return escapeHtml(text).replace(/\n/g, '<br>');
    }

    function escapeHtml(value) {
        return String(value || '').replace(/[&<>"']/g, char => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        }[char] || char));
    }

    function setContactStatus(element, message, tone = 'success') {
        if (!element) {
            return;
        }
        element.textContent = message;
        element.classList.remove(
            'hidden',
            'bg-emerald-50',
            'text-emerald-700',
            'border-emerald-200',
            'bg-amber-50',
            'text-amber-700',
            'border-amber-200',
            'bg-red-50',
            'text-red-700',
            'border-red-200'
        );
        element.classList.add('border');
        if (tone === 'error') {
            element.classList.add('bg-red-50', 'text-red-700', 'border-red-200');
        } else if (tone === 'info') {
            element.classList.add('bg-amber-50', 'text-amber-700', 'border-amber-200');
        } else {
            element.classList.add('bg-emerald-50', 'text-emerald-700', 'border-emerald-200');
        }
    }

    function bindProfileEvents() {
        refs.profileBtn?.addEventListener('click', event => {
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            event.stopPropagation();
            if (refs.profilePanel?.classList.contains('hidden')) {
                openProfilePanel();
            } else {
                closeProfilePanel();
            }
        });

        refs.closeProfileBtn?.addEventListener('click', closeProfilePanel);

        refs.profileDetailsForm?.addEventListener('submit', async event => {
            event.preventDefault();
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            const formData = new FormData(refs.profileDetailsForm);
            const payload = {
                fullName: formData.get('fullName'),
                email: formData.get('email'),
                phoneNumber: formData.get('phoneNumber')
            };
            try {
                const response = await submitJsonForm(PROFILE_ENDPOINTS.details, payload);
                displayProfileMessage(response.message || 'Profile updated successfully.', 'success');
                if (response.user) {
                    applyProfileData(response.user);
                }
            } catch (error) {
                displayProfileMessage(error.message, 'error');
            }
        });

        refs.passwordForm?.addEventListener('submit', async event => {
            event.preventDefault();
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            const formData = new FormData(refs.passwordForm);
            if (formData.get('newPassword') !== formData.get('confirmPassword')) {
                displayProfileMessage('New password and confirmation do not match.', 'error');
                return;
            }
            const payload = {
                currentPassword: formData.get('currentPassword'),
                newPassword: formData.get('newPassword'),
                confirmPassword: formData.get('confirmPassword')
            };
            try {
                const response = await submitJsonForm(PROFILE_ENDPOINTS.password, payload);
                displayProfileMessage(response.message || 'Password updated successfully.', 'success');
                refs.passwordForm.reset();
            } catch (error) {
                displayProfileMessage(error.message, 'error');
            }
        });

        refs.logoutBtn?.addEventListener('click', async () => {
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            try {
                await fetch(PROFILE_ENDPOINTS.logout, { method: 'POST' });
            } finally {
                window.location.href = '/auth/login';
            }
        });

        document.addEventListener('click', event => {
            if (!refs.profilePanel || refs.profilePanel.classList.contains('hidden')) {
                return;
            }
            if (refs.profilePanel.contains(event.target) || refs.profileBtn?.contains(event.target)) {
                return;
            }
            closeProfilePanel();
        });
    }

    function bindOverlayEvents() {
        refs.overlay?.addEventListener('click', closeAllPanels);
        document.addEventListener('keydown', event => {
            if (event.key === 'Escape') {
                closeAllPanels();
            }
        });
    }

    function renderProducts(batchSize = PRODUCT_BATCH_SIZE) {
        if (!refs.productGrid || !featuredProducts.length) return;
        const dataset = getActiveProductDataset();
        const slice = dataset.slice(state.renderedCount, state.renderedCount + batchSize);
        if (!slice.length) {
            if (state.renderedCount === 0) {
                updateProductEmptyState(true);
            }
            refs.loadMoreBtn?.classList.add('hidden');
            return;
        }
        updateProductEmptyState(false);
        const fragment = document.createDocumentFragment();
        slice.forEach(entry => {
            const product = normalizeProduct(entry);
            registerProduct(product);
            const card = document.createElement('div');
            card.className = 'product-card bg-white rounded-xl shadow-md overflow-hidden group';
            card.dataset.productCard = 'true';
            card.dataset.productId = product.id;
            card.dataset.productName = product.name;
            card.dataset.productCategory = product.category;
            card.dataset.productPrice = product.price;
            card.dataset.productDescription = product.description;
            card.dataset.productImage = product.image;
            card.dataset.productStock = product.stock;
            if (product.badge) {
                card.dataset.productBadge = product.badge.text;
                card.dataset.productBadgeColor = product.badge.colorClass;
            }
            card.innerHTML = `
                <div class="relative overflow-hidden">
                    <img src="${product.image}" alt="${product.name}" class="w-full h-64 object-cover transition-transform duration-500 group-hover:scale-110">
                    ${renderBadge(product.badge)}
                    <div class="absolute inset-0 bg-gradient-to-t from-black/60 via-transparent to-transparent opacity-0 group-hover:opacity-100 transition duration-300"></div>
                    <div class="absolute top-3 right-3 flex flex-col gap-2 opacity-0 group-hover:opacity-100 transition duration-300">
                        <button class="quick-view-btn bg-white/95 hover:bg-white text-gray-800 w-11 h-11 rounded-full flex items-center justify-center shadow" data-product-id="${product.id}">
                            <i class="fas fa-eye"></i>
                        </button>
                        <button class="add-to-cart-btn bg-gray-900 hover:bg-blue-600 text-white w-11 h-11 rounded-full flex items-center justify-center shadow" data-product-id="${product.id}">
                            <i class="fas fa-shopping-bag"></i>
                        </button>
                    </div>
                </div>
                <div class="p-5 space-y-3">
                    <div class="flex items-center justify-between">
                        <div>
                            <p class="text-xs uppercase tracking-wide text-gray-400">${product.category}</p>
                            <h3 class="font-semibold text-lg text-gray-900">${product.name}</h3>
                        </div>
                        <span class="text-xs text-gray-400">${product.stock} in stock</span>
                    </div>
                    <div class="flex items-center justify-between">
                        <div class="flex items-center text-yellow-400 text-sm">
                            ${renderStars(product.rating)}
                            <span class="text-gray-500 ml-2">${product.rating.toFixed(1)}</span>
                        </div>
                        <div class="text-right">
                            <span class="text-lg font-bold text-slate-900">${formatCurrency(product.price)}</span>
                            ${product.oldPrice ? `<span class="text-sm text-gray-400 line-through ml-2">${formatCurrency(product.oldPrice)}</span>` : ''}
                        </div>
                    </div>
                    <p class="text-sm text-gray-500 line-clamp-2">${product.description}</p>
                    <div class="flex items-center gap-2">
                        ${product.colors.slice(0, 4).map(color => `<button class="color-dot" style="background:${color.value}" title="${color.name}" disabled></button>`).join('')}
                        ${product.colors.length > 4 ? `<span class="text-xs text-gray-400">+${product.colors.length - 4}</span>` : ''}
                    </div>
                    <div class="flex flex-wrap gap-2">
                        ${product.sizes.slice(0, 5).map(size => `<span class="variant-pill">${size}</span>`).join('')}
                    </div>
                </div>
            `;
            fragment.appendChild(card);
        });
        refs.productGrid.appendChild(fragment);
        state.renderedCount += slice.length;
        if (state.renderedCount >= dataset.length) {
            refs.loadMoreBtn?.classList.add('hidden');
        } else {
            refs.loadMoreBtn?.classList.remove('hidden');
        }
    }

    function normalizeProduct(entry) {
        if (!entry) {
            return null;
        }
        const colors = Array.isArray(entry.colors) && entry.colors.length ? entry.colors : defaultVariants.colors;
        const sizes = Array.isArray(entry.sizes) && entry.sizes.length ? entry.sizes : defaultVariants.sizes;
        const backendId = typeof entry.id === 'number' ? entry.id : Number.isFinite(entry.backendId) ? Number(entry.backendId) : null;
        const normalizedId = backendId ?? entry.id ?? crypto.randomUUID?.() ?? `prod-${Date.now()}-${Math.random()}`;
        const sku = typeof entry.sku === 'string' && entry.sku.trim().length
            ? entry.sku.trim()
            : `SKU-${String(normalizedId).replace(/[^A-Za-z0-9]/g, '').toUpperCase()}`;
        const status = typeof entry.status === 'string' && entry.status.trim().length ? entry.status.trim() : 'ACTIVE';
        return {
            id: String(normalizedId),
            backendId,
            name: entry.name || 'Product',
            category: entry.category || 'Featured',
            price: typeof entry.price === 'number' ? entry.price : parseFloat(entry.price) || 0,
            oldPrice: typeof entry.oldPrice === 'number' ? entry.oldPrice : (entry.oldPrice ? parseFloat(entry.oldPrice) : null),
            rating: typeof entry.rating === 'number' ? entry.rating : (entry.rating ? parseFloat(entry.rating) : 4.5),
            reviews: typeof entry.reviews === 'number' ? entry.reviews : (entry.reviews ? parseInt(entry.reviews, 10) : 24),
            image: entry.image || entry.imageUrl || 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=687&q=80',
            badge: entry.badge || null,
            description: entry.description || 'Detailed description will appear here.',
            stock: typeof entry.stock === 'number' ? entry.stock : (entry.stock ? parseInt(entry.stock, 10) : 12),
            sizes: sizes.map(size => size),
            colors: colors.map(color => ({ ...color })),
            status,
            sku
        };
    }

    async function loadInitialProducts() {
        if (productsEndpoint) {
            try {
                const response = await fetch(productsEndpoint);
                if (response.ok) {
                    const products = await response.json();
                    if (Array.isArray(products) && products.length) {
                        featuredProducts = products;
                    }
                }
            } catch (error) {
                console.error('Unable to load products from API', error);
            }
        }
        if (featuredProducts.length && refs.productGrid) {
            resetProductGrid();
            renderProducts();
        } else {
            refs.loadMoreBtn?.classList.add('hidden');
            updateProductEmptyState(true);
        }
    }

    async function syncCartFromServer() {
        if (!refs.cartItems) return;
        try {
            const response = await fetch(`${CART_API_BASE}/items?cartToken=${cartToken}`);
            if (!response.ok) {
                throw new Error('Unable to load cart.');
            }
            state.cartItems = await response.json();
            renderCartItems();
        } catch (error) {
            console.error(error);
        }
    }

    async function addToCart(productId, size, color, quantity = 1) {
        const product = getProductById(productId);
        if (!product) {
            alert('We could not find that product. Please refresh and try again.');
            return;
        }
        const backendProductId = await ensureBackendProduct(product);
        if (typeof backendProductId !== 'number' || Number.isNaN(backendProductId)) {
            alert('This product is not available for purchase yet. Please pick another item.');
            return;
        }
        try {
            await fetch(`${CART_API_BASE}/items`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    cartToken,
                    productId: backendProductId,
                    sizeOption: size || null,
                    colorOption: color?.name || null,
                    quantity
                })
            });
            await syncCartFromServer();
            openCart(true);
            pulseCartIndicator();
        } catch (error) {
            console.error(error);
            alert('Unable to add item to cart.');
        }
    }

    function resetProductGrid() {
        if (refs.productGrid) {
            refs.productGrid.innerHTML = '';
        }
        state.renderedCount = 0;
    }

    function getActiveProductDataset() {
        if (state.activeCategory === 'ALL') {
            return featuredProducts;
        }
        const comparison = state.activeCategory.toLowerCase();
        return featuredProducts.filter(product => (product.category || '').toLowerCase() === comparison);
    }

    function updateProductEmptyState(isEmpty) {
        if (!refs.productGridEmptyState || !refs.productGrid) {
            return;
        }
        refs.productGridEmptyState.classList.toggle('hidden', !isEmpty);
        refs.productGrid.classList.toggle('hidden', isEmpty);
    }

    function updateCategoryFilterUI() {
        if (!refs.productCategoryFilters) {
            return;
        }
        refs.productCategoryFilters.querySelectorAll('[data-category]').forEach(button => {
            const isActive = (button.dataset.category || '').toUpperCase() === state.activeCategory;
            button.classList.toggle('bg-blue-500', isActive);
            button.classList.toggle('text-white', isActive);
            button.classList.toggle('border-blue-500', isActive);
            button.classList.toggle('shadow', isActive);
            button.classList.toggle('bg-white', !isActive);
            button.classList.toggle('text-gray-600', !isActive);
            button.classList.toggle('border-gray-300', !isActive);
        });
    }

    function renderCartItems() {
        if (!refs.cartItems) return;
        refs.cartItems.innerHTML = '';
        if (!state.cartItems.length) {
            refs.cartItems.innerHTML = '<p class="text-sm text-gray-500 text-center py-6">Your cart is empty. Start styling your look.</p>';
            updateCartSummary();
            return;
        }
        const fragment = document.createDocumentFragment();
        state.cartItems.forEach(item => {
            const price = Number(item.unitPrice);
            const colorLabel = item.colorOption ? `Color ${item.colorOption}` : 'Color Default';
            const colorDot = item.colorOption?.startsWith('#')
                ? `<span class="inline-flex w-3.5 h-3.5 rounded-full border border-gray-200" style="background:${item.colorOption}"></span>`
                : '';
            const sizeLabel = item.sizeOption ? `Size ${item.sizeOption}` : 'Free size';
            const row = document.createElement('div');
            row.className = 'flex gap-4 border-b border-gray-200 pb-4 last:border-transparent last:pb-0';
            row.dataset.cartId = item.id;
            row.innerHTML = `
                <img src="${item.productImage || 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?auto=format&fit=crop&w=200&q=80'}" alt="${item.productName}" class="w-16 h-16 object-cover rounded-lg">
                <div class="flex-grow space-y-2">
                    <div class="flex items-start justify-between">
                        <div>
                            <h4 class="font-semibold text-white">${item.productName}</h4>
                            <p class="text-xs text-gray-500">${sizeLabel}</p>
                            <div class="flex items-center gap-2 text-xs text-gray-500">
                                ${colorDot}
                                <span>${colorLabel}</span>
                            </div>
                        </div>
                        <button class="text-gray-400 hover:text-gray-600" data-remove="${item.id}">
                            <i class="fas fa-times"></i>
                        </button>
                    </div>
                    <div class="flex items-center justify-between">
                        <div class="flex items-center border border-gray-200 rounded-lg overflow-hidden">
                            <button class="cart-qty-btn px-3 py-1 text-gray-600 hover:bg-gray-100" data-direction="decrease" data-cart-id="${item.id}">-</button>
                            <span class="px-3 py-1 font-semibold">${item.quantity}</span>
                            <button class="cart-qty-btn px-3 py-1 text-gray-600 hover:bg-gray-100" data-direction="increase" data-cart-id="${item.id}">+</button>
                        </div>
                        <span class="font-semibold text-white">${formatCurrency(price * item.quantity)}</span>
                    </div>
                </div>
            `;
            fragment.appendChild(row);
        });
        refs.cartItems.appendChild(fragment);
        updateCartSummary();
    }

    function updateCartSummary() {
        const subtotal = state.cartItems.reduce((sum, item) => {
            const price = Number(item.unitPrice);
            return sum + price * item.quantity;
        }, 0);
        const shipping = subtotal > 0 ? SHIPPING_FLAT_RATE : 0;
        refs.cartSubtotal && (refs.cartSubtotal.textContent = formatCurrency(subtotal));
        refs.cartShipping && (refs.cartShipping.textContent = formatCurrency(shipping));
        refs.cartTotal && (refs.cartTotal.textContent = formatCurrency(subtotal + shipping));
        const totalQty = state.cartItems.reduce((sum, item) => sum + item.quantity, 0);
        if (refs.cartCount) {
            refs.cartCount.textContent = totalQty;
        }
    }

    async function removeCartItem(itemId) {
        try {
            await fetch(`${CART_API_BASE}/items/${itemId}?cartToken=${cartToken}`, { method: 'DELETE' });
            await syncCartFromServer();
        } catch (error) {
            console.error(error);
        }
    }

    async function adjustCartQty(itemId, delta) {
        const target = state.cartItems.find(item => item.id === Number(itemId));
        if (!target) return;
        const nextQuantity = target.quantity + delta;
        if (nextQuantity <= 0) {
            await removeCartItem(itemId);
            return;
        }
        try {
            await fetch(`${CART_API_BASE}/items/${itemId}`, {
                method: 'PATCH',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ cartToken, quantity: nextQuantity })
            });
            await syncCartFromServer();
        } catch (error) {
            console.error(error);
        }
    }

    async function checkoutCart({ customerName, customerEmail, deliveryPhone, deliveryAddress, receiptFile }) {
        try {
            let response;
            if (receiptFile instanceof File) {
                const formData = new FormData();
                formData.append('cartToken', cartToken);
                formData.append('customerName', customerName);
                formData.append('customerEmail', customerEmail);
                formData.append('deliveryPhone', deliveryPhone);
                formData.append('deliveryAddress', deliveryAddress);
                formData.append('receipt', receiptFile);
                response = await fetch(`${CART_API_BASE}/checkout-with-receipt`, {
                    method: 'POST',
                    body: formData
                });
            } else {
                response = await fetch(`${CART_API_BASE}/checkout`, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ cartToken, customerName, customerEmail, deliveryPhone, deliveryAddress })
                });
            }
            if (!response.ok) {
                const error = await response.json().catch(() => ({}));
                throw new Error(error.message || 'Unable to place order.');
            }
            const data = await response.json();
            alert(`Order ${data.orderNumber} placed! We'll email ${data.customerEmail}.`);
            await syncCartFromServer();
            resetCartSession();
            closeCart();
        } catch (error) {
            console.error(error);
            alert(error.message);
        }
    }

    function openQuickView(productId) {
        const product = getProductById(productId);
        if (!product || !refs.quickViewModal) return;
        state.quickView.product = product;
        state.quickView.size = product.sizes[0];
        state.quickView.color = { ...product.colors[0] };
        state.quickView.quantity = 1;

        refs.quickViewImage && (refs.quickViewImage.src = product.image);
        refs.quickViewTitle && (refs.quickViewTitle.textContent = product.name);
        refs.quickViewCategory && (refs.quickViewCategory.textContent = product.category);
        refs.quickViewPrice && (refs.quickViewPrice.textContent = formatCurrency(product.price));

        if (product.oldPrice && refs.quickViewOldPrice) {
            refs.quickViewOldPrice.textContent = formatCurrency(product.oldPrice);
            refs.quickViewOldPrice.classList.remove('hidden');
        } else {
            refs.quickViewOldPrice?.classList.add('hidden');
        }

        refs.quickViewDescription && (refs.quickViewDescription.textContent = product.description);
        refs.quickViewReviews && (refs.quickViewReviews.textContent = `${product.rating.toFixed(1)} • ${product.reviews} reviews`);
        if (refs.quickViewStars) {
            refs.quickViewStars.innerHTML = renderStars(product.rating);
        }
        if (product.badge && refs.quickViewBadge) {
            refs.quickViewBadge.textContent = product.badge.text;
            refs.quickViewBadge.className = `px-3 py-1 rounded-full text-xs font-semibold text-white ${product.badge.colorClass}`;
        } else {
            refs.quickViewBadge?.classList.add('hidden');
        }
        refs.quickViewQty && (refs.quickViewQty.textContent = state.quickView.quantity);
        renderQuickViewSizes(product);
        renderQuickViewColors(product);

        refs.quickViewModal.classList.add('open');
        showOverlay('quick-view');
    }

    function closeQuickView() {
        if (!refs.quickViewModal) return;
        refs.quickViewModal.classList.remove('open');
        hideOverlay('quick-view');
        state.quickView.product = null;
    }

    function renderQuickViewSizes(product) {
        if (!refs.quickViewSizes) return;
        refs.quickViewSizes.innerHTML = '';
        product.sizes.forEach(size => {
            const button = document.createElement('button');
            button.type = 'button';
            button.className = `size-option${size === state.quickView.size ? ' selected' : ''}`;
            button.dataset.value = size;
            button.textContent = size;
            refs.quickViewSizes.appendChild(button);
        });
    }

    function renderQuickViewColors(product) {
        if (!refs.quickViewColors) return;
        refs.quickViewColors.innerHTML = '';
        product.colors.forEach(color => {
            const button = document.createElement('button');
            button.type = 'button';
            button.className = `color-option${color.value === state.quickView.color.value ? ' selected' : ''}`;
            button.style.background = color.value;
            button.dataset.value = color.value;
            button.title = color.name;
            refs.quickViewColors.appendChild(button);
        });
    }

    function updateQuickViewQty(delta) {
        const nextValue = state.quickView.quantity + delta;
        state.quickView.quantity = Math.max(1, nextValue);
        refs.quickViewQty && (refs.quickViewQty.textContent = state.quickView.quantity);
    }

    function openCart(shouldHighlight = false) {
        refs.cartSidebar?.classList.add('open');
        showOverlay('cart');
        if (shouldHighlight && refs.cartSidebar) {
            refs.cartSidebar.classList.add('ring-2', 'ring-blue-100');
            setTimeout(() => refs.cartSidebar?.classList.remove('ring-2', 'ring-blue-100'), 500);
        }
    }

    function closeCart() {
        refs.cartSidebar?.classList.remove('open');
        hideOverlay('cart');
    }

    function openFilterPanel() {
        refs.filterSidebar?.classList.add('open');
        showOverlay('filter');
    }

    function closeFilterPanel() {
        refs.filterSidebar?.classList.remove('open');
        hideOverlay('filter');
    }

    function closeAllPanels() {
        closeCart();
        closeQuickView();
        closeFilterPanel();
        closeProfilePanel();
        activePanels.clear();
        refs.overlay?.classList.add('hidden');
    }

    function showOverlay(context) {
        if (!refs.overlay) return;
        activePanels.add(context);
        refs.overlay.classList.remove('hidden');
    }

    function hideOverlay(context) {
        if (!refs.overlay) return;
        activePanels.delete(context);
        if (!activePanels.size) {
            refs.overlay.classList.add('hidden');
        }
    }

    function getProductById(id) {
        return productRegistry.get(id);
    }

    async function ensureBackendProduct(product) {
        if (!product) {
            return null;
        }
        if (typeof product.backendId === 'number' && !Number.isNaN(product.backendId)) {
            return product.backendId;
        }
        if (pendingProductSeeds.has(product.id)) {
            return pendingProductSeeds.get(product.id);
        }
        const payload = {
            name: product.name,
            category: product.category,
            price: Number(product.price || 0).toFixed(2),
            stock: Number.isFinite(product.stock) ? Math.max(0, Math.floor(product.stock)) : 0,
            status: product.status || 'ACTIVE',
            sku: product.sku || `SKU-${product.id}`,
            description: product.description,
            imageUrl: product.image
        };
        const seedPromise = submitProductSeed(payload)
            .then(response => {
                if (response?.id) {
                    product.backendId = Number(response.id);
                    productRegistry.set(product.id, product);
                }
                return product.backendId ?? null;
            })
            .catch(error => {
                console.error(error);
                return null;
            })
            .finally(() => {
                pendingProductSeeds.delete(product.id);
            });
        pendingProductSeeds.set(product.id, seedPromise);
        return seedPromise;
    }

    async function submitProductSeed(payload) {
        const response = await fetch('/api/products', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.message || 'Unable to register product in catalog.');
        }
        return response.json();
    }

    function renderStars(rating) {
        const fullStars = Math.floor(rating);
        const hasHalf = rating - fullStars >= 0.25 && rating - fullStars < 0.75;
        const emptyStars = 5 - fullStars - (hasHalf ? 1 : 0);
        let markup = '';
        for (let i = 0; i < fullStars; i++) {
            markup += '<i class="fas fa-star"></i>';
        }
        if (hasHalf) {
            markup += '<i class="fas fa-star-half-alt"></i>';
        }
        for (let i = 0; i < emptyStars; i++) {
            markup += '<i class="far fa-star"></i>';
        }
        return markup;
    }

    function renderBadge(badge) {
        if (!badge) return '';
        return `<span class="absolute top-3 left-3 px-3 py-1 rounded-full text-xs font-semibold text-white ${badge.colorClass}">${badge.text}</span>`;
    }

    function formatCurrency(value) {
        return `$${Number(value || 0).toFixed(2)}`;
    }

    function pulseCartIndicator() {
        if (!refs.cartCount) return;
        refs.cartCount.classList.remove('cart-count-pulse');
        void refs.cartCount.offsetWidth;
        refs.cartCount.classList.add('cart-count-pulse');
    }

    function openProfilePanel() {
        refs.profilePanel?.classList.remove('hidden');
    }

    function closeProfilePanel() {
        refs.profilePanel?.classList.add('hidden');
    }

    function displayProfileMessage(message, tone = 'success') {
        if (!refs.profileMessage) return;
        refs.profileMessage.textContent = message;
        refs.profileMessage.classList.remove('hidden', 'bg-red-50', 'text-red-700', 'border-red-200', 'bg-emerald-50', 'text-emerald-700', 'border-emerald-200');
        if (tone === 'error') {
            refs.profileMessage.classList.add('bg-red-50', 'text-red-700', 'border-red-200');
        } else {
            refs.profileMessage.classList.add('bg-emerald-50', 'text-emerald-700', 'border-emerald-200');
        }
        if (profileMessageTimeout) {
            clearTimeout(profileMessageTimeout);
        }
        profileMessageTimeout = setTimeout(() => {
            refs.profileMessage?.classList.add('hidden');
        }, 5000);
    }

    function applyProfileData(user) {
        if (!user || !refs.profileDetailsForm) {
            return;
        }
        if (refs.profileDetailsForm.fullName) {
            refs.profileDetailsForm.fullName.value = user.fullName;
        }
        if (refs.profileDetailsForm.email) {
            refs.profileDetailsForm.email.value = user.email;
        }
        if (refs.profileDetailsForm.phoneNumber) {
            refs.profileDetailsForm.phoneNumber.value = user.phoneNumber || '';
        }
        if (refs.profileNameDisplay) {
            refs.profileNameDisplay.textContent = user.fullName;
        }
        if (refs.profileEmailDisplay) {
            refs.profileEmailDisplay.textContent = user.email;
        }
    }

    async function submitJsonForm(url, payload) {
        const response = await fetch(url, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(payload)
        });
        const data = await response.json().catch(() => ({}));
        if (!response.ok) {
            const errorMessage = data.message || 'Unable to process request right now.';
            throw new Error(errorMessage);
        }
        return data;
    }

    function getOrCreateCartToken() {
        try {
            const existing = localStorage.getItem(CART_STORAGE_KEY);
            if (existing) {
                return existing;
            }
            const token = crypto.randomUUID?.() || `cart-${Date.now()}-${Math.random()}`;
            localStorage.setItem(CART_STORAGE_KEY, token);
            return token;
        } catch (error) {
            console.error('Unable to persist cart token', error);
            return `cart-${Date.now()}`;
        }
    }

    function resetCartSession() {
        try {
            const token = crypto.randomUUID?.() || `cart-${Date.now()}-${Math.random()}`;
            localStorage.setItem(CART_STORAGE_KEY, token);
            cartToken = token;
        } catch (error) {
            console.error('Unable to reset cart token', error);
        }
        state.cartItems = [];
        renderCartItems();
    }

})();

