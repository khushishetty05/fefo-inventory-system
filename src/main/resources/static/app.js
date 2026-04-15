/**
 * app.js — FEFO Food Waste Manager
 * ════════════════════════════════════════════════════════════════
 * Place in: src/main/resources/static/app.js
 *
 * Pure Vanilla JavaScript (ES6+). No frameworks, no build tools.
 *
 * Responsibilities:
 *  1. On page load → populate the Item dropdown via GET /api/items/1
 *  2. On page load → populate the Alerts panel via GET /api/alerts/1
 *  3. On form submit → POST /api/consume, then refresh alerts + activity log
 *
 * The OUTLET_ID constant is the only value to change if you want
 * to test a different outlet without modifying anything else.
 */

// ── Configuration ─────────────────────────────────────────────
let OUTLET_ID = null;                          // Resolved dynamically from session
const BASE_URL  = 'http://localhost:8080';    // Spring Boot server

// ── DOM Element References ────────────────────────────────────
// Grabbed once at the top to avoid repeated querySelector calls.
const itemSelect      = document.getElementById('itemSelect');
const quantityInput   = document.getElementById('quantityInput');
const logTypeSelect   = document.getElementById('logTypeSelect');
const unitLabel       = document.getElementById('unitLabel');
const submitBtn       = document.getElementById('submitBtn');
const statusMessage   = document.getElementById('statusMessage');
const alertsContainer = document.getElementById('alertsContainer');
const alertSpinner    = document.getElementById('alertSpinner');
const recentLog       = document.getElementById('recentLog');
const consumeForm     = document.getElementById('consumeForm');

// Inventory Stats section
const inventoryStatsGrid = document.getElementById('inventoryStatsGrid');
const statsSpinner       = document.getElementById('statsSpinner');

// Wastage Ledger section
const wastagePeriodSelect = document.getElementById('wastagePeriodSelect');
const totalLossDisplay    = document.getElementById('totalLossDisplay');
const wastageSpinner      = document.getElementById('wastageSpinner');
const wastageTableBody    = document.getElementById('wastageTableBody');

// ── In-memory state ───────────────────────────────────────────
// We store the fetched items so we can look up the unit label
// immediately when the dropdown changes, without a second API call.
let itemsData = [];    // Array of { itemId, name, unit, outletId }

// Activity log — stores the last 5 consume actions shown in the
// "Recent Activity" panel (purely client-side, not persisted).
let activityLog = [];

// ══════════════════════════════════════════════════════════════
// ① PAGE LOAD INITIALISATION
//    First fetches the authenticated user's profile to discover
//    their outlet_id, then loads all dashboard data in parallel.
// ══════════════════════════════════════════════════════════════
document.addEventListener('DOMContentLoaded', async () => {

    // ── Step 1: Fetch the current user's profile ─────────────
    try {
        const meResponse = await fetch(`${BASE_URL}/api/auth/me`);
        if (!meResponse.ok) {
            throw new Error('Session expired or not authenticated.');
        }
        const profile = await meResponse.json();
        OUTLET_ID = profile.outletId;

        // Update the navbar to show the outlet name
        const navbarBrand = document.querySelector('.navbar-brand');
        if (navbarBrand && profile.outletName) {
            navbarBrand.textContent = `🍽️ ${profile.outletName}`;
        }

    } catch (error) {
        console.error('Failed to load user profile:', error);
        // Redirect to login if session is invalid
        window.location.href = '/login';
        return;
    }

    // ── Step 2: Load all dashboard data in parallel ──────────
    Promise.all([
        fetchItems(),
        fetchAlerts(),
        fetchInventoryStats(),
        fetchWastageLedger()
    ]).catch(err => {
        console.error('Initialisation error:', err);
    });

    // Attach the form submit listener (defined below in section ③)
    consumeForm.addEventListener('submit', handleFormSubmit);

    // When the item dropdown changes, update the unit label
    itemSelect.addEventListener('change', updateUnitLabel);

    // When the wastage period dropdown changes, re-fetch the ledger
    wastagePeriodSelect.addEventListener('change', fetchWastageLedger);
});

