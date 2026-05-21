document.addEventListener('DOMContentLoaded', () => {
    // DOM Elements
    const shortenForm = document.getElementById('shortenForm');
    const longUrlInput = document.getElementById('longUrl');
    const customCodeInput = document.getElementById('customCode');
    const submitBtn = document.getElementById('submitBtn');
    
    const domainPrefix = document.getElementById('domainPrefix');
    const errorBanner = document.getElementById('errorBanner');
    const errorMessage = document.getElementById('errorMessage');
    
    const successSection = document.getElementById('successSection');
    const shortenedUrlText = document.getElementById('shortenedUrlText');
    const copyBtn = document.getElementById('copyBtn');
    const copyBtnText = document.getElementById('copyBtnText');
    const copyIcon = document.getElementById('copyIcon');
    const visitBtn = document.getElementById('visitBtn');
    
    const qrCodeImg = document.getElementById('qrCodeImg');
    const qrPlaceholder = document.getElementById('qrPlaceholder');
    const qrDownloadBtn = document.getElementById('qrDownloadBtn');
    
    const searchBar = document.getElementById('searchBar');
    const urlList = document.getElementById('urlList');
    const emptyRow = document.getElementById('emptyRow');
    const toastContainer = document.getElementById('toastContainer');

    // Local state
    let allLinks = [];
    const API_BASE = 'https://url-shortner-full-stack-springboot-4ii3.onrender.com/api';

    // 1. Initialize host domain prefix dynamically
    const hostUrl = window.location.origin + '/';
    // Trim protocol for display if too long
    const displayPrefix = window.location.host + '/';
    domainPrefix.textContent = displayPrefix;

    // 2. Load all links on startup
    fetchLinks();

    // 3. Handle Form Submission
    shortenForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        
        // Hide previous errors & success
        hideError();
        successSection.classList.add('hidden');
        
        const longUrl = longUrlInput.value.trim();
        const customCode = customCodeInput.value.trim();

        // UI Feedback
        setLoading(true);

        try {
            const response = await fetch(`${API_BASE}/shorten`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify({
                    longUrl: longUrl,
                    customCode: customCode || null
                })
            });

            const data = await response.json();

            if (!response.ok) {
                throw new Error(data.error || 'Failed to shorten URL');
            }

            // Success Actions
            showSuccess(data);
            showToast('Link shortened successfully!', 'success');
            
            // Clear inputs
            longUrlInput.value = '';
            customCodeInput.value = '';
            
            // Refresh table list
            await fetchLinks();
        } catch (err) {
            showError(err.message);
            showToast(err.message, 'error');
        } finally {
            setLoading(false);
        }
    });

    // 4. Search Filter
    searchBar.addEventListener('input', () => {
        const query = searchBar.value.toLowerCase().trim();
        const filtered = allLinks.filter(link => 
            link.title.toLowerCase().includes(query) ||
            link.longUrl.toLowerCase().includes(query) ||
            link.shortCode.toLowerCase().includes(query)
        );
        renderLinks(filtered);
    });

    // 5. Actions on Success Panel
    let lastShortUrl = '';
    
    function showSuccess(data) {
        lastShortUrl = data.shortUrl;
        shortenedUrlText.textContent = data.shortUrl;
        successSection.classList.remove('hidden');
        
        // Render QR Code using api.qrserver.com
        const qrUrl = `https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=${encodeURIComponent(data.shortUrl)}`;
        qrCodeImg.src = qrUrl;
        qrCodeImg.classList.remove('hidden');
        qrPlaceholder.classList.add('hidden');
        
        // Setup download button
        qrDownloadBtn.href = qrUrl;
        qrDownloadBtn.classList.remove('hidden');
        
        // Scroll to success panel smoothly
        successSection.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }

    copyBtn.addEventListener('click', () => {
        if (!lastShortUrl) return;
        copyToClipboard(lastShortUrl, copyBtnText, copyIcon);
    });

    visitBtn.addEventListener('click', () => {
        if (lastShortUrl) {
            window.open(lastShortUrl, '_blank');
        }
    });

    // 6. Clipboard Helper
    function copyToClipboard(text, textElement, iconElement) {
        navigator.clipboard.writeText(text).then(() => {
            // Update UI to checkmark state
            const originalText = textElement.textContent;
            textElement.textContent = 'Copied!';
            
            // Switch Lucide icon
            iconElement.setAttribute('data-lucide', 'check');
            lucide.createIcons({
                nameAttr: 'data-lucide',
                attrs: { class: 'icon-copied' }
            });
            
            showToast('Copied to clipboard!', 'success');

            // Revert back after 2 seconds
            setTimeout(() => {
                textElement.textContent = originalText;
                iconElement.setAttribute('data-lucide', 'copy');
                lucide.createIcons();
            }, 2000);
        }).catch(err => {
            showToast('Failed to copy link.', 'error');
        });
    }

    // 7. API calls
    async function fetchLinks() {
        try {
            const response = await fetch(`${API_BASE}/urls`);
            if (!response.ok) throw new Error('Failed to load links');
            allLinks = await response.json();
            renderLinks(allLinks);
        } catch (err) {
            console.error(err);
            showToast('Error loading link database.', 'error');
        }
    }

    // 8. Render table content
    function renderLinks(links) {
        urlList.innerHTML = '';
        
        if (links.length === 0) {
            urlList.appendChild(emptyRow);
            // Refresh icons inside empty state
            lucide.createIcons();
            return;
        }

        links.forEach(link => {
            const tr = document.createElement('tr');
            tr.className = 'url-row';
            
            // Format creation date
            const createdDate = formatDate(link.createdAt);
            
            // Click badge classes
            const clicksClass = link.clicks > 0 ? 'clicks-badge has-clicks' : 'clicks-badge';
            const clickIcon = link.clicks > 0 ? 'flame' : 'mouse-pointer-click';

            tr.innerHTML = `
                <td class="page-title-cell">
                    <h4 title="${escapeHtml(link.title)}">${escapeHtml(link.title)}</h4>
                    <div class="long-url" title="${escapeHtml(link.longUrl)}">${escapeHtml(link.longUrl)}</div>
                </td>
                <td class="short-url-cell">
                    <span class="short-link-display">${escapeHtml(link.shortUrl)}</span>
                </td>
                <td class="created-cell">${createdDate}</td>
                <td class="clicks-cell">
                    <span class="${clicksClass}">
                        <i data-lucide="${clickIcon}"></i>
                        <span>${link.clicks}</span>
                    </span>
                </td>
                <td class="actions-cell">
                    <button class="btn-mini btn-copy" title="Copy shortened URL">
                        <i data-lucide="copy"></i>
                    </button>
                    <button class="btn-mini btn-open" title="Open short URL in new tab">
                        <i data-lucide="external-link"></i>
                    </button>
                    <button class="btn-mini btn-delete" title="Delete mapping">
                        <i data-lucide="trash-2"></i>
                    </button>
                </td>
            `;

            // Action Listeners
            tr.querySelector('.btn-copy').addEventListener('click', (e) => {
                const btn = e.currentTarget;
                const icon = btn.querySelector('i');
                copyToClipboard(link.shortUrl, { set textContent(val) {} }, icon);
            });

            tr.querySelector('.btn-open').addEventListener('click', () => {
                window.open(link.shortUrl, '_blank');
            });

            tr.querySelector('.btn-delete').addEventListener('click', async () => {
                if (confirm(`Are you sure you want to delete this short code: ${link.shortCode}?`)) {
                    await deleteLink(link.shortCode);
                }
            });

            urlList.appendChild(tr);
        });

        // Initialize Lucide icons on newly created elements
        lucide.createIcons();
    }

    // 9. Delete link
    async function deleteLink(shortCode) {
        try {
            const response = await fetch(`${API_BASE}/urls/${shortCode}`, {
                method: 'DELETE'
            });
            const data = await response.json();

            if (!response.ok) {
                throw new Error(data.error || 'Failed to delete link');
            }

            showToast('Link deleted successfully.', 'success');
            await fetchLinks();
        } catch (err) {
            showToast(err.message, 'error');
        }
    }

    // 10. Toast Helper
    function showToast(message, type = 'success') {
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;
        
        const iconName = type === 'success' ? 'check-circle' : 'alert-triangle';
        toast.innerHTML = `
            <i data-lucide="${iconName}"></i>
            <span class="toast-message">${escapeHtml(message)}</span>
        `;
        
        toastContainer.appendChild(toast);
        lucide.createIcons();

        // Automatically clean up toast after CSS animation ends
        setTimeout(() => {
            toast.remove();
        }, 3000);
    }

    // Utility functions
    function setLoading(isLoading) {
        if (isLoading) {
            submitBtn.disabled = true;
            submitBtn.classList.add('loading');
            submitBtn.querySelector('span').textContent = 'Shortening...';
        } else {
            submitBtn.disabled = false;
            submitBtn.classList.remove('loading');
            submitBtn.querySelector('span').textContent = 'Shorten Link';
        }
    }

    function showError(msg) {
        errorMessage.textContent = msg;
        errorBanner.classList.remove('hidden');
    }

    function hideError() {
        errorBanner.classList.add('hidden');
    }

    function escapeHtml(str) {
        if (!str) return '';
        return str
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    }

    function formatDate(dateString) {
        if (!dateString) return '';
        try {
            const date = new Date(dateString);
            const now = new Date();
            const diffMs = now - date;
            const diffMins = Math.floor(diffMs / 60000);
            
            if (diffMins < 1) return 'Just now';
            if (diffMins < 60) return `${diffMins}m ago`;
            
            const diffHours = Math.floor(diffMins / 60);
            if (diffHours < 24) return `${diffHours}h ago`;
            
            const diffDays = Math.floor(diffHours / 24);
            if (diffDays < 7) return `${diffDays}d ago`;

            return date.toLocaleDateString(undefined, { 
                month: 'short', 
                day: 'numeric', 
                year: 'numeric' 
            });
        } catch (e) {
            return dateString;
        }
    }

    // Check query params on page load for error states
    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.get('error') === 'notfound') {
        showToast('The requested short link does not exist or has expired.', 'error');
        // Clean URL params without page reload
        window.history.replaceState({}, document.title, window.location.pathname);
    }
});
