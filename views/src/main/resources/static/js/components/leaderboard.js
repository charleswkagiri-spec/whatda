/**
 * Leaderboard Component
 * Handles phase switching and user modal interactions
 * 
 * @returns {Object} Alpine.js component data and methods
 */
export function leaderboard() {
    return {
        currentPhase: 'FS',
        showUserModal: false,
        selectedUserId: null,

        init() {
            if (this.$el.dataset.currentPhase) {
                this.currentPhase = this.$el.dataset.currentPhase;
            }
        },

        changePhase(phase) {
            this.currentPhase = phase;
        },

        openUserModal(userId) {
            this.selectedUserId = userId;
            this.showUserModal = true;
        },

        closeUserModal() {
            this.showUserModal = false;
            this.selectedUserId = null;
        }
    };
}
