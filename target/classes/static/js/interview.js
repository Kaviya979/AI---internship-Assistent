// Global interview state
let currentInterviewId = null;
let questions = []; // Array of { id, question, answer, correctnessScore, feedback }
let currentIndex = 0;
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

// Check session and parse query params on load
document.addEventListener('DOMContentLoaded', () => {
    checkSessionAndRoute();
});

async function checkSessionAndRoute() {
    toggleLoader(true, 'Verifying session details...');
    try {
        const authResponse = await fetch('/api/auth/me');
        if (!authResponse.ok) {
            window.location.href = 'index.html';
            return;
        }
        
        currentUser = await authResponse.json();

        // Check if we are viewing a past interview details
        const urlParams = new URLSearchParams(window.location.search);
        const viewId = urlParams.get('viewId');
        
        if (viewId) {
            await loadPastInterview(viewId);
        } else {
            // Stay on role selection page
            document.getElementById('setupSection').classList.remove('hidden');
        }
    } catch (e) {
        console.error('Routing error:', e);
        showToast('Error checking session authentication', 'error');
    } finally {
        toggleLoader(false);
    }
}

// Load past interview details directly
async function loadPastInterview(id) {
    toggleLoader(true, 'Retrieving interview analysis...');
    try {
        const response = await fetch(`/api/interviews/${id}`);
        if (!response.ok) {
            throw new Error('Interview details not found.');
        }
        const data = await response.json();
        renderEvaluation(data);
        
        document.getElementById('setupSection').classList.add('hidden');
        document.getElementById('interviewSection').classList.add('hidden');
        document.getElementById('resultSection').classList.remove('hidden');
    } catch (e) {
        console.error(e);
        showToast('Failed to load past interview records', 'error');
        // Show setup screen as fallback
        document.getElementById('setupSection').classList.remove('hidden');
    } finally {
        toggleLoader(false);
    }
}

// Start a new mock session
async function startNewMock(jobRole) {
    toggleLoader(true, `Generating questions for ${jobRole}. Please wait...`);
    try {
        const response = await fetch('/api/interviews/start', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({ jobRole: jobRole })
        });
        
        if (!response.ok) {
            const errData = await response.json();
            throw new Error(errData.error || 'Failed to start interview');
        }
        
        const data = await response.json();
        currentInterviewId = data.id;
        questions = data.questionsAndAnswers;
        currentIndex = 0;
        
        // Hide setup panel, show active questions wizard
        document.getElementById('setupSection').classList.add('hidden');
        document.getElementById('interviewSection').classList.remove('hidden');
        
        renderQuestion();
        
    } catch (e) {
        console.error('Start interview error:', e);
        showToast(e.message || 'Error connecting to Gemini API', 'error');
    } finally {
        toggleLoader(false);
    }
}

// Render active wizard step
function renderQuestion() {
    const currentQna = questions[currentIndex];
    
    // Progress computations
    const total = questions.length;
    const currentStep = currentIndex + 1;
    const progressPercent = Math.round((currentStep / total) * 100);
    
    document.getElementById('questionCounter').textContent = `Question ${currentStep} of ${total}`;
    document.getElementById('progressBarFill').style.width = `${progressPercent}%`;
    document.getElementById('progressPercentage').textContent = `${progressPercent}%`;
    
    document.getElementById('questionBadge').textContent = `Question ${currentStep}`;
    document.getElementById('questionDisplay').textContent = currentQna.question;
    
    // Fill text area
    document.getElementById('answerInput').value = currentQna.answer || '';
    
    // Buttons rendering
    const prevBtn = document.getElementById('prevBtn');
    const nextBtn = document.getElementById('nextBtn');
    
    // Back button visibility
    if (currentIndex === 0) {
        prevBtn.style.visibility = 'hidden';
    } else {
        prevBtn.style.visibility = 'visible';
    }
    
    // Next/Submit button updates
    if (currentIndex === total - 1) {
        nextBtn.textContent = 'Submit Interview';
        nextBtn.className = 'btn btn-accent';
    } else {
        nextBtn.textContent = 'Next Question';
        nextBtn.className = 'btn btn-primary';
    }
    
    // Focus on input
    document.getElementById('answerInput').focus();
}