// ══════════════════════════════════════════════════════════════
// ② FETCH ITEMS — GET /api/items/{outlet_id}
//    Populates the ingredient <select> dropdown and the stock table.
// ══════════════════════════════════════════════════════════════
async function fetchItems() {
    try {
        // async/await makes the fetch chain read like synchronous code.
        const response = await fetch(`${BASE_URL}/api/items/${OUTLET_ID}`);

        // If the server returned a non-2xx status, treat it as an error.
        if (!response.ok) {
            throw new Error(`Server error ${response.status} fetching items.`);
        }

        // response.json() parses the JSON body into a JavaScript array.
        itemsData = await response.json();

        // ── Populate the Dropdown ──
        // Clear the placeholder option first.
        itemSelect.innerHTML = '<option value="">— Select an ingredient —</option>';

        // Add one <option> per item returned by the API.
        itemsData.forEach(item => {
            const option = document.createElement('option');
            option.value       = item.itemId;        // sent in the POST payload
            option.textContent = `${item.name} (${item.unit})`;
            option.dataset.unit = item.unit;         // store unit for the label
            itemSelect.appendChild(option);
        });

    } catch (error) {
        // If fetch fails (e.g., server is down), show a fallback message.
        itemSelect.innerHTML = '<option value="">⚠️ Could not load items</option>';
        console.error('fetchItems error:', error);
    }
}

// ── updateUnitLabel ───────────────────────────────────────────
// Reads the data-unit attribute of the selected option and
// updates the small label next to the quantity input.
function updateUnitLabel() {
    const selectedOption = itemSelect.options[itemSelect.selectedIndex];
    unitLabel.textContent = selectedOption?.dataset?.unit || '—';
}

// ══════════════════════════════════════════════════════════════
// ③ FETCH ALERTS — GET /api/alerts/{outlet_id}
//    Clears the alerts container and re-renders every alert card.
//    Called on page load AND after every successful form submit.
// ══════════════════════════════════════════════════════════════
async function fetchAlerts() {
    // Show the spinner while the request is in-flight
    alertSpinner.classList.remove('d-none');

    try {
        const response = await fetch(`${BASE_URL}/api/alerts/${OUTLET_ID}`);

        if (!response.ok) {
            throw new Error(`Server error ${response.status} fetching alerts.`);
        }

        const alerts = await response.json();   // Array of AlertResponse DTOs

        // Clear the container before re-rendering
        alertsContainer.innerHTML = '';

        if (alerts.length === 0) {
            // Happy path — no expiring items
            alertsContainer.innerHTML = `
                <div class="no-alerts">
                    <span class="checkmark">✅</span>
                    <strong>All clear!</strong>
                    <p class="text-muted mt-1 mb-0">No items expiring within 48 hours.</p>
                </div>`;
            return;
        }

        // Render one alert card per expiring batch
        alerts.forEach(alert => renderAlertCard(alert));

    } catch (error) {
        alertsContainer.innerHTML = `
            <div class="alert alert-danger">
                ⚠️ Could not load alerts. Is the server running?
            </div>`;
        console.error('fetchAlerts error:', error);
    } finally {
        // Always hide the spinner when the fetch finishes (success or error)
        alertSpinner.classList.add('d-none');
    }
}

// ── renderAlertCard ───────────────────────────────────────────
// Creates and injects one alert card <div> into the alerts panel.
// Uses template literals for clean, readable HTML generation.
//
// @param {Object} alert  — AlertResponse JSON object from the API
//   { batchId, itemId, itemName, unit, quantityRemaining, expiryDate, costPerUnit }
function renderAlertCard(alert) {

    // Format the expiry date for display (e.g., "18 Jun 2025")
    const expiryFormatted = new Date(alert.expiryDate).toLocaleDateString('en-IN', {
        day:   'numeric',
        month: 'short',
        year:  'numeric'
    });

    // Calculate the estimated waste cost (quantityRemaining × costPerUnit)
    const wasteCost = (alert.quantityRemaining * alert.costPerUnit).toFixed(2);

    // Build the card HTML using a template literal
    const card = document.createElement('div');
    card.className = 'alert-card';
    card.innerHTML = `
        <div class="d-flex justify-content-between align-items-start">
            <span class="item-name">${escapeHtml(alert.itemName)}</span>
            <span class="expiry-badge">Expires: ${expiryFormatted}</span>
        </div>
        <div class="detail-row">
            📦 Remaining: <strong>${alert.quantityRemaining} ${escapeHtml(alert.unit)}</strong>
            &nbsp;|&nbsp;
            💰 Est. loss if wasted: <strong>₹${wasteCost}</strong>
        </div>
        <div class="detail-row text-muted">
            Batch #${alert.batchId} &nbsp;·&nbsp; ₹${alert.costPerUnit}/${escapeHtml(alert.unit)}
        </div>
    `;

    alertsContainer.appendChild(card);
}

