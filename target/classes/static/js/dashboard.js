// Global state
let currentUser = null;

// Toast helper
function showToast(message, type = 'success') {
    const toast = document.getElementById('toast');
    if (!toast) return;
    toast.textContent = message;
    toast.className = `toast show ${type}`;
    setTimeout(() => {
        toast.className = 'toast';
    }, 4000);
}

// Show/hide loader
function toggleLoader(show, text = 'Loading...') {
    const loader = document.getElementById('loadingOverlay');
    const loaderText = document.getElementById('loadingText');
    if (loaderText) loaderText.textContent = text;
    if (loader) {
        if (show) loader.classList.remove('hidden');
        else loader.classList.add('hidden');
    }
}

// Authenticate on load
document.addEventListener('DOMContentLoaded', () => {
    fetchSessionAndHistory();
});

async function fetchSessionAndHistory() {
    toggleLoader(true, 'Loading dashboard data...');
    try {
        // 1. Fetch user session
        const authResponse = await fetch('/api/auth/me');
        if (!authResponse.ok) {
            // Not authenticated, redirect to login page
            window.location.href = 'index.html';
            return;
        }
        
        currentUser = await authResponse.json();
        
        // Update UI greetings
        document.getElementById('userGreeting').textContent = `Hello, ${currentUser.username}`;
        document.getElementById('welcomeTitle').innerHTML = `Welcome, <span>${currentUser.username}</span>!`;
        
        // 2. Fetch history
        await fetchHistory();
        
    } catch (e) {
        console.error('Error fetching dashboard details:', e);
        showToast('Error connecting to backend services', 'error');
    } finally {
        toggleLoader(false);
    }
}

async function fetchHistory() {
    try {
        const response = await fetch('/api/interviews/history');
        if (!response.ok) {
            throw new Error('Failed to fetch history');
        }
        
        const historyList = await response.json();
        const tbody = document.getElementById('historyTableBody');
        
        if (!historyList || historyList.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="5" style="text-align: center; color: var(--text-muted); padding: 40px 0;">
                        No interview history found. Start your first mock interview above!
                    </td>
                </tr>
            `;
            return;
        }
        
        tbody.innerHTML = '';
        
        historyList.forEach(interview => {
            const date = new Date(interview.createdAt);
            const dateStr = date.toLocaleDateString(undefined, { 
                year: 'numeric', 
                month: 'short', 
                day: 'numeric',
                hour: '2-digit',
                minute: '2-digit'
            });
            
            const techScore = interview.technicalScore !== null ? interview.technicalScore : 'Pending';
            const commScore = interview.communicationScore !== null ? interview.communicationScore : 'Pending';
            
            // Format scores with badges
            const techClass = getScoreClass(techScore);
            const commClass = getScoreClass(commScore);
            
            const tr = document.createElement('tr');
            tr.innerHTML = `
                <td style="font-weight: 600;">${escapeHtml(interview.jobRole)}</td>
                <td style="color: var(--text-muted);">${dateStr}</td>
                <td><span class="badge-score ${techClass}">${techScore}%</span></td>
                <td><span class="badge-score ${commClass}">${commScore}%</span></td>
                <td>
                    <a href="interview.html?viewId=${interview.id}" class="btn btn-secondary" style="padding: 6px 12px; font-size: 13px;">View Details</a>
                </td>
            `;
            tbody.appendChild(tr);
        });
        
    } catch (e) {
        console.error('History fetch error:', e);
        showToast('Error loading interview history', 'error');
    }
}

function getScoreClass(score) {
    if (score === 'Pending') return 'medium';
    const num = parseInt(score);
    if (num >= 80) return 'high';
    if (num >= 60) return 'medium';
    return 'low';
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

async function handleLogout() {
    toggleLoader(true, 'Logging out...');
    try {
        const response = await fetch('/api/auth/logout', {
            method: 'POST'
        });
        if (response.ok) {
            window.location.href = 'index.html';
        } else {
            showToast('Logout failed on server', 'error');
        }
    } catch (e) {
        console.error('Logout error:', e);
        showToast('Error logging out', 'error');
    } finally {
        toggleLoader(false);
    }
}
