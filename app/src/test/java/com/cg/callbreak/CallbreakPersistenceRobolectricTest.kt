package com.cg.callbreak

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.cg.callbreak.data.local.db.CallbreakDatabase
import com.cg.callbreak.data.local.preferences.SettingsDataStore
import com.cg.callbreak.data.repository.CallbreakRepository
import com.cg.callbreak.data.repository.SavedGameCodec
import com.cg.callbreak.domain.engine.CallbreakEngine
import com.cg.callbreak.domain.model.AiDifficulty
import com.cg.callbreak.domain.model.GameMode
import com.cg.callbreak.domain.model.PlayerProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import android.Manifest
import android.content.pm.PackageManager
import com.cg.callbreak.domain.ai.CallbreakAI
import com.cg.callbreak.domain.model.AnimationSpeed
import com.cg.callbreak.domain.model.CardSizeOption
import com.cg.callbreak.domain.model.GamePhase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CallbreakPersistenceRobolectricTest {

    @Test
    fun appIdentityMatchesSpecificationAndRequestsNoInternetPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Callbreak", context.getString(R.string.app_name))
        assertEquals("com.cg.callbreak", context.packageName)

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "Pure offline app must NOT request INTERNET permission",
            permissions.contains(Manifest.permission.INTERNET)
        )
    }

    @Test
    fun savedGameCodecRoundTripsFullGameState() {
        val state = CallbreakEngine.createNewMatch(
            mode = GameMode.BLIND_BID,
            difficulty = AiDifficulty.HARD,
            humanName = "Champion",
            seed = 888L
        )
        val encoded = SavedGameCodec.encodeGameState(state)
        val decoded = SavedGameCodec.decodeGameState(encoded)
        assertNotNull(decoded)
        assertEquals(state.matchId, decoded!!.matchId)
        assertEquals(state.mode, decoded.mode)
        assertEquals(4, decoded.players.size)
        assertEquals(state.players[0].hand, decoded.players[0].hand)
        assertEquals(state.players[1].aiPersonality, decoded.players[1].aiPersonality)
        assertEquals(state.players[2].aiPersonality, decoded.players[2].aiPersonality)
        assertEquals(state.players[3].aiPersonality, decoded.players[3].aiPersonality)
    }

    @Test
    fun repositoryPersistsNormalizedMatchRecordsAchievementsAndSettings() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, CallbreakDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dataStore = SettingsDataStore(context)
            val repo = CallbreakRepository(db, dataStore)
            repo.saveProfile(PlayerProfile(username = "HimalayanAce", avatarId = "crown", xp = 300, onboardingCompleted = true))
            val loadedProfile = repo.profileFlow.first()
            assertEquals("HimalayanAce", loadedProfile.username)
            assertEquals(2, loadedProfile.level)

            // Persist new offline settings fields
            repo.updateSettings {
                it.copy(
                    cardSize = CardSizeOption.LARGE,
                    animationSpeed = AnimationSpeed.REDUCED,
                    musicEnabled = true,
                    musicVolume = 0.5f,
                    undoEnabled = false
                )
            }
            val savedSettings = repo.settingsFlow.first()
            assertEquals(CardSizeOption.LARGE, savedSettings.cardSize)
            assertEquals(AnimationSpeed.REDUCED, savedSettings.animationSpeed)
            assertTrue(savedSettings.musicEnabled)
            assertFalse(savedSettings.undoEnabled)

            // Save & resume active match
            val match = CallbreakEngine.createNewMatch(GameMode.SUPER_8, AiDifficulty.NORMAL, seed = 55L)
            repo.saveActiveGame(match)
            val resumed = repo.loadActiveGame()
            assertNotNull(resumed)
            assertEquals(GameMode.SUPER_8, resumed!!.mode)
            assertEquals(8, resumed.players[0].hand.size)

            // Play a 1-round match to completion and verify normalized Room v2 tables
            var state = CallbreakEngine.createNewMatch(
                mode = GameMode.OFFLINE_CLASSIC,
                difficulty = AiDifficulty.EASY,
                totalRounds = 1,
                seed = 101L
            )
            var guard = 0
            while (state.phase !is GamePhase.MatchComplete && guard < 300) {
                guard++
                state = when (val phase = state.phase) {
                    is GamePhase.Bidding -> {
                        val p = state.players[phase.currentPlayerIndex]
                        CallbreakEngine.submitBid(
                            state,
                            phase.currentPlayerIndex,
                            CallbreakAI.chooseBid(p.hand, p.difficulty, state.mode, state.scoringRules, seed = guard.toLong())
                        )
                    }
                    is GamePhase.Playing -> {
                        val p = state.players[phase.currentPlayerIndex]
                        val card = CallbreakAI.chooseCard(
                            CallbreakAI.PublicGameContext(
                                difficulty = p.difficulty,
                                mode = state.mode,
                                rules = state.scoringRules,
                                ownHand = p.hand,
                                ownBid = p.currentBid,
                                ownTricksWon = p.tricksWonThisRound,
                                ownTotalScore = p.totalScore,
                                opponentScores = state.players.filterIndexed { i, _ -> i != p.seatIndex }.map { it.totalScore },
                                currentTrick = state.currentTrick,
                                completedTricksThisRound = state.completedTricksThisRound,
                                tricksRemaining = state.tricksRemaining,
                                randomSeed = guard.toLong()
                            )
                        )
                        CallbreakEngine.playCard(state, phase.currentPlayerIndex, card)
                    }
                    is GamePhase.TrickComplete -> CallbreakEngine.finishTrick(state)
                    is GamePhase.RoundComplete -> CallbreakEngine.startNextRound(state)
                    else -> state
                }
            }
            val summary = CallbreakEngine.buildMatchSummary(state)!!
            repo.recordCompletedMatch(summary)

            assertEquals(13, db.matchHistoryDao().countTricksForMatch(summary.matchId))
            assertEquals(4, db.matchHistoryDao().getScoresForMatch(summary.matchId).size)
            val achievements = repo.achievementsFlow.first()
            assertTrue(achievements.any { it.id == "first_match" && it.unlocked })

            val statsAfterFirst = repo.statsFlow.first()
            assertEquals(1, statsAfterFirst.gamesPlayed)
            assertEquals(13, statsAfterFirst.totalTricksPlayed)
            assertEquals(1, statsAfterFirst.totalBidsCount)
            assertEquals(statsAfterFirst.gamesPlayed - statsAfterFirst.gamesWon, statsAfterFirst.gamesLost)
            assertEquals(statsAfterFirst.totalBidsCount - statsAfterFirst.successfulBids, statsAfterFirst.failedBids)

            // Rename user, set photo, restore default avatar -> stats MUST NOT reset
            repo.saveUserName("Aarush")
            repo.saveUserPhoto("/data/user/0/com.cg.callbreak/files/avatars/avatar_1.jpg")
            var updatedProfile = repo.profileFlow.first()
            assertEquals("local_guest", updatedProfile.id)
            assertEquals("Aarush", updatedProfile.username)
            assertEquals("/data/user/0/com.cg.callbreak/files/avatars/avatar_1.jpg", updatedProfile.photoPath)
            assertEquals(statsAfterFirst, repo.statsFlow.first())

            repo.clearUserPhoto()
            updatedProfile = repo.profileFlow.first()
            assertEquals("Aarush", updatedProfile.username)
            assertEquals(null, updatedProfile.photoPath)
            assertEquals(statsAfterFirst, repo.statsFlow.first())

            // Start & complete a second match -> stats accumulate permanently
            var state2 = CallbreakEngine.createNewMatch(
                mode = GameMode.OFFLINE_CLASSIC,
                difficulty = AiDifficulty.NORMAL,
                humanName = updatedProfile.username,
                totalRounds = 1,
                seed = 202L
            )
            var guard2 = 0
            while (state2.phase !is GamePhase.MatchComplete && guard2 < 300) {
                guard2++
                state2 = when (val phase = state2.phase) {
                    is GamePhase.Bidding -> {
                        val p = state2.players[phase.currentPlayerIndex]
                        CallbreakEngine.submitBid(
                            state2,
                            phase.currentPlayerIndex,
                            CallbreakAI.chooseBid(p.hand, p.difficulty, state2.mode, state2.scoringRules, seed = guard2.toLong(), personality = p.aiPersonality)
                        )
                    }
                    is GamePhase.Playing -> {
                        val p = state2.players[phase.currentPlayerIndex]
                        val card = CallbreakAI.chooseCard(
                            CallbreakAI.PublicGameContext(
                                difficulty = p.difficulty,
                                mode = state2.mode,
                                rules = state2.scoringRules,
                                ownHand = p.hand,
                                ownBid = p.currentBid,
                                ownTricksWon = p.tricksWonThisRound,
                                ownTotalScore = p.totalScore,
                                opponentScores = state2.players.filterIndexed { i, _ -> i != p.seatIndex }.map { it.totalScore },
                                currentTrick = state2.currentTrick,
                                completedTricksThisRound = state2.completedTricksThisRound,
                                tricksRemaining = state2.tricksRemaining,
                                randomSeed = guard2.toLong(),
                                personality = p.aiPersonality
                            )
                        )
                        CallbreakEngine.playCard(state2, phase.currentPlayerIndex, card)
                    }
                    is GamePhase.TrickComplete -> CallbreakEngine.finishTrick(state2)
                    is GamePhase.RoundComplete -> CallbreakEngine.startNextRound(state2)
                    else -> state2
                }
            }
            val summary2 = CallbreakEngine.buildMatchSummary(state2)!!
            repo.recordCompletedMatch(summary2)

            val statsAfterSecond = repo.statsFlow.first()
            assertEquals(2, statsAfterSecond.gamesPlayed)
            assertEquals(26, statsAfterSecond.totalTricksPlayed)
            assertEquals(2, statsAfterSecond.totalBidsCount)
            assertEquals(statsAfterFirst.totalTricks + summary2.humanTricks, statsAfterSecond.totalTricks)
        } finally {
            db.close()
        }
    }
}