// Handle forward and backward clicks
async function navigateQuestion(direction) {
    // 1. Save current input
    const inputVal = document.getElementById('answerInput').value.trim();
    questions[currentIndex].answer = inputVal;
    
    // 2. Compute target index
    const targetIdx = currentIndex + direction;
    
    if (targetIdx >= 0 && targetIdx < questions.length) {
        currentIndex = targetIdx;
        renderQuestion();
    } else if (targetIdx === questions.length) {
        // Submission trigger!
        await submitMockInterview();
    }
}

// Submit finished mock answers
async function submitMockInterview() {
    toggleLoader(true, 'AI is evaluating your answers... Please wait up to 20 seconds...');
    
    const payload = {
        interviewId: currentInterviewId,
        answers: questions.map(q => ({
            qnaId: q.id,
            answer: q.answer || ''
        }))
    };
    
    try {
        const response = await fetch('/api/interviews/submit', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(payload)
        });
        
        if (!response.ok) {
            const errData = await response.json();
            throw new Error(errData.error || 'Failed to submit answers');
        }
        
        const evaluationData = await response.json();
        renderEvaluation(evaluationData);
        
        // Hide Q&A step, display results
        document.getElementById('interviewSection').classList.add('hidden');
        document.getElementById('resultSection').classList.remove('hidden');
        
        showToast('Evaluation completed successfully!', 'success');
        
    } catch (e) {
        console.error('Submit error:', e);
        showToast(e.message || 'Failed to complete evaluation call', 'error');
    } finally {
        toggleLoader(false);
    }
}

