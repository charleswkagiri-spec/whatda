/**
 * Prediction Page Component
 * Handles team selection, swapping, and submission
 * 
 * @returns {Object} Alpine.js component data and methods
 */
export function predictionPage() {
    // Read configuration from data attributes
    const el = this.$el;
    const config = {
        predictions: parseJSON(el.dataset.predictions, []),
        canSwap: el.dataset.canSwap === 'true',
        isInitialPrediction: el.dataset.isInitialPrediction === 'true',
        currentStandings: parseJSON(el.dataset.currentStandings, {}),
        fixtures: parseJSON(el.dataset.fixtures, {}),
        currentPoints: parseJSON(el.dataset.currentPoints, {})
    };

    return {
        // ========== STATE ==========
        teams: [],
        originalTeams: [],
        selectedTeam: null,
        isSaving: false,
        showStandings: false,
        showFixtures: false,
        showPoints: false,

        // ========== INITIALIZATION ==========
        init() {
            this.teams = config.predictions.map(p => ({
                position: p.position,
                code: p.teamCode,
                name: p.teamName,
                crestUrl: p.crestUrl,
                originalPosition: p.position
            }));
            this.originalTeams = JSON.parse(JSON.stringify(this.teams));
        },

        // ========== COMPUTED PROPERTIES ==========
        get canSwap() {
            return config.canSwap;
        },

        get isInitialPrediction() {
            return config.isInitialPrediction;
        },

        get dirtyCount() {
            return this.teams.filter(t => this.isDirty(t.code)).length;
        },

        get swapCount() {
            const changedTeams = this.teams.filter(t => t.position !== t.originalPosition).length;
            return Math.ceil(changedTeams / 2);
        },

        get canSubmit() {
            return this.canUpdate() && !this.isSaving;
        },

        // ========== TEAM SELECTION & SWAPPING ==========
        isSelected(teamCode) {
            return this.selectedTeam === teamCode;
        },

        isDirty(teamCode) {
            const team = this.teams.find(t => t.code === teamCode);
            return team?.position !== team?.originalPosition;
        },

        teamClick(teamCode) {
            if (!config.canSwap) return;

            // First click - select team
            if (this.selectedTeam === null) {
                this.selectedTeam = teamCode;
                this.highlightTeam(teamCode);
                return;
            }

            // Click same team - deselect
            if (this.selectedTeam === teamCode) {
                this.selectedTeam = null;
                return;
            }

            // Second click - perform swap
            this.performSwap(this.selectedTeam, teamCode);
            this.selectedTeam = null;
        },

        performSwap(teamA, teamB) {
            const indexA = this.teams.findIndex(t => t.code === teamA);
            const indexB = this.teams.findIndex(t => t.code === teamB);

            if (indexA === -1 || indexB === -1) return;

            // Add swap animation
            this.animateSwap(teamA, teamB);

            // Perform swap
            const temp = this.teams[indexA];
            this.teams[indexA] = this.teams[indexB];
            this.teams[indexB] = temp;

            // Update positions
            this.updatePositions();
        },

        animateSwap(teamA, teamB) {
            const rowA = document.querySelector(`[data-team-code='${teamA}']`);
            const rowB = document.querySelector(`[data-team-code='${teamB}']`);

            if (rowA) {
                rowA.classList.add('pre-swapping');
                setTimeout(() => {
                    rowA.classList.remove('pre-swapping');
                    rowA.classList.add('swapping');
                    setTimeout(() => rowA.classList.remove('swapping'), 600);
                }, 80);
            }

            if (rowB) {
                rowB.classList.add('pre-swapping');
                setTimeout(() => {
                    rowB.classList.remove('pre-swapping');
                    rowB.classList.add('swapping');
                    setTimeout(() => rowB.classList.remove('swapping'), 600);
                }, 80);
            }
        },

        highlightTeam(teamCode) {
            this.$nextTick(() => {
                const row = document.querySelector(`[data-team-code='${teamCode}']`);
                if (row) {
                    row.classList.add('selected-pulse');
                    setTimeout(() => row.classList.remove('selected-pulse'), 300);
                }
            });
        },

        updatePositions() {
            this.teams.forEach((team, index) => {
                team.position = index + 1;
            });
        },

        // ========== VALIDATION & SUBMISSION ==========
        canUpdate() {
            const swapCount = this.swapCount;
            if (swapCount === 0) return false;

            // After initial prediction, only allow 1 swap
            if (!config.isInitialPrediction && swapCount > 1) return false;

            return config.canSwap;
        },

        exceedsLimit() {
            return !config.isInitialPrediction && this.swapCount > 1;
        },

        async submitChanges() {
            if (!this.canSubmit) return;

            this.isSaving = true;
            this.showLoadingToast();

            try {
                const response = await fetch('/predictions/swap-multiple', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        teamCodes: this.teams.map(t => t.code)
                    })
                });

                if (response.ok) {
                    // Delay scroll so user sees button state change
                    setTimeout(() => {
                        window.scrollTo({ top: 0, behavior: 'smooth' });
                    }, 300);

                    // Reload page
                    setTimeout(() => {
                        window.location.reload();
                    }, 800);
                } else {
                    throw new Error('Failed to save');
                }
            } catch (error) {
                console.error('Failed to save:', error);
                alert('Failed to save changes. Please try again.');
            } finally {
                this.isSaving = false;
                this.hideLoadingToast();
            }
        },

        reset() {
            this.teams = JSON.parse(JSON.stringify(this.originalTeams));
            this.selectedTeam = null;
        },

        // ========== CHANGE SUMMARY ==========
        getChangedTeams() {
            return this.teams
                .filter(t => t.position !== t.originalPosition)
                .map(t => {
                    const change = t.originalPosition - t.position;
                    return {
                        name: t.name,
                        code: t.code,
                        from: t.originalPosition,
                        to: t.position,
                        direction: change > 0 ? 'up' : 'down',
                        amount: Math.abs(change)
                    };
                })
                .sort((a, b) => a.from - b.from);
        },

        getPositionChange(teamCode) {
            const team = this.teams.find(t => t.code === teamCode);
            if (!team) return null;
            const change = team.originalPosition - team.position;
            if (change === 0) return null;
            return change > 0 ? `↑${change}` : `↓${Math.abs(change)}`;
        },

        // ========== STANDINGS COMPARISON ==========
        getCurrentPoints(teamCode) {
            return config.currentPoints[teamCode] || '-';
        },

        getFixtures(teamCode) {
            return config.fixtures[teamCode] || [];
        },

        hasFixtures(teamCode) {
            return this.getFixtures(teamCode).length > 0;
        },

        getActualPosition(teamCode) {
            return config.currentStandings[teamCode] || '?';
        },

        getDelta(teamCode) {
            const team = this.teams.find(t => t.code === teamCode);
            const actual = this.getActualPosition(teamCode);
            if (!team || actual === '?') return '-';
            return Math.abs(team.position - actual);
        },

        getDeltaDirection(teamCode) {
            const team = this.teams.find(t => t.code === teamCode);
            const actual = this.getActualPosition(teamCode);
            if (!team || actual === '?') return null;
            return team.position > actual ? 'up' : 'down';
        },

        // ========== UI HELPERS ==========
        showLoadingToast() {
            const toast = document.getElementById('saving-toast');
            if (toast) toast.classList.remove('hidden');
        },

        hideLoadingToast() {
            const toast = document.getElementById('saving-toast');
            if (toast) toast.classList.add('hidden');
        }
    };
}

/**
 * Safely parse JSON with fallback
 */
function parseJSON(jsonString, fallback) {
    try {
        return JSON.parse(jsonString || JSON.stringify(fallback));
    } catch {
        return fallback;
    }
}
