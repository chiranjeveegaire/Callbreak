package com.cg.callbreak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cg.callbreak.data.audio.SoundAndHapticEngine
import com.cg.callbreak.data.repository.CallbreakRepository
import com.cg.callbreak.domain.ai.CallbreakAI
import com.cg.callbreak.domain.engine.CallbreakEngine
import com.cg.callbreak.domain.engine.CallbreakRules
import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.AiPersonality
import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.GamePhase
import com.cg.callbreak.domain.model.GameState
import com.cg.callbreak.domain.model.MatchSummary
import com.cg.callbreak.domain.model.ScoringRules
import com.cg.callbreak.domain.model.Suit
import com.cg.callbreak.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class TableUiState(
    val gameState: GameState? = null,
    val selectedCard: Card? = null,
    val legalCards: List<Card> = emptyList(),
    val suggestedBid: Int? = null,
    val lastCompletedSummary: MatchSummary? = null,
    val toastMessage: String? = null
)

class GameViewModel(
    private val repository: CallbreakRepository,
    private val soundEngine: SoundAndHapticEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(TableUiState())
    val uiState: StateFlow<TableUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var persistJob: Job? = null
    private var actionGuard = false
    private var lastActionTimeMs = 0L
    private var latestSettings: UserSettings = UserSettings()
    private var matchRecorded = false

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { latestSettings = it }
        }
        viewModelScope.launch {
            repository.profileFlow.collect { profile ->
                val state = _uiState.value.gameState ?: return@collect
                val human = state.players.getOrNull(0) ?: return@collect
                val updatedName = profile.username.ifBlank { "You" }
                if (human.name != updatedName) {
                    val nextPlayers = state.players.mapIndexed { idx, p ->
                        if (idx == 0) p.copy(name = updatedName) else p
                    }
                    _uiState.value = _uiState.value.copy(gameState = state.copy(players = nextPlayers))
                }
            }
        }
    }

    fun startNewMatch() {
        cancelBackgroundJobs()
        matchRecorded = false

        viewModelScope.launch {
            latestSettings = repository.settingsFlow.first()
            val profile = repository.profileFlow.first()
            val initial = CallbreakEngine.createNewMatch(
                mode = GameMode.OFFLINE_CLASSIC,
                difficulty = AiDifficulty.HARD,
                humanName = profile.username.ifBlank { "You" },
                aiNames = listOf("Rahul", "CG", "Jeevan"),
                totalRounds = 5,
                scoringRules = ScoringRules()
            )
            soundEngine.playShuffle()
            _uiState.value = TableUiState(gameState = initial)
            persistState(initial)
            syncAndDriveAi(initial)
        }
    }

    fun resumeSavedMatch(onLoaded: () -> Unit = {}, onMissing: () -> Unit = {}) {
        cancelBackgroundJobs()
        matchRecorded = false

        viewModelScope.launch {
            val saved = repository.loadActiveGame()
            if (saved == null || saved.phase is GamePhase.MatchComplete) {
                onMissing()
                return@launch
            }
            latestSettings = repository.settingsFlow.first()
            val enforced = saved.copy(
                scoringRules = saved.scoringRules.copy(
                    mustPlayHigherCardWhenFollowing = true,
                    mustPlayTrumpWhenVoid = true
                )
            )
            _uiState.value = TableUiState(gameState = enforced)
            syncAndDriveAi(enforced)
            onLoaded()
        }
    }

    fun submitHumanBid(bid: Int) {
        val state = _uiState.value.gameState ?: return
        val bidding = state.phase as? GamePhase.Bidding ?: return
        if (bidding.currentPlayerIndex != 0 || !canAcceptTap()) return

        actionGuard = true
        try {
            val next = CallbreakEngine.submitBid(state, playerIndex = 0, bid = bid)
            soundEngine.playTap()
            _uiState.value = _uiState.value.copy(
                gameState = next,
                selectedCard = null,
                toastMessage = next.lastMessage
            )
            persistState(next)
            syncAndDriveAi(next)
        } finally {
            actionGuard = false
        }
    }

    /**
     * Instant one-touch send: tapping any legal card immediately plays it.
     * Tapping an illegal (greyed-out) card gives crisp feedback on what must be played.
     */
    fun onCardTapped(card: Card) {
        val state = _uiState.value.gameState ?: return
        val playing = state.phase as? GamePhase.Playing ?: return
        if (playing.currentPlayerIndex != 0 || !canAcceptTap()) return

        val legal = CallbreakRules.getLegalCards(state.players[0].hand, state.currentTrick, state.scoringRules)
        if (card !in legal) {
            soundEngine.hapticTick(18)
            _uiState.value = _uiState.value.copy(
                toastMessage = buildIllegalMoveMessage(state, legal)
            )
            return
        }

        playHumanCard(card)
    }

    fun playHumanCard(card: Card) {
        val state = _uiState.value.gameState ?: return
        val playing = state.phase as? GamePhase.Playing ?: return
        if (playing.currentPlayerIndex != 0 || actionGuard) return

        val legal = CallbreakRules.getLegalCards(state.players[0].hand, state.currentTrick, state.scoringRules)
        if (card !in legal) {
            soundEngine.hapticTick(18)
            _uiState.value = _uiState.value.copy(
                toastMessage = buildIllegalMoveMessage(state, legal)
            )
            return
        }

        actionGuard = true
        lastActionTimeMs = System.currentTimeMillis()
        try {
            val next = CallbreakEngine.playCard(state, playerIndex = 0, card = card)
            soundEngine.playCardPlace()
            _uiState.value = _uiState.value.copy(
                gameState = next,
                selectedCard = null,
                legalCards = emptyList(),
                toastMessage = next.lastMessage
            )
            persistState(next)
            syncAndDriveAi(next)
        } finally {
            actionGuard = false
        }
    }

    private fun buildIllegalMoveMessage(state: GameState, legal: List<Card>): String {
        val leadSuit = state.leadSuit ?: return "Illegal card"
        val currentWinner = state.currentTrick.takeIf { it.isNotEmpty() }?.let {
            CallbreakRules.determineWinningPlay(it).card
        }
        val handHasLeadSuit = state.players[0].hand.any { it.suit == leadSuit }
        return when {
            handHasLeadSuit && currentWinner != null && currentWinner.suit == leadSuit &&
                legal.all { it.suit == leadSuit && it.rank.power > currentWinner.rank.power } ->
                "Must win with higher ${leadSuit.symbol}"
            handHasLeadSuit -> "Must follow ${leadSuit.symbol}"
            legal.isNotEmpty() && legal.all { it.suit == Suit.TRUMP } ->
                if (currentWinner?.suit == Suit.TRUMP) "Must win with higher ♠" else "Must play ♠"
            else -> "Illegal card"
        }
    }

    fun continueNextRound() {
        val state = _uiState.value.gameState ?: return
        if (state.phase !is GamePhase.RoundComplete || !canAcceptTap()) return

        val next = CallbreakEngine.startNextRound(state)
        soundEngine.playShuffle()
        _uiState.value = _uiState.value.copy(
            gameState = next,
            selectedCard = null,
            toastMessage = next.lastMessage
        )
        persistState(next)
        syncAndDriveAi(next)
    }

    private fun canAcceptTap(): Boolean {
        if (actionGuard) return false
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < 55L) return false
        lastActionTimeMs = now
        return true
    }

    private fun persistState(state: GameState) {
        if (state.phase is GamePhase.MatchComplete) return
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            repository.saveActiveGame(state)
        }
    }

    private fun syncAndDriveAi(state: GameState) {
        when (val phase = state.phase) {
            is GamePhase.Bidding -> {
                val suggestion = if (phase.currentPlayerIndex == 0) {
                    computeSuggestedBid(state)
                } else {
                    null
                }
                _uiState.value = _uiState.value.copy(
                    legalCards = emptyList(),
                    suggestedBid = suggestion
                )
                if (phase.currentPlayerIndex != 0) {
                    scheduleAiBid(phase.currentPlayerIndex)
                }
            }
            is GamePhase.Playing -> {
                val legal = if (phase.currentPlayerIndex == 0) {
                    CallbreakRules.getLegalCards(state.players[0].hand, state.currentTrick, state.scoringRules)
                } else {
                    emptyList()
                }
                _uiState.value = _uiState.value.copy(legalCards = legal, suggestedBid = null)
                if (phase.currentPlayerIndex != 0) {
                    scheduleAiPlay(phase.currentPlayerIndex)
                }
            }
            is GamePhase.TrickComplete -> {
                val winnerIdx = phase.completedTrick.winnerIndex
                soundEngine.playTrickWin(winnerIdx == 0)
                _uiState.value = _uiState.value.copy(
                    legalCards = emptyList(),
                    selectedCard = null,
                    suggestedBid = null
                )
                aiJob?.cancel()
                aiJob = viewModelScope.launch {
                    delay(if (latestSettings.animationsEnabled) 760L else 280L)
                    val current = _uiState.value.gameState ?: return@launch
                    val next = CallbreakEngine.finishTrick(current)
                    _uiState.value = _uiState.value.copy(gameState = next)
                    when (next.phase) {
                        is GamePhase.RoundComplete -> {
                            soundEngine.playRoundComplete()
                            persistState(next)
                        }
                        is GamePhase.MatchComplete -> {
                            onMatchCompleted(next)
                        }
                        else -> {
                            persistState(next)
                            syncAndDriveAi(next)
                        }
                    }
                }
            }
            is GamePhase.RoundComplete -> {
                _uiState.value = _uiState.value.copy(
                    legalCards = emptyList(),
                    selectedCard = null,
                    suggestedBid = null
                )
            }
            is GamePhase.MatchComplete -> {
                _uiState.value = _uiState.value.copy(suggestedBid = null)
                onMatchCompleted(state)
            }
            else -> {
                _uiState.value = _uiState.value.copy(legalCards = emptyList(), suggestedBid = null)
            }
        }
    }

    private fun computeSuggestedBid(state: GameState): Int {
        val humanHand = state.players.getOrNull(0)?.hand.orEmpty()
        if (humanHand.isEmpty()) return 1
        return CallbreakAI.chooseBid(
            hand = humanHand,
            difficulty = AiDifficulty.HARD,
            mode = state.mode,
            rules = state.scoringRules,
            personality = AiPersonality.ADAPTIVE
        ).coerceIn(1, 8)
    }

    private fun scheduleAiBid(playerIndex: Int) {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(if (latestSettings.animationsEnabled) 290L else 90L)
            val current = _uiState.value.gameState ?: return@launch
            if (current.phase !is GamePhase.Bidding || current.phase.currentPlayerIndex != playerIndex) return@launch
            val aiPlayer = current.players[playerIndex]
            val bid = CallbreakAI.chooseBid(
                hand = aiPlayer.hand,
                difficulty = AiDifficulty.HARD,
                mode = current.mode,
                rules = current.scoringRules,
                personality = aiPlayer.aiPersonality
            )
            val next = CallbreakEngine.submitBid(current, playerIndex, bid)
            soundEngine.playTap()
            _uiState.value = _uiState.value.copy(gameState = next, toastMessage = next.lastMessage)
            persistState(next)
            syncAndDriveAi(next)
        }
    }

    private fun scheduleAiPlay(playerIndex: Int) {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(if (latestSettings.animationsEnabled) 320L else 100L)
            val current = _uiState.value.gameState ?: return@launch
            if (current.phase !is GamePhase.Playing || current.phase.currentPlayerIndex != playerIndex) return@launch
            val card = CallbreakAI.chooseCard(buildAiContext(current, playerIndex))
            val next = CallbreakEngine.playCard(current, playerIndex, card)
            soundEngine.playCardPlace()
            _uiState.value = _uiState.value.copy(gameState = next, toastMessage = next.lastMessage)
            persistState(next)
            syncAndDriveAi(next)
        }
    }

    private fun onMatchCompleted(state: GameState) {
        if (matchRecorded) return
        matchRecorded = true
        val summary = CallbreakEngine.buildMatchSummary(state) ?: return
        if (summary.humanWon) soundEngine.playVictory() else soundEngine.playRoundComplete()
        _uiState.value = _uiState.value.copy(lastCompletedSummary = summary)
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordCompletedMatch(summary)
        }
    }

    private fun buildAiContext(state: GameState, playerIndex: Int): CallbreakAI.PublicGameContext {
        val player = state.players[playerIndex]
        val opponents = state.players.filterIndexed { i, _ -> i != playerIndex }.map { it.totalScore }
        return CallbreakAI.PublicGameContext(
            difficulty = AiDifficulty.HARD,
            mode = state.mode,
            rules = state.scoringRules,
            ownHand = player.hand,
            ownBid = player.currentBid,
            ownTricksWon = player.tricksWonThisRound,
            ownTotalScore = player.totalScore,
            opponentScores = opponents,
            currentTrick = state.currentTrick,
            completedTricksThisRound = state.completedTricksThisRound,
            tricksRemaining = state.tricksRemaining,
            personality = player.aiPersonality
        )
    }

    private fun cancelBackgroundJobs() {
        aiJob?.cancel()
        persistJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        cancelBackgroundJobs()
    }

    class Factory(
        private val repository: CallbreakRepository,
        private val soundEngine: SoundAndHapticEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository, soundEngine) as T
        }
    }
}
