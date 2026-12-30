package com.cg.callbreak.domain.model

enum class Suit(
    val symbol: String,
    val displayName: String,
    val isRed: Boolean,
    val sortOrder: Int
) {
    SPADES("♠", "Spades", isRed = false, sortOrder = 0),
    HEARTS("♥", "Hearts", isRed = true, sortOrder = 1),
    DIAMONDS("♦", "Diamonds", isRed = true, sortOrder = 2),
    CLUBS("♣", "Clubs", isRed = false, sortOrder = 3);

    companion object {
        val TRUMP: Suit = SPADES
    }
}

enum class Rank(
    val power: Int,
    val label: String,
    val displayName: String
) {
    TWO(2, "2", "Two"),
    THREE(3, "3", "Three"),
    FOUR(4, "4", "Four"),
    FIVE(5, "5", "Five"),
    SIX(6, "6", "Six"),
    SEVEN(7, "7", "Seven"),
    EIGHT(8, "8", "Eight"),
    NINE(9, "9", "Nine"),
    TEN(10, "10", "Ten"),
    JACK(11, "J", "Jack"),
    QUEEN(12, "Q", "Queen"),
    KING(13, "K", "King"),
    ACE(14, "A", "Ace");

    companion object {
        fun fromPower(power: Int): Rank =
            entries.firstOrNull { it.power == power }
                ?: error("Invalid card rank power: $power")
    }
}

data class Card(
    val suit: Suit,
    val rank: Rank
) : Comparable<Card> {
    val id: String get() = "${suit.name}_${rank.name}"
    val shortLabel: String get() = "${rank.label}${suit.symbol}"
    val isTrump: Boolean get() = suit == Suit.SPADES

    override fun compareTo(other: Card): Int {
        val suitDiff = suit.sortOrder - other.suit.sortOrder
        return if (suitDiff != 0) suitDiff else other.rank.power - rank.power
    }

    companion object {
        val FULL_DECK: List<Card> = buildList {
            for (suit in Suit.entries) {
                for (rank in Rank.entries) {
                    add(Card(suit, rank))
                }
            }
        }

        fun fromId(id: String): Card {
            val parts = id.split("_")
            require(parts.size == 2) { "Invalid card id: $id" }
            return Card(Suit.valueOf(parts[0]), Rank.valueOf(parts[1]))
        }
    }
}
