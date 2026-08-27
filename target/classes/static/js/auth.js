// Toast notification helper
function showToast(message, type = 'success') {
    const toast = document.getElementById('toast');
    toast.textContent = message;
    toast.className = `toast show ${type}`;
    
    setTimeout(() => {
        toast.className = 'toast';
    }, 4000);
}

// Show/hide loader overlay
function toggleLoader(show, text = 'Processing...') {
    const loader = document.getElementById('loadingOverlay');
    const loaderText = document.getElementById('loadingText');
    if (loaderText) {
        loaderText.textContent = text;
    }
    if (show) {
        loader.classList.remove('hidden');
    } else {
        loader.classList.add('hidden');
    }
}

// Check session on page load
document.addEventListener('DOMContentLoaded', () => {
    // If we're on the auth page, check if we're already logged in
    if (window.location.pathname.endsWith('index.html') || window.location.pathname === '/' || window.location.pathname.endsWith('/')) {
        checkCurrentSession();
    }
});

async function checkCurrentSession() {
    try {
        const response = await fetch('/api/auth/me');
        if (response.ok) {
            // Already logged in, go to dashboard
            window.location.href = 'dashboard.html';
        }
    } catch (e) {
        console.log('No active session.');
    }
}

// Handle login submissions
async function handleLogin(event) {
    event.preventDefault();
    
    const usernameInput = document.getElementById('loginUsername').value.trim();
    const passwordInput = document.getElementById('loginPassword').value;
    
    if (!usernameInput || !passwordInput) {
        showToast('Please fill in all fields', 'error');
        return;
    }
    
    toggleLoader(true, 'Authenticating user...');
    
    try {
        const response = await fetch('/api/auth/login', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                username: usernameInput,
                password: passwordInput
            })
        });
        
        const data = await response.json();
        
        if (response.ok) {
            showToast('Login successful! Redirecting...', 'success');
            setTimeout(() => {
                window.location.href = 'dashboard.html';
            }, 1000);
        } else {
            showToast(data.error || 'Invalid credentials', 'error');
        }
    } catch (error) {
        console.error('Error logging in:', error);
        showToast('Failed to connect to backend server', 'error');
    } finally {
        toggleLoader(false);
    }
}

// Handle registration submissions
async function handleRegister(event) {
    event.preventDefault();
    
    const usernameInput = document.getElementById('registerUsername').value.trim();
    const emailInput = document.getElementById('registerEmail').value.trim();
    const passwordInput = document.getElementById('registerPassword').value;
    
    if (!usernameInput || !emailInput || !passwordInput) {
        showToast('Please fill in all fields', 'error');
        return;
    }
    
    if (passwordInput.length < 6) {
        showToast('Password must be at least 6 characters long', 'error');
        return;
    }
    
    toggleLoader(true, 'Registering profile...');
    
    try {
        const response = await fetch('/api/auth/register', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                username: usernameInput,
                email: emailInput,
                password: passwordInput
            })
        });
        
        const data = await response.json();
        
        if (response.status === 201) {
            showToast('Registration successful! Please log in.', 'success');
            // Switch to login card and pre-fill username
            showAuthCard('login');
            document.getElementById('loginUsername').value = usernameInput;
        } else {
            showToast(data.error || 'Registration failed. Try again.', 'error');
        }
    } catch (error) {
        console.error('Error registering:', error);
        showToast('Failed to connect to backend server', 'error');
    } finally {
        toggleLoader(false);
    }
}
