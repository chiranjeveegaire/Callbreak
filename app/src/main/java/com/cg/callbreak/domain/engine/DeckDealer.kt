package com.cg.callbreak.domain.engine

import com.cg.callbreak.domain.model.Card
import com.cg.callbreak.domain.model.GameMode
import java.security.SecureRandom
import kotlin.random.Random

object DeckDealer {

    fun createShuffledDeck(seed: Long? = null): List<Card> {
        val deck = Card.FULL_DECK.toMutableList()
        if (seed != null) {
            val rng = Random(seed)
            for (i in deck.lastIndex downTo 1) {
                val j = rng.nextInt(i + 1)
                val tmp = deck[i]
                deck[i] = deck[j]
                deck[j] = tmp
            }
        } else {
            val secureRandom = SecureRandom()
            for (i in deck.lastIndex downTo 1) {
                val j = secureRandom.nextInt(i + 1)
                val tmp = deck[i]
                deck[i] = deck[j]
                deck[j] = tmp
            }
        }
        validateFullDeck(deck)
        return deck.toList()
    }

    fun validateFullDeck(deck: List<Card>) {
        require(deck.size == 52) { "Deck must contain exactly 52 cards, found ${deck.size}" }
        require(deck.toSet().size == 52) { "Deck contains duplicate cards" }
    }

    fun dealHands(
        mode: GameMode,
        seed: Long? = null
    ): List<List<Card>> {
        val deck = createShuffledDeck(seed)
        val cardsPerPlayer = mode.tricksPerRound
        require(cardsPerPlayer * 4 <= deck.size) { "Cannot deal $cardsPerPlayer cards to 4 players" }

        val hands = List(4) { playerIndex ->
            val start = playerIndex * cardsPerPlayer
            sortHand(deck.subList(start, start + cardsPerPlayer))
        }

        // Verify zero duplicate cards across all dealt hands
        val allDealt = hands.flatten()
        require(allDealt.size == cardsPerPlayer * 4) { "Invalid total dealt card count" }
        require(allDealt.toSet().size == allDealt.size) { "Duplicate card detected across player hands" }

        if (cardsPerPlayer == 13) {
            require(allDealt.size == 52) { "Standard deal must distribute all 52 cards" }
        }
        return hands
    }

    fun sortHand(cards: List<Card>): List<Card> = cards.sorted()
}