// Populates and animates the evaluation dashboard
function renderEvaluation(interview) {
    document.getElementById('resultRoleTitle').innerHTML = `<span>${escapeHtml(interview.jobRole)}</span> Mock Interview`;
    
    const date = new Date(interview.createdAt);
    document.getElementById('resultDate').textContent = `Evaluated on ${date.toLocaleDateString(undefined, { 
        year: 'numeric', 
        month: 'long', 
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    })}`;
    
    // Animate radial progress scores
    animateScoreCircle('techScoreCircle', 'techScoreDisplay', interview.technicalScore || 0);
    animateScoreCircle('commScoreCircle', 'commScoreDisplay', interview.communicationScore || 0);
    
    // Parse list columns
    let strengths = [];
    let weaknesses = [];
    let suggestions = [];
    
    try {
        strengths = JSON.parse(interview.strengths || '[]');
    } catch(e) { 
        strengths = interview.strengths ? [interview.strengths] : [];
    }
    
    try {
        weaknesses = JSON.parse(interview.weaknesses || '[]');
    } catch(e) { 
        weaknesses = interview.weaknesses ? [interview.weaknesses] : [];
    }
    
    try {
        suggestions = JSON.parse(interview.improvementSuggestions || '[]');
    } catch(e) { 
        suggestions = interview.improvementSuggestions ? [interview.improvementSuggestions] : [];
    }
    
    // Render strengths
    const strengthsUl = document.getElementById('strengthsList');
    strengthsUl.innerHTML = '';
    if (strengths.length === 0) {
        strengthsUl.innerHTML = '<li>No significant strengths highlighted.</li>';
    } else {
        strengths.forEach(s => {
            const li = document.createElement('li');
            li.textContent = s;
            strengthsUl.appendChild(li);
        });
    }
    
    // Render weaknesses
    const weaknessesUl = document.getElementById('weaknessesList');
    weaknessesUl.innerHTML = '';
    if (weaknesses.length === 0) {
        weaknessesUl.innerHTML = '<li>No critical weaknesses found! Excellent job.</li>';
    } else {
        weaknesses.forEach(w => {
            const li = document.createElement('li');
            li.textContent = w;
            weaknessesUl.appendChild(li);
        });
    }
    
    // Render suggestions
    const suggestionsUl = document.getElementById('suggestionsList');
    suggestionsUl.innerHTML = '';
    if (suggestions.length === 0) {
        suggestionsUl.innerHTML = '<li>No suggestions needed. Keep practicing.</li>';
    } else {
        suggestions.forEach(s => {
            const li = document.createElement('li');
            li.textContent = s;
            suggestionsUl.appendChild(li);
        });
    }
    
    // Detailed accordion review render
    const reviewContainer = document.getElementById('qnaReviewContainer');
    reviewContainer.innerHTML = '';
    
    const qnas = interview.questionsAndAnswers || [];
    qnas.forEach((qna, idx) => {
        const item = document.createElement('div');
        item.className = 'glass-panel accordion-item';
        
        // Correctness score class
        const correctness = qna.correctnessScore || 0;
        let ratingClass = 'low';
        if (correctness >= 8) ratingClass = 'high';
        else if (correctness >= 5) ratingClass = 'medium';
        
        item.innerHTML = `
            <div class="accordion-header" onclick="toggleAccordion(this)">
                <div class="accordion-title">
                    <span class="badge-score ${ratingClass}" style="padding: 2px 8px; font-size: 11px;">Score: ${correctness}/10</span>
                    <span style="font-weight: 600; text-align: left;">Q${idx + 1}: ${escapeHtml(truncateString(qna.question, 75))}</span>
                </div>
                <span class="accordion-arrow">▼</span>
            </div>
            <div class="accordion-content">
                <div class="review-label">Question Details</div>
                <p class="review-text" style="color: var(--text-main); font-weight: 500;">${escapeHtml(qna.question)}</p>
                
                <div class="review-label">Your Response</div>
                <p class="review-text" style="font-style: italic; white-space: pre-wrap;">${qna.answer ? escapeHtml(qna.answer) : '<span style="color: var(--text-dark);">No answer was typed.</span>'}</p>
                
                <div class="review-feedback-box">
                    <div class="review-label" style="color: var(--primary); margin-bottom: 6px;">AI Detailed Feedback</div>
                    <p style="font-size: 14.5px; line-height: 1.5; color: var(--text-main);">${escapeHtml(qna.feedback || 'No detailed analysis loaded.')}</p>
                </div>
            </div>
        `;
        reviewContainer.appendChild(item);
    });
}

// Toggle accordion items
function toggleAccordion(header) {
    const item = header.parentElement;
    item.classList.toggle('active');
}

// Radial circle percentage animation
function animateScoreCircle(circleId, textId, score) {
    const circle = document.getElementById(circleId);
    const textDisplay = document.getElementById(textId);
    
    // Reset initial values
    circle.style.strokeDashoffset = 314.16;
    textDisplay.textContent = '0%';
    
    setTimeout(() => {
        const offset = 314.16 - (score / 100) * 314.16;
        circle.style.strokeDashoffset = offset;
        
        // Count up text animation
        let count = 0;
        const interval = setInterval(() => {
            if (count >= score) {
                textDisplay.textContent = `${score}%`;
                clearInterval(interval);
            } else {
                count++;
                textDisplay.textContent = `${count}%`;
            }
        }, 12);
    }, 100);
}

// Strings helpers
function escapeHtml(str) {
    if (!str) return '';
    return str
         .replace(/&/g, "&amp;")
         .replace(/</g, "&lt;")
         .replace(/>/g, "&gt;")
         .replace(/"/g, "&quot;")
         .replace(/'/g, "&#039;");
}

function truncateString(str, num) {
    if (!str) return '';
    if (str.length <= num) return str;
    return str.slice(0, num) + '...';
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
