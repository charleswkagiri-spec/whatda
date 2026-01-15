/**
 * Main Application Initialization
 * Imports and registers all Alpine.js components
 */

// Import Alpine components
import { predictionPage } from './components/predictionPage.js';
import { teamSelector } from './components/teamSelector.js';
import { leaderboard } from './components/leaderboard.js';

// Register components globally for Alpine
window.predictionPage = predictionPage;
window.teamSelector = teamSelector;
window.leaderboard = leaderboard;

// Global HTMX configuration
document.addEventListener('DOMContentLoaded', () => {
    console.log('🎯 LigiPredictor initialized');
    
    // HTMX event listeners
    setupHTMXListeners();
    
    // Initialize Alpine components after HTMX swaps
    document.body.addEventListener('htmx:afterSwap', (event) => {
        if (window.Alpine && event.detail.target.querySelector('[x-data]')) {
            window.Alpine.initTree(event.detail.target);
        }
    });
});

/**
 * Setup HTMX event listeners
 */
function setupHTMXListeners() {
    // Show loading indicator on requests
    document.body.addEventListener('htmx:beforeRequest', (event) => {
        const indicator = event.detail.elt.querySelector('.htmx-indicator');
        if (indicator) {
            indicator.classList.remove('hidden');
        }
    });
    
    // Hide loading indicator after requests
    document.body.addEventListener('htmx:afterRequest', (event) => {
        const indicator = event.detail.elt.querySelector('.htmx-indicator');
        if (indicator) {
            indicator.classList.add('hidden');
        }
    });
    
    // Smooth scroll after navigation
    document.body.addEventListener('htmx:afterSwap', (event) => {
        if (event.detail.target.id === 'main-content') {
            window.scrollTo({ top: 0, behavior: 'smooth' });
        }
    });
    
    // Global error handler
    document.body.addEventListener('htmx:responseError', (event) => {
        console.error('HTMX Error:', event.detail);
        showErrorToast('An error occurred. Please try again.');
    });
}

/**
 * Show error toast notification
 */
function showErrorToast(message) {
    // Create temporary toast element
    const toast = document.createElement('div');
    toast.className = 'fixed top-20 left-1/2 transform -translate-x-1/2 z-50 bg-red-600 text-white px-6 py-3 rounded-lg shadow-lg';
    toast.textContent = message;
    
    document.body.appendChild(toast);
    
    // Remove after 3 seconds
    setTimeout(() => {
        toast.remove();
    }, 3000);
}

// Export utilities
export { showErrorToast };
