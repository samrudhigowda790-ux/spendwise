(() => {
    const state = {
        currentPage: 'dashboard',
        categories: [],
        transactions: [],
        budgets: [],
        charts: {}
    };

    const currentMonthStr = () => {
        const now = new Date();
        return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
    };

    const todayStr = () => {
        const now = new Date();
        return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
    };

    const formatCurrency = (val) => {
        const num = Number(val) || 0;
        const abs = Math.abs(num).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        return (num < 0 ? '-₹' : '₹') + abs;
    };

    const escapeHtml = (str) => {
        if (str === null || str === undefined) return '';
        return String(str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    };

    let activeRequests = 0;
    const setLoading = (on) => {
        activeRequests += on ? 1 : -1;
        if (activeRequests < 0) activeRequests = 0;
        document.getElementById('loadingIndicator').classList.toggle('hidden', activeRequests === 0);
    };

    const showToast = (message, type = 'success') => {
        const container = document.getElementById('toastContainer');
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;
        toast.textContent = message;
        container.appendChild(toast);
        setTimeout(() => toast.remove(), 3500);
    };

    const getApiBaseUrl = () => {
        const raw = (window.SPENDWISE_CONFIG && window.SPENDWISE_CONFIG.apiBaseUrl) || '';
        return raw.trim().replace(/\/+$/, '');
    };

    async function api(path, options = {}) {
        setLoading(true);
        const url = `${getApiBaseUrl()}${path}`;
        try {
            let res;
            try {
                res = await fetch(url, {
                    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
                    ...options
                });
            } catch (networkErr) {
                throw new Error('Unable to reach the SpendWise backend. Please check your connection or backend URL.');
            }

            const contentType = res.headers.get('content-type') || '';
            const text = await res.text();
            let data = null;
            if (text && contentType.includes('application/json')) {
                try {
                    data = JSON.parse(text);
                } catch (parseErr) {
                    throw new Error(`Received invalid JSON from server (${res.status}).`);
                }
            }

            if (!res.ok) {
                if (data && data.message) {
                    throw new Error(data.message);
                }
                if (res.status === 404) {
                    throw new Error('API endpoint not found (404). Verify that the backend URL is configured.');
                }
                throw new Error(`Server error (${res.status}). Please try again.`);
            }
            return data;
        } finally {
            setLoading(false);
        }
    }

    const pageTitles = {
        dashboard: 'Overview',
        transactions: 'Transactions',
        categories: 'Categories',
        budgets: 'Budgets',
        goals: 'Savings Goals',
        analytics: 'Analytics'
    };

    window.navigateTo = (page) => {
        state.currentPage = page;
        document.querySelectorAll('.nav-item').forEach(btn => {
            btn.classList.toggle('active', btn.dataset.page === page);
        });
        document.querySelectorAll('.page').forEach(sec => {
            sec.classList.toggle('active', sec.id === `page-${page}`);
        });
        document.getElementById('topbarTitle').textContent = pageTitles[page] || 'SpendWise';
        closeMobileSidebar();
        refreshCurrentPage();
    };

    const closeMobileSidebar = () => {
        document.getElementById('sidebar').classList.remove('open');
        document.getElementById('sidebarBackdrop').classList.remove('open');
    };

    window.closeModal = (id) => {
        document.getElementById(id).classList.add('hidden');
    };

    const openConfirm = (message, onConfirm) => {
        document.getElementById('confirmMessage').textContent = message;
        const btn = document.getElementById('confirmActionBtn');
        const clone = btn.cloneNode(true);
        btn.parentNode.replaceChild(clone, btn);
        clone.addEventListener('click', async () => {
            closeModal('confirmModal');
            await onConfirm();
        });
        document.getElementById('confirmModal').classList.remove('hidden');
    };

    const renderChart = (canvasId, config) => {
        if (state.charts[canvasId]) {
            state.charts[canvasId].destroy();
        }
        const ctx = document.getElementById(canvasId);
        if (!ctx || typeof Chart === 'undefined') return;
        Chart.defaults.color = '#96958C';
        Chart.defaults.borderColor = '#252925';
        state.charts[canvasId] = new Chart(ctx, config);
    };

    const chartPalette = ['#C47B55', '#7D9B76', '#D6AD69', '#C46D5E', '#7E8D85', '#A96B52', '#5F7161'];

    async function loadCategories() {
        state.categories = await api('/api/categories');
        populateCategoryFilters();
    }

    function populateCategoryFilters() {
        const txFilter = document.getElementById('txCategoryFilter');
        const currentVal = txFilter.value;
        const uniqueNames = [...new Set(state.categories.map(c => c.name))];
        txFilter.innerHTML = '<option value="">All Categories</option>' +
            uniqueNames.map(name => `<option value="${escapeHtml(name)}">${escapeHtml(name)}</option>`).join('');
        txFilter.value = currentVal;
    }

    // PAGE 1: OVERVIEW
    async function loadDashboard() {
        const month = document.getElementById('dashboardMonthInput').value || currentMonthStr();
        document.getElementById('dashboardMonthInput').value = month;
        document.getElementById('dashBreakdownMonth').textContent = month;

        const data = await api(`/api/analytics/dashboard?month=${encodeURIComponent(month)}`);

        document.getElementById('dashTotalBalance').textContent = formatCurrency(data.totalBalance);
        document.getElementById('dashMonthIncome').textContent = formatCurrency(data.monthIncome);
        document.getElementById('dashMonthExpenses').textContent = formatCurrency(data.monthExpenses);

        const savEl = document.getElementById('dashMonthSavings');
        savEl.textContent = formatCurrency(data.monthSavings);
        savEl.className = 'hero-sub-val ' + (data.monthSavings >= 0 ? 'text-income' : 'text-expense');
        document.getElementById('dashStatusMessage').textContent = data.statusMessage || '';
        document.getElementById('dashSavingsRateBadge').textContent = `${Number(data.savingsRate || 0).toFixed(1)}% saved`;

        const insightsCard = document.getElementById('dashInsightsCard');
        const insightsGrid = document.getElementById('dashInsightsGrid');
        const insights = data.insights || [];
        if (insights.length > 0) {
            insightsCard.classList.remove('hidden');
            insightsGrid.innerHTML = insights.map(ins => `
                <div class="insight-item insight-${escapeHtml(ins.tone || 'neutral')}">
                    <div class="insight-title">${escapeHtml(ins.title)}</div>
                    <div class="insight-detail">${escapeHtml(ins.detail)}</div>
                </div>
            `).join('');
        } else {
            insightsCard.classList.add('hidden');
        }

        if (data.prevMonthHasData) {
            document.getElementById('dashIncomeCompare').textContent = `Prev (${data.prevMonth}): ${formatCurrency(data.prevMonthIncome)}`;
            document.getElementById('dashExpenseCompare').textContent = `Prev (${data.prevMonth}): ${formatCurrency(data.prevMonthExpenses)}`;
        } else {
            document.getElementById('dashIncomeCompare').textContent = 'Selected month inflows';
            document.getElementById('dashExpenseCompare').textContent = 'Selected month outflows';
        }

        const alertBanner = document.getElementById('dashboardAlertBanner');
        if (data.exceededBudgets && data.exceededBudgets.length > 0) {
            const names = data.exceededBudgets.map(b => `${b.category} (exceeded by ${formatCurrency(Math.abs(b.remainingAmount))})`).join(', ');
            alertBanner.innerHTML = `<span><strong>Budget Alert:</strong> ${escapeHtml(names)}</span><button class="link-btn" onclick="navigateTo('budgets')">View Budgets</button>`;
            alertBanner.classList.remove('hidden');
        } else {
            alertBanner.classList.add('hidden');
        }

        const isEmpty = data.transactionCount === 0;
        document.getElementById('dashboardEmptyState').classList.toggle('hidden', !isEmpty);
        document.getElementById('dashboardMainContent').classList.toggle('hidden', isEmpty);
        if (isEmpty) return;

        const series = data.monthlySeries || [];
        renderChart('dashIncomeExpenseChart', {
            type: 'bar',
            data: {
                labels: series.map(p => p.month),
                datasets: [
                    { label: 'Income', data: series.map(p => p.income), backgroundColor: '#7D9B76', borderRadius: 4 },
                    { label: 'Expenses', data: series.map(p => p.expenses), backgroundColor: '#C46D5E', borderRadius: 4 }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: 'bottom' } },
                scales: { y: { beginAtZero: true } }
            }
        });

        const breakdown = data.categoryBreakdown || {};
        const catLabels = Object.keys(breakdown);
        const catValues = Object.values(breakdown);
        renderChart('dashCategoryChart', {
            type: 'doughnut',
            data: {
                labels: catLabels.length ? catLabels : ['No Expenses'],
                datasets: [{
                    data: catValues.length ? catValues : [1],
                    backgroundColor: catValues.length ? catLabels.map((_, i) => chartPalette[i % chartPalette.length]) : ['#222420'],
                    borderWidth: 0
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                cutout: '66%',
                plugins: { legend: { position: 'bottom' } }
            }
        });

        const tbody = document.getElementById('dashRecentTxBody');
        const recent = data.recentTransactions || [];
        if (recent.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4" class="empty-inline">No recent transactions.</td></tr>';
        } else {
            tbody.innerHTML = recent.map(tx => `
                <tr>
                    <td>${escapeHtml(tx.date)}</td>
                    <td>${escapeHtml(tx.category)}</td>
                    <td>${escapeHtml(tx.description || tx.extraDetail || '—')}</td>
                    <td class="text-right ${tx.type === 'INCOME' ? 'text-income' : 'text-expense'}">
                        ${tx.type === 'INCOME' ? '+' : '-'}${formatCurrency(tx.amount)}
                    </td>
                </tr>
            `).join('');
        }

        const budgetList = document.getElementById('dashBudgetList');
        const budgets = data.budgets || [];
        if (budgets.length === 0) {
            budgetList.innerHTML = `
                <div class="empty-inline">
                    <p>No budgets set for ${escapeHtml(month)}.</p>
                    <button class="btn btn-secondary btn-sm" style="margin-top: 10px;" onclick="openBudgetModal()">Set First Budget</button>
                </div>
            `;
        } else {
            budgetList.innerHTML = budgets.map(b => renderBudgetProgressItem(b)).join('');
        }
    }

    function renderBudgetProgressItem(b) {
        const pct = Math.min(100, Math.max(0, b.usagePercentage));
        const cls = b.status === 'EXCEEDED' ? 'exceeded' : (b.status === 'APPROACHING' ? 'approaching' : 'normal');
        const badgeLabel = b.status === 'EXCEEDED' ? 'Exceeded' : (b.status === 'APPROACHING' ? 'Approaching' : 'On Track');
        return `
            <div>
                <div class="item-card-top">
                    <strong>${escapeHtml(b.category)}</strong>
                    <span class="badge badge-${cls}">${badgeLabel} (${b.usagePercentage.toFixed(0)}%)</span>
                </div>
                <div class="progress-track">
                    <div class="progress-fill progress-${cls}" style="width: ${pct}%"></div>
                </div>
                <div class="budget-numbers">
                    <span>Spent: ${formatCurrency(b.spentAmount)}</span>
                    <span>Limit: ${formatCurrency(b.budgetAmount)}</span>
                </div>
            </div>
        `;
    }

    // PAGE 2: TRANSACTIONS
    async function loadTransactions() {
        const type = document.getElementById('txTypeFilter').value;
        const category = document.getElementById('txCategoryFilter').value;
        const month = document.getElementById('txMonthFilter').value;
        const startDate = document.getElementById('txStartDateFilter').value;
        const endDate = document.getElementById('txEndDateFilter').value;
        const search = document.getElementById('txSearchInput').value.trim();

        const params = new URLSearchParams();
        if (type) params.set('type', type);
        if (category) params.set('category', category);
        if (month) params.set('month', month);
        if (startDate) params.set('startDate', startDate);
        if (endDate) params.set('endDate', endDate);
        if (search) params.set('search', search);

        const list = await api(`/api/transactions?${params.toString()}`);
        state.transactions = sortTransactions(list, document.getElementById('txSortSelect').value);
        renderTransactionsTable();
    }

    function sortTransactions(list, sortKey) {
        const copy = [...list];
        switch (sortKey) {
            case 'date-asc':
                return copy.sort((a, b) => a.date.localeCompare(b.date));
            case 'amount-desc':
                return copy.sort((a, b) => b.amount - a.amount);
            case 'amount-asc':
                return copy.sort((a, b) => a.amount - b.amount);
            default:
                return copy.sort((a, b) => b.date.localeCompare(a.date));
        }
    }

    function renderTransactionsTable() {
        const tbody = document.getElementById('txTableBody');
        const empty = document.getElementById('txEmptyState');
        if (state.transactions.length === 0) {
            tbody.innerHTML = '';
            empty.classList.remove('hidden');
            return;
        }
        empty.classList.add('hidden');
        tbody.innerHTML = state.transactions.map(tx => `
            <tr>
                <td>${escapeHtml(tx.date)}</td>
                <td><span class="badge ${tx.type === 'INCOME' ? 'badge-income' : 'badge-expense'}">${escapeHtml(tx.type)}</span></td>
                <td>${escapeHtml(tx.category)}</td>
                <td>
                    <div>${escapeHtml(tx.description || '—')}</div>
                    <div class="item-card-meta">${escapeHtml(tx.extraDetail || '')}</div>
                </td>
                <td class="text-right ${tx.type === 'INCOME' ? 'text-income' : 'text-expense'}">
                    <strong>${tx.type === 'INCOME' ? '+' : '-'}${formatCurrency(tx.amount)}</strong>
                </td>
                <td class="text-right">
                    <button class="btn btn-secondary btn-sm" onclick="openTransactionModal('${escapeHtml(tx.id)}')">Edit</button>
                    <button class="btn btn-secondary btn-sm" onclick="confirmDeleteTransaction('${escapeHtml(tx.id)}')">Delete</button>
                </td>
            </tr>
        `).join('');
    }

    function clearTxFieldErrors() {
        document.getElementById('txFormError').classList.add('hidden');
        ['txAmountError', 'txCategoryError', 'txDateError'].forEach(id => {
            const el = document.getElementById(id);
            el.textContent = '';
            el.classList.add('hidden');
        });
    }

    window.openTransactionModal = async (editId = null, defaultType = 'EXPENSE') => {
        if (state.categories.length === 0) {
            await loadCategories();
        }
        const form = document.getElementById('transactionForm');
        form.reset();
        clearTxFieldErrors();
        document.getElementById('txEditId').value = editId || '';
        document.getElementById('txModalTitle').textContent = editId ? 'Edit Transaction' : 'Add Transaction';
        document.getElementById('txDateInput').value = todayStr();

        if (editId) {
            const tx = state.transactions.find(t => t.id === editId) || await api(`/api/transactions/${encodeURIComponent(editId)}`);
            document.getElementById('txTypeInput').value = tx.type;
            document.getElementById('txAmountInput').value = tx.amount;
            document.getElementById('txDateInput').value = tx.date;
            document.getElementById('txDescInput').value = tx.description || '';
            document.getElementById('txSourceInput').value = tx.source || '';
            document.getElementById('txRecurringInput').checked = Boolean(tx.recurring);
            document.getElementById('txPaymentModeInput').value = tx.paymentMode || 'UPI';
            document.getElementById('txVendorInput').value = tx.vendor || '';
            syncTransactionModalType(tx.category);
        } else {
            document.getElementById('txTypeInput').value = defaultType || 'EXPENSE';
            syncTransactionModalType('General');
        }

        document.getElementById('transactionModal').classList.remove('hidden');
        document.getElementById('txAmountInput').focus();
    };

    function syncTransactionModalType(selectedCategory = 'General') {
        const type = document.getElementById('txTypeInput').value;
        document.getElementById('incomeFields').classList.toggle('hidden', type !== 'INCOME');
        document.getElementById('expenseFields').classList.toggle('hidden', type !== 'EXPENSE');

        const matching = state.categories.filter(c => c.type === type);
        const select = document.getElementById('txCategoryInput');
        if (matching.length === 0) {
            select.innerHTML = `<option value="">No ${type.toLowerCase()} categories available</option>`;
        } else {
            select.innerHTML = matching.map(c => `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`).join('');
            const hasSelected = matching.some(c => c.name === selectedCategory);
            if (hasSelected) {
                select.value = selectedCategory;
            } else if (matching.some(c => c.name === 'General')) {
                select.value = 'General';
            }
        }
    }

    window.confirmDeleteTransaction = (id) => {
        openConfirm(`Delete transaction ${id}? This will also update your monthly budgets and analytics.`, async () => {
            try {
                await api(`/api/transactions/${encodeURIComponent(id)}`, { method: 'DELETE' });
                showToast('Transaction deleted');
                await refreshCurrentPage();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });
    };

    // PAGE 3: CATEGORIES
    async function loadCategoriesPage() {
        await loadCategories();
        const incomeCats = state.categories.filter(c => c.type === 'INCOME');
        const expenseCats = state.categories.filter(c => c.type === 'EXPENSE');

        document.getElementById('incomeCatCount').textContent = incomeCats.length;
        document.getElementById('expenseCatCount').textContent = expenseCats.length;

        document.getElementById('incomeCategoriesGrid').innerHTML = incomeCats.map(renderCategoryCard).join('');
        document.getElementById('expenseCategoriesGrid').innerHTML = expenseCats.map(renderCategoryCard).join('');
    }

    function renderCategoryCard(c) {
        const originBadge = c.builtIn
            ? '<span class="badge badge-builtin">Built-in</span>'
            : '<span class="badge badge-custom">Custom</span>';
        const actions = c.builtIn
            ? '<span class="item-card-meta">Default category</span>'
            : `<button class="btn btn-secondary btn-sm" onclick="openCategoryModal(${c.id})">Edit</button>
               <button class="btn btn-secondary btn-sm" onclick="confirmDeleteCategory(${c.id}, '${escapeHtml(c.name)}')">Delete</button>`;

        return `
            <article class="item-card">
                <div class="item-card-top">
                    <div>
                        <div class="item-card-title">${escapeHtml(c.name)}</div>
                        <div class="item-card-meta">${c.transactionCount} transaction(s) &middot; ${formatCurrency(c.totalAmount)}</div>
                    </div>
                    ${originBadge}
                </div>
                <div class="item-card-actions">${actions}</div>
            </article>
        `;
    }

    window.openCategoryModal = (editId = null) => {
        document.getElementById('categoryForm').reset();
        document.getElementById('catEditId').value = editId || '';
        document.getElementById('catFormError').classList.add('hidden');
        document.getElementById('catModalTitle').textContent = editId ? 'Edit Custom Category' : 'Add Custom Category';

        if (editId) {
            const cat = state.categories.find(c => c.id === editId);
            if (cat) {
                document.getElementById('catNameInput').value = cat.name;
                document.getElementById('catTypeInput').value = cat.type;
            }
        }
        document.getElementById('categoryModal').classList.remove('hidden');
        document.getElementById('catNameInput').focus();
    };

    window.confirmDeleteCategory = (id, name) => {
        openConfirm(`Delete custom category "${name}"? Categories with existing transactions or budgets cannot be deleted.`, async () => {
            try {
                await api(`/api/categories/${id}`, { method: 'DELETE' });
                showToast('Category deleted');
                await loadCategoriesPage();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });
    };

    // PAGE 4: BUDGETS
    async function loadBudgetsPage() {
        const month = document.getElementById('budgetMonthFilter').value;
        const url = month ? `/api/analytics/budgets?month=${encodeURIComponent(month)}` : '/api/analytics/budgets';
        const data = await api(url);

        document.getElementById('budgetTotalLimit').textContent = formatCurrency(data.totalBudget);
        document.getElementById('budgetTotalSpent').textContent = formatCurrency(data.totalSpent);
        const remEl = document.getElementById('budgetTotalRemaining');
        remEl.textContent = formatCurrency(data.totalRemaining);
        remEl.className = 'kpi-value ' + (data.totalRemaining >= 0 ? 'text-income' : 'text-expense');
        document.getElementById('budgetExceededCount').textContent = data.exceededCount;

        state.budgets = data.budgets || [];
        const grid = document.getElementById('budgetsGrid');
        const empty = document.getElementById('budgetsEmptyState');
        if (state.budgets.length === 0) {
            grid.innerHTML = '';
            empty.classList.remove('hidden');
            return;
        }
        empty.classList.add('hidden');
        grid.innerHTML = state.budgets.map(b => `
            <article class="item-card">
                <div class="item-card-meta">${escapeHtml(b.month)}</div>
                ${renderBudgetProgressItem(b)}
                <div class="budget-numbers">
                    <span>Remaining</span>
                    <strong class="${b.remainingAmount >= 0 ? 'text-income' : 'text-expense'}">${formatCurrency(b.remainingAmount)}</strong>
                </div>
                <div class="item-card-actions">
                    <button class="btn btn-secondary btn-sm" onclick="openBudgetModal('${escapeHtml(b.id)}')">Edit Limit</button>
                    <button class="btn btn-secondary btn-sm" onclick="confirmDeleteBudget('${escapeHtml(b.id)}', '${escapeHtml(b.category)}', '${escapeHtml(b.month)}')">Delete</button>
                </div>
            </article>
        `).join('');
    }

    window.openBudgetModal = async (editId = null) => {
        if (state.categories.length === 0) {
            await loadCategories();
        }
        const expenseCats = state.categories.filter(c => c.type === 'EXPENSE');
        const catSelect = document.getElementById('budgetCategoryInput');
        catSelect.innerHTML = expenseCats.map(c => `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`).join('');

        document.getElementById('budgetForm').reset();
        document.getElementById('budgetEditId').value = editId || '';
        document.getElementById('budgetFormError').classList.add('hidden');
        document.getElementById('budgetMonthInput').value = document.getElementById('budgetMonthFilter').value || currentMonthStr();

        if (editId) {
            const b = state.budgets.find(item => item.id === editId);
            document.getElementById('budgetModalTitle').textContent = 'Edit Monthly Budget';
            if (b) {
                catSelect.value = b.category;
                catSelect.disabled = true;
                document.getElementById('budgetMonthInput').value = b.month;
                document.getElementById('budgetMonthInput').disabled = true;
                document.getElementById('budgetAmountInput').value = b.budgetAmount;
            }
        } else {
            document.getElementById('budgetModalTitle').textContent = 'Set Monthly Budget';
            catSelect.disabled = false;
            document.getElementById('budgetMonthInput').disabled = false;
        }
        document.getElementById('budgetModal').classList.remove('hidden');
    };

    window.confirmDeleteBudget = (id, category, month) => {
        openConfirm(`Delete budget for "${category}" (${month})?`, async () => {
            try {
                await api(`/api/budgets/${encodeURIComponent(id)}`, { method: 'DELETE' });
                showToast('Budget deleted');
                await loadBudgetsPage();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });
    };

    // PAGE 4B: GOALS
    async function loadGoalsPage() {
        const goals = await api('/api/goals');
        const grid = document.getElementById('goalsGrid');
        const empty = document.getElementById('goalsEmptyState');
        if (!goals || goals.length === 0) {
            grid.innerHTML = '';
            empty.classList.remove('hidden');
            return;
        }
        empty.classList.add('hidden');
        grid.innerHTML = goals.map(g => {
            const cls = g.status === 'COMPLETED' ? 'normal' : 'approaching';
            const badgeText = g.status === 'COMPLETED' ? 'Completed' : `${g.progressPercentage.toFixed(0)}%`;
            return `
                <article class="item-card">
                    <div class="item-card-top">
                        <div>
                            <div class="item-card-title">${escapeHtml(g.name)}</div>
                            <div class="item-card-meta">Target date: ${escapeHtml(g.targetDate)}</div>
                        </div>
                        <span class="badge badge-${cls}">${badgeText}</span>
                    </div>
                    <div class="progress-track">
                        <div class="progress-fill progress-normal" style="width: ${g.progressPercentage}%"></div>
                    </div>
                    <div class="budget-numbers">
                        <span>Saved: ${formatCurrency(g.currentAmount)}</span>
                        <span>Goal: ${formatCurrency(g.targetAmount)}</span>
                    </div>
                    <div class="budget-numbers">
                        <span>Remaining</span>
                        <strong>${formatCurrency(g.remainingAmount)}</strong>
                    </div>
                    <div class="item-card-actions">
                        <button class="btn btn-primary btn-sm" onclick="openContributeModal('${escapeHtml(g.id)}')">Add Funds</button>
                        <button class="btn btn-secondary btn-sm" onclick="confirmDeleteGoal('${escapeHtml(g.id)}', '${escapeHtml(g.name)}')">Delete</button>
                    </div>
                </article>
            `;
        }).join('');
    }

    window.openGoalModal = () => {
        document.getElementById('goalForm').reset();
        document.getElementById('goalFormError').classList.add('hidden');
        document.getElementById('goalModal').classList.remove('hidden');
        document.getElementById('goalNameInput').focus();
    };

    window.openContributeModal = (id) => {
        document.getElementById('goalContributeForm').reset();
        document.getElementById('goalContributeId').value = id;
        document.getElementById('goalContributeError').classList.add('hidden');
        document.getElementById('goalContributeModal').classList.remove('hidden');
        document.getElementById('goalContributeAmount').focus();
    };

    window.confirmDeleteGoal = (id, name) => {
        openConfirm(`Delete savings goal "${name}"?`, async () => {
            try {
                await api(`/api/goals/${encodeURIComponent(id)}`, { method: 'DELETE' });
                showToast('Goal deleted');
                await loadGoalsPage();
            } catch (err) {
                showToast(err.message, 'error');
            }
        });
    };

    // PAGE 5: ANALYTICS
    async function loadAnalyticsPage() {
        const month = document.getElementById('analyticsMonthInput').value || currentMonthStr();
        document.getElementById('analyticsMonthInput').value = month;

        const [monthly, overall] = await Promise.all([
            api(`/api/analytics/monthly?month=${encodeURIComponent(month)}`),
            api('/api/analytics/overall')
        ]);

        document.getElementById('anMonthIncome').textContent = formatCurrency(monthly.totalIncome);
        document.getElementById('anMonthExpenses').textContent = formatCurrency(monthly.totalExpenses);
        const savEl = document.getElementById('anMonthSavings');
        savEl.textContent = formatCurrency(monthly.netSavings);
        savEl.className = 'kpi-value ' + (monthly.netSavings >= 0 ? 'text-income' : 'text-expense');

        document.getElementById('anHighestCategory').textContent = monthly.highestExpenseCategory || '—';
        document.getElementById('anHighestAmount').textContent = monthly.highestExpenseCategory
            ? formatCurrency(monthly.highestExpenseAmount)
            : 'No expenses in ' + month;

        const series = monthly.monthlySeries || [];
        renderChart('anTrendChart', {
            type: 'line',
            data: {
                labels: series.map(s => s.month),
                datasets: [
                    { label: 'Income', data: series.map(s => s.income), borderColor: '#7D9B76', backgroundColor: 'rgba(125,155,118,0.12)', tension: 0.3 },
                    { label: 'Expenses', data: series.map(s => s.expenses), borderColor: '#C46D5E', backgroundColor: 'rgba(196,109,94,0.12)', tension: 0.3 },
                    { label: 'Net Cash Flow', data: series.map(s => s.savings), borderColor: '#C47B55', borderDash: [5, 5], tension: 0.3 }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { position: 'bottom' } }
            }
        });

        const catMap = monthly.categoryBreakdown || {};
        const catKeys = Object.keys(catMap);
        const catVals = Object.values(catMap);
        renderChart('anCategoryChart', {
            type: 'bar',
            data: {
                labels: catKeys.length ? catKeys : ['No Expenses'],
                datasets: [{
                    label: 'Expenses (₹)',
                    data: catVals.length ? catVals : [0],
                    backgroundColor: catKeys.map((_, i) => chartPalette[i % chartPalette.length]),
                    borderRadius: 4
                }]
            },
            options: {
                indexAxis: 'y',
                responsive: true,
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: { x: { beginAtZero: true } }
            }
        });

        document.getElementById('anOverallCount').textContent = `${overall.totalTransactions} Transactions`;
        document.getElementById('anOverallIncome').textContent = formatCurrency(overall.totalIncome);
        document.getElementById('anOverallExpenses').textContent = formatCurrency(overall.totalExpenses);
        const balEl = document.getElementById('anOverallBalance');
        balEl.textContent = formatCurrency(overall.netBalance);
        balEl.className = 'kpi-value ' + (overall.netBalance >= 0 ? 'text-income' : 'text-expense');
        document.getElementById('anOverallStatus').textContent = overall.statusMessage || '';
    }

    async function refreshCurrentPage() {
        try {
            if (state.currentPage === 'dashboard') await loadDashboard();
            else if (state.currentPage === 'transactions') await loadTransactions();
            else if (state.currentPage === 'categories') await loadCategoriesPage();
            else if (state.currentPage === 'budgets') await loadBudgetsPage();
            else if (state.currentPage === 'goals') await loadGoalsPage();
            else if (state.currentPage === 'analytics') await loadAnalyticsPage();
        } catch (err) {
            showToast(err.message, 'error');
        }
    }

    function initEvents() {
        document.querySelectorAll('.nav-item').forEach(btn => {
            btn.addEventListener('click', () => navigateTo(btn.dataset.page));
        });

        document.getElementById('openSidebarBtn').addEventListener('click', () => {
            document.getElementById('sidebar').classList.add('open');
            document.getElementById('sidebarBackdrop').classList.add('open');
        });
        document.getElementById('closeSidebarBtn').addEventListener('click', closeMobileSidebar);
        document.getElementById('sidebarBackdrop').addEventListener('click', closeMobileSidebar);

        document.getElementById('globalAddTxBtn').addEventListener('click', () => openTransactionModal());
        document.getElementById('sidebarAddTxBtn').addEventListener('click', () => openTransactionModal());

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                ['transactionModal', 'categoryModal', 'budgetModal', 'goalModal', 'goalContributeModal', 'confirmModal'].forEach(closeModal);
            }
        });

        document.getElementById('dashboardMonthInput').addEventListener('change', loadDashboard);
        document.getElementById('analyticsMonthInput').addEventListener('change', loadAnalyticsPage);
        document.getElementById('budgetMonthFilter').addEventListener('change', loadBudgetsPage);
        document.getElementById('budgetShowAllBtn').addEventListener('click', () => {
            document.getElementById('budgetMonthFilter').value = '';
            loadBudgetsPage();
        });

        ['txTypeFilter', 'txCategoryFilter', 'txMonthFilter', 'txStartDateFilter', 'txEndDateFilter'].forEach(id => {
            document.getElementById(id).addEventListener('change', loadTransactions);
        });
        document.getElementById('txSearchInput').addEventListener('input', loadTransactions);
        document.getElementById('txSortSelect').addEventListener('change', () => {
            state.transactions = sortTransactions(state.transactions, document.getElementById('txSortSelect').value);
            renderTransactionsTable();
        });
        document.getElementById('txResetFiltersBtn').addEventListener('click', () => {
            document.getElementById('txSearchInput').value = '';
            document.getElementById('txTypeFilter').value = '';
            document.getElementById('txCategoryFilter').value = '';
            document.getElementById('txMonthFilter').value = '';
            document.getElementById('txStartDateFilter').value = '';
            document.getElementById('txEndDateFilter').value = '';
            document.getElementById('txSortSelect').value = 'date-desc';
            loadTransactions();
        });
        document.getElementById('txExportCsvBtn').addEventListener('click', () => {
            window.location.href = `${getApiBaseUrl()}/api/transactions/export`;
        });

        document.getElementById('txTypeInput').addEventListener('change', () => syncTransactionModalType('General'));

        document.getElementById('transactionForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            clearTxFieldErrors();

            const amountRaw = document.getElementById('txAmountInput').value;
            const amount = parseFloat(amountRaw);
            const category = document.getElementById('txCategoryInput').value;
            const date = document.getElementById('txDateInput').value;

            let hasError = false;
            if (!amountRaw || isNaN(amount) || amount <= 0) {
                const el = document.getElementById('txAmountError');
                el.textContent = 'Enter an amount greater than zero.';
                el.classList.remove('hidden');
                hasError = true;
            }
            if (!category) {
                const el = document.getElementById('txCategoryError');
                el.textContent = 'Please select a category.';
                el.classList.remove('hidden');
                hasError = true;
            }
            if (!date) {
                const el = document.getElementById('txDateError');
                el.textContent = 'Please select a valid date.';
                el.classList.remove('hidden');
                hasError = true;
            }
            if (hasError) return;

            const editId = document.getElementById('txEditId').value;
            const payload = {
                type: document.getElementById('txTypeInput').value,
                amount,
                category,
                date,
                description: document.getElementById('txDescInput').value,
                source: document.getElementById('txSourceInput').value,
                recurring: document.getElementById('txRecurringInput').checked,
                paymentMode: document.getElementById('txPaymentModeInput').value,
                vendor: document.getElementById('txVendorInput').value
            };

            try {
                if (editId) {
                    await api(`/api/transactions/${encodeURIComponent(editId)}`, { method: 'PUT', body: JSON.stringify(payload) });
                    showToast('Transaction updated');
                } else {
                    await api('/api/transactions', { method: 'POST', body: JSON.stringify(payload) });
                    showToast('Transaction saved');
                }
                closeModal('transactionModal');
                await refreshCurrentPage();
            } catch (err) {
                const errBox = document.getElementById('txFormError');
                errBox.textContent = err.message;
                errBox.classList.remove('hidden');
            }
        });

        document.getElementById('categoryForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const errBox = document.getElementById('catFormError');
            errBox.classList.add('hidden');

            const editId = document.getElementById('catEditId').value;
            const payload = {
                name: document.getElementById('catNameInput').value,
                type: document.getElementById('catTypeInput').value
            };

            try {
                if (editId) {
                    await api(`/api/categories/${editId}`, { method: 'PUT', body: JSON.stringify(payload) });
                    showToast('Category updated');
                } else {
                    await api('/api/categories', { method: 'POST', body: JSON.stringify(payload) });
                    showToast('Custom category created');
                }
                closeModal('categoryModal');
                await loadCategories();
                await refreshCurrentPage();
            } catch (err) {
                errBox.textContent = err.message;
                errBox.classList.remove('hidden');
            }
        });

        document.getElementById('budgetForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const errBox = document.getElementById('budgetFormError');
            errBox.classList.add('hidden');

            const editId = document.getElementById('budgetEditId').value;
            const payload = {
                category: document.getElementById('budgetCategoryInput').value,
                month: document.getElementById('budgetMonthInput').value,
                amount: parseFloat(document.getElementById('budgetAmountInput').value)
            };

            try {
                if (editId) {
                    await api(`/api/budgets/${encodeURIComponent(editId)}`, { method: 'PUT', body: JSON.stringify(payload) });
                    showToast('Budget updated');
                } else {
                    await api('/api/budgets', { method: 'POST', body: JSON.stringify(payload) });
                    showToast('Budget saved');
                }
                closeModal('budgetModal');
                await refreshCurrentPage();
            } catch (err) {
                errBox.textContent = err.message;
                errBox.classList.remove('hidden');
            }
        });

        document.getElementById('goalForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const errBox = document.getElementById('goalFormError');
            errBox.classList.add('hidden');
            const payload = {
                name: document.getElementById('goalNameInput').value,
                targetAmount: parseFloat(document.getElementById('goalTargetInput').value),
                currentAmount: parseFloat(document.getElementById('goalCurrentInput').value) || 0,
                targetDate: document.getElementById('goalDateInput').value
            };
            try {
                await api('/api/goals', { method: 'POST', body: JSON.stringify(payload) });
                showToast('Savings goal created');
                closeModal('goalModal');
                await loadGoalsPage();
            } catch (err) {
                errBox.textContent = err.message;
                errBox.classList.remove('hidden');
            }
        });

        document.getElementById('goalContributeForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const errBox = document.getElementById('goalContributeError');
            errBox.classList.add('hidden');
            const id = document.getElementById('goalContributeId').value;
            const amount = parseFloat(document.getElementById('goalContributeAmount').value);
            try {
                await api(`/api/goals/${encodeURIComponent(id)}/contribute`, { method: 'POST', body: JSON.stringify({ amount }) });
                showToast('Contribution added');
                closeModal('goalContributeModal');
                await loadGoalsPage();
            } catch (err) {
                errBox.textContent = err.message;
                errBox.classList.remove('hidden');
            }
        });
    }

    async function init() {
        document.getElementById('topbarDate').textContent = new Date().toLocaleDateString('en-IN', {
            weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
        });
        const curMonth = currentMonthStr();
        document.getElementById('dashboardMonthInput').value = curMonth;
        document.getElementById('analyticsMonthInput').value = curMonth;
        document.getElementById('budgetMonthFilter').value = curMonth;

        initEvents();
        try {
            await api('/api/health');
            await loadCategories();
            await loadDashboard();
        } catch (err) {
            showToast('Failed to connect to SpendWise backend: ' + err.message, 'error');
        }
    }

    document.addEventListener('DOMContentLoaded', init);
})();
