/**
 * Team Selector Component
 * Simple component for selecting teams from a list
 * 
 * @returns {Object} Alpine.js component data and methods
 */
export function teamSelector() {
    return {
        selectedTeams: [],
        maxSelections: 1,

        init() {
            if (this.$el.dataset.maxSelections) {
                this.maxSelections = parseInt(this.$el.dataset.maxSelections);
            }
        },

        isSelected(teamCode) {
            return this.selectedTeams.includes(teamCode);
        },

        canSelect() {
            return this.selectedTeams.length < this.maxSelections;
        },

        toggleTeam(teamCode) {
            if (this.isSelected(teamCode)) {
                this.selectedTeams = this.selectedTeams.filter(code => code !== teamCode);
            } else if (this.canSelect()) {
                this.selectedTeams.push(teamCode);
            }
        },

        clearSelection() {
            this.selectedTeams = [];
        },

        get selectionCount() {
            return this.selectedTeams.length;
        }
    };
}