// ══════════════════════════════════════════════════════════════
// ④ FORM SUBMIT — POST /api/consume
//    Collects form values, validates client-side, sends the JSON
//    payload, then updates the UI based on the API response.
// ══════════════════════════════════════════════════════════════
async function handleFormSubmit(event) {

    // Prevent the browser's default form-POST navigation
    event.preventDefault();

    // ── Client-side validation ────────────────────────────────
    const itemId      = parseInt(itemSelect.value, 10);
    const quantity    = parseFloat(quantityInput.value);
    const logType     = logTypeSelect.value;

    if (!itemId) {
        showStatus('Please select an ingredient.', 'danger');
        return;
    }
    if (isNaN(quantity) || quantity <= 0) {
        showStatus('Please enter a valid quantity greater than 0.', 'danger');
        return;
    }

    // ── Build the JSON payload ────────────────────────────────
    // Must match ConsumeRequest fields (camelCase, not snake_case,
    // because Jackson maps to the Java setter names).
    const payload = {
        itemId:      itemId,
        quantityUsed: quantity,
        logType:     logType,
        outletId:    OUTLET_ID
    };

    // ── Disable the button while the request is in-flight ────
    submitBtn.disabled    = true;
    submitBtn.textContent = '⏳ Processing…';

    try {
        const response = await fetch(`${BASE_URL}/api/consume`, {
            method:  'POST',
            headers: { 'Content-Type': 'application/json' },
            body:    JSON.stringify(payload)   // serialise payload to JSON string
        });

        // Parse the response body regardless of status code
        const data = await response.json();

        if (response.ok) {
            // ── SUCCESS ──────────────────────────────────────
            showStatus(`✅ ${data.message}`, 'success');

            // Add an entry to the activity log (top of the list)
            const itemName = itemSelect.options[itemSelect.selectedIndex].textContent;
            addActivityEntry(itemName, quantity, logType);

            // Reset the form fields for the next entry
            consumeForm.reset();
            unitLabel.textContent = '—';

            // Refresh the alerts panel — stock has changed, alerts may update
            fetchAlerts();

            // Refresh the inventory stats — quantities have changed
            fetchInventoryStats();

            // Refresh the wastage ledger — new wastage might have been logged
            fetchWastageLedger();

        } else {
            // ── API ERROR (e.g., HTTP 400 insufficient stock) ─
            showStatus(`❌ ${data.error}`, 'danger');
        }

    } catch (error) {
        // Network error (e.g., server unreachable)
        showStatus('❌ Network error. Is the server running?', 'danger');
        console.error('POST /api/consume error:', error);

    } finally {
        // Always re-enable the button
        submitBtn.disabled    = false;
        submitBtn.textContent = '⚡ Submit (FEFO)';
    }
}

// ── addActivityEntry ──────────────────────────────────────────
// Prepends a new line to the "Recent Activity" <ul>.
// Keeps a maximum of 5 entries to avoid clutter.
//
// @param {string} itemName   — human-readable ingredient name
// @param {number} quantity   — how much was used
// @param {string} logType    — 'billed' or 'wastage'
function addActivityEntry(itemName, quantity, logType) {

    const timestamp = new Date().toLocaleTimeString('en-IN');
    const badge     = logType === 'billed'
        ? '<span class="badge bg-success">billed</span>'
        : '<span class="badge bg-warning text-dark">wastage</span>';

    // Remove the "No activity yet" placeholder if it's still there
    const placeholder = recentLog.querySelector('.fst-italic');
    if (placeholder) placeholder.remove();

    // Build the list item
    const li = document.createElement('li');
    li.className = 'list-group-item d-flex justify-content-between align-items-center';
    li.innerHTML = `
        <span>${itemName} — <strong>${quantity}</strong></span>
        <span>${badge} <small class="text-muted ms-1">${timestamp}</small></span>
    `;

    // Insert at the top (newest first)
    recentLog.insertBefore(li, recentLog.firstChild);

    // Trim to last 5 entries
    while (recentLog.children.length > 5) {
        recentLog.removeChild(recentLog.lastChild);
    }
}

// ── showStatus ────────────────────────────────────────────────
// Displays a Bootstrap alert in the #statusMessage div below the form.
// Auto-dismisses after 5 seconds to keep the UI clean.
//
// @param {string} message   — the text to display
// @param {string} type      — 'success' | 'danger' | 'warning' | 'info'
function showStatus(message, type) {
    statusMessage.className    = `alert alert-${type}`;   // e.g. "alert alert-success"
    statusMessage.textContent  = message;
    statusMessage.classList.remove('d-none');

    // Auto-hide after 5 seconds
    setTimeout(() => {
        statusMessage.classList.add('d-none');
    }, 5000);
}

// ── escapeHtml ────────────────────────────────────────────────
// Security helper: escapes user-provided strings before inserting
// them into innerHTML to prevent XSS (Cross-Site Scripting) attacks.
// Always escape data that comes from an API before inserting as HTML.
//
// @param {string} str — raw string from the API
// @returns {string}  — HTML-safe string
function escapeHtml(str) {
    const div = document.createElement('div');
    div.appendChild(document.createTextNode(str));
    return div.innerHTML;
}

// ══════════════════════════════════════════════════════════════
// ⑥ FETCH INVENTORY STATS — GET /api/inventory/stats/{outlet_id}
//    Clears the stats grid and re-renders every stat card.
//    Called on page load AND after every successful form submit.
// ══════════════════════════════════════════════════════════════
async function fetchInventoryStats() {
    // Show the spinner while the request is in-flight
    statsSpinner.classList.remove('d-none');

    try {
        const response = await fetch(`${BASE_URL}/api/inventory/stats/${OUTLET_ID}`);

        if (!response.ok) {
            throw new Error(`Server error ${response.status} fetching inventory stats.`);
        }

        const stats = await response.json();   // Array of IngredientStatDTO

        // Clear the grid before re-rendering
        inventoryStatsGrid.innerHTML = '';

        if (stats.length === 0) {
            // No ingredients configured for this outlet
            inventoryStatsGrid.innerHTML = `
                <div class="stats-empty">
                    <span class="empty-icon">📭</span>
                    <strong>No ingredients found</strong>
                    <p class="mb-0" style="margin-top: 4px;">No ingredients are configured for this outlet.</p>
                </div>`;
            return;
        }

        // Render one stat card per ingredient
        stats.forEach(stat => renderStatCard(stat));

    } catch (error) {
        inventoryStatsGrid.innerHTML = `
            <div class="stats-error">
                ⚠️ Could not load inventory stats. Is the server running?
            </div>`;
        console.error('fetchInventoryStats error:', error);
    } finally {
        // Always hide the spinner when the fetch finishes
        statsSpinner.classList.add('d-none');
    }
}

// ── renderStatCard ────────────────────────────────────────────
// Creates and injects one stat card <div> into the stats grid.
// Applies conditional CSS classes for low-stock / zero-stock indicators.
//
// @param {Object} stat  — IngredientStatDTO JSON object from the API
//   { ingredientName, totalQuantityRemaining, unit }
function renderStatCard(stat) {

    const qty = parseFloat(stat.totalQuantityRemaining);
    const formattedQty = qty.toFixed(2);

    // Determine stock-level CSS modifier class
    let stockClass = '';
    if (qty === 0) {
        stockClass = 'zero-stock';
    } else if (qty < 5) {
        stockClass = 'low-stock';
    }

    const card = document.createElement('div');
    card.className = `stat-card ${stockClass}`.trim();
    card.innerHTML = `
        <div class="stat-name">${escapeHtml(stat.ingredientName)}</div>
        <div class="stat-qty">${formattedQty}</div>
        <div class="stat-unit">${escapeHtml(stat.unit)}</div>
    `;

    inventoryStatsGrid.appendChild(card);
}

// ══════════════════════════════════════════════════════════════
// ⑦ RECEIVE SHIPMENT MODAL
//    Opens/closes the modal, populates the item dropdown,
//    handles form submission via POST /api/inventory/receive,
//    and refreshes the dashboard on success.
// ══════════════════════════════════════════════════════════════

// ── DOM References for the modal ─────────────────────────────
const shipmentModal      = document.getElementById('shipmentModal');
const openShipmentBtn    = document.getElementById('openShipmentBtn');
const closeShipmentBtn   = document.getElementById('closeShipmentBtn');
const cancelShipmentBtn  = document.getElementById('cancelShipmentBtn');
const shipmentForm       = document.getElementById('shipmentForm');
const shipmentItemName   = document.getElementById('shipmentItemName');
const shipmentNewItemName = document.getElementById('shipmentNewItemName');
const shipmentQuantity   = document.getElementById('shipmentQuantity');
const shipmentUnit       = document.getElementById('shipmentUnit');
const shipmentPrice      = document.getElementById('shipmentPrice');
const shipmentExpiry     = document.getElementById('shipmentExpiry');
const saveShipmentBtn    = document.getElementById('saveShipmentBtn');
const shipmentStatus     = document.getElementById('shipmentStatus');

// ── Open Modal ───────────────────────────────────────────────
// Populates the item dropdown with existing items fetched during
// page load (stored in the `itemsData` array).
function openShipmentModal() {
    // Populate the dropdown with current items
    shipmentItemName.innerHTML = '<option value="">— Select or type a new ingredient —</option>';

    // Add a special option to allow entering a brand-new item
    const newOption = document.createElement('option');
    newOption.value       = '__NEW__';
    newOption.textContent = '+ Add New Ingredient…';
    shipmentItemName.appendChild(newOption);

    // Add all existing items
    itemsData.forEach(item => {
        const option = document.createElement('option');
        option.value       = item.name;
        option.textContent = `${item.name} (${item.unit})`;
        option.dataset.unit = item.unit;
        shipmentItemName.appendChild(option);
    });

    // Reset form fields
    shipmentForm.reset();
    shipmentNewItemName.classList.add('d-none');
    shipmentNewItemName.required = false;
    shipmentNewItemName.value = '';
    shipmentPrice.value = '';
    shipmentStatus.classList.add('d-none');
    shipmentUnit.readOnly = false;

    // Show the modal
    shipmentModal.classList.remove('d-none');
}

// ── Close Modal ──────────────────────────────────────────────
function closeShipmentModal() {
    shipmentModal.classList.add('d-none');
}

// ── Auto-fill unit when an existing item is selected ─────────
// When the user picks an existing item from the dropdown,
// the unit field is pre-filled automatically.
shipmentItemName.addEventListener('change', () => {
    const selected = shipmentItemName.options[shipmentItemName.selectedIndex];
    
    // Toggle the new ingredient text input
    if (shipmentItemName.value === '__NEW__') {
        shipmentNewItemName.classList.remove('d-none');
        shipmentNewItemName.required = true;
    } else {
        shipmentNewItemName.classList.add('d-none');
        shipmentNewItemName.required = false;
    }

    if (selected.dataset.unit) {
        shipmentUnit.value    = selected.dataset.unit;
        shipmentUnit.readOnly = true;     // Lock the unit — it's already set
    } else {
        shipmentUnit.value    = '';
        shipmentUnit.readOnly = false;    // Allow free text for new items
    }
});

// ── Event Listeners ──────────────────────────────────────────
openShipmentBtn.addEventListener('click', openShipmentModal);
closeShipmentBtn.addEventListener('click', closeShipmentModal);
cancelShipmentBtn.addEventListener('click', closeShipmentModal);

// Close on backdrop click (but NOT on modal body click)
shipmentModal.addEventListener('click', (e) => {
    if (e.target === shipmentModal) closeShipmentModal();
});

// Close on Escape key
document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && !shipmentModal.classList.contains('d-none')) {
        closeShipmentModal();
    }
});

// ── Form Submission ──────────────────────────────────────────
shipmentForm.addEventListener('submit', async (event) => {
    event.preventDefault();

    // ── Client-side validation ────────────────────────────────
    const selectedValue = shipmentItemName.value;
    const quantity      = parseFloat(shipmentQuantity.value);
    const unit          = shipmentUnit.value.trim();
    const price         = parseFloat(shipmentPrice.value) || 0.0;
    const expiryDate    = shipmentExpiry.value;

    // If "__NEW__" is selected, read from the text input instead.
    let itemName = selectedValue;
    if (selectedValue === '__NEW__') {
        itemName = shipmentNewItemName.value.trim();
    }

    if (!itemName) {
        showShipmentStatus('Please select or enter an ingredient.', 'danger');
        return;
    }
    if (isNaN(quantity) || quantity <= 0) {
        showShipmentStatus('Please enter a valid quantity greater than 0.', 'danger');
        return;
    }
    if (!unit) {
        showShipmentStatus('Please enter a unit of measurement.', 'danger');
        return;
    }
    if (!expiryDate) {
        showShipmentStatus('Please select an expiry date.', 'danger');
        return;
    }

    // ── Build the JSON payload ────────────────────────────────
    const payload = {
        itemName:   itemName,
        quantity:   quantity,
        unit:       unit,
        price:      price,
        expiryDate: expiryDate
    };

    // ── Disable button while request is in-flight ────────────
    saveShipmentBtn.disabled    = true;
    saveShipmentBtn.textContent = '⏳ Saving…';

    try {
        const response = await fetch(`${BASE_URL}/api/inventory/receive`, {
            method:  'POST',
            headers: { 'Content-Type': 'application/json' },
            body:    JSON.stringify(payload)
        });

        const data = await response.json();

        if (response.ok) {
            showShipmentStatus(`✅ ${data.message}`, 'success');

            // Refresh dashboard data to reflect new inventory
            fetchItems();           // Re-populate dropdowns
            fetchAlerts();          // Alerts may change
            fetchInventoryStats();  // Stats will update

            // Close the modal after a short delay so the user sees the success message
            setTimeout(() => closeShipmentModal(), 1200);

        } else {
            showShipmentStatus(`❌ ${data.error}`, 'danger');
        }

    } catch (error) {
        showShipmentStatus('❌ Network error. Is the server running?', 'danger');
        console.error('POST /api/inventory/receive error:', error);

    } finally {
        saveShipmentBtn.disabled    = false;
        saveShipmentBtn.textContent = '📦 Save Shipment';
    }
});

// ── showShipmentStatus ───────────────────────────────────────
// In-modal feedback message (same pattern as showStatus).
function showShipmentStatus(message, type) {
    shipmentStatus.className   = `shipment-status alert alert-${type}`;
    shipmentStatus.textContent = message;
    shipmentStatus.classList.remove('d-none');

    // Auto-hide after 5 seconds
    setTimeout(() => {
        shipmentStatus.classList.add('d-none');
    }, 5000);
}

// ══════════════════════════════════════════════════════════════
// ⑧ FETCH WASTAGE LEDGER — GET /api/inventory/wastage?period=...
//    Called on page load, when the dropdown changes, and after
//    every successful form submit.
// ══════════════════════════════════════════════════════════════
async function fetchWastageLedger() {
    wastageSpinner.classList.remove('d-none');
    
    // Get the selected period (monthly or quarterly)
    const period = wastagePeriodSelect.value;
    
    try {
        const response = await fetch(`${BASE_URL}/api/inventory/wastage?period=${period}`);
        
        if (!response.ok) {
            throw new Error(`Server error ${response.status} fetching wastage ledger.`);
        }
        
        const data = await response.json(); // WastageResponseDTO
        
        // Update Total Financial Loss
        const totalLoss = parseFloat(data.totalLoss).toFixed(2);
        totalLossDisplay.textContent = `₹${totalLoss}`;
        
        // Clear the table
        wastageTableBody.innerHTML = '';
        
        if (data.logs.length === 0) {
            wastageTableBody.innerHTML = `
                <tr>
                    <td colspan="4" class="wastage-empty">
                        <span class="empty-icon">🌱</span>
                        <strong>No wastage recorded</strong>
                        <p class="mb-0" style="margin-top: 4px;">You have no food waste logs for this period.</p>
                    </td>
                </tr>`;
            return;
        }
        
        // Render each row
        data.logs.forEach(log => {
            // Format the date
            const dateFormatted = new Date(log.logDate).toLocaleDateString('en-IN', {
                day:   'numeric',
                month: 'short',
                year:  'numeric'
            });
            
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td>${dateFormatted}</td>
                <td style="font-weight: 600;">${escapeHtml(log.itemName)}</td>
                <td class="col-qty">
                    ${parseFloat(log.quantityWasted)} <span style="font-size: 0.8em; color: #6c757d;">${escapeHtml(log.unit)}</span>
                </td>
                <td class="col-loss">₹${parseFloat(log.estimatedLoss).toFixed(2)}</td>
            `;
            wastageTableBody.appendChild(tr);
        });

    } catch (error) {
        wastageTableBody.innerHTML = `
            <tr>
                <td colspan="4" class="wastage-error">
                    ⚠️ Could not load wastage ledger. Is the server running?
                </td>
            </tr>`;
        console.error('fetchWastageLedger error:', error);
    } finally {
        wastageSpinner.classList.add('d-none');
    }
}
