package com.example.superultima.cardgame;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The core logic for a Super Ultima game session.
 * Handles deck distribution, turn management, and determining round winners.
 */
public class Game implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Number of players in the game (Local + Remote or Local + CPU). */
    private int playerCount;

    /** Index of the player whose turn it is to pick a statistic. */
    private int currentPlayerTurn = 0;

    /** Each player has their own list of cards (their deck). */
    private List<List<CardInfo>> playerDecks;

    /**
     * Cards held aside during a tie. When a round ties, no one wins yet -
     * the cards wait here and get added to whoever wins the NEXT round.
     */
    private List<CardInfo> pot = new ArrayList<>();

    /**
     * The outcome of a single round: who won (or -1 for a tie), and the
     * stat value each player's card had, so the UI can show both sides.
     */


    public static class RoundResult implements Serializable {
        private static final long serialVersionUID = 1L;

        /** Index of the winning player, or -1 if the round was a tie. */
        public final int winnerIndex;

        /**
         * The compared stat's value for each player, indexed by player id.
         * Double.NaN means that player had no card in this round (already out).
         */
        public final double[] statValues;

        /** True for the winning card, or for every card in a tie. */
        public final boolean[] best;

        public RoundResult(int winnerIndex, double[] statValues, boolean[] best) {
            this.winnerIndex = winnerIndex;
            this.statValues = statValues;
            this.best = best;
        }

        public boolean isTie() {
            return winnerIndex == -1;
        }
    }

    /**
     * Initializes a new game, shuffles the deck, and deals cards to all players.
     * The shuffle order is random (not reproducible) - use this for single-device
     * modes (bot mode, pass & play).
     * @param playerCount Total players (2-4).
     * @param fullDeck The complete list of cards to be used.
     */
    public Game(int playerCount, List<CardInfo> fullDeck) {
        this(playerCount, fullDeck, new java.util.Random().nextLong());
    }

    /**
     * Initializes a new game using a specific shuffle seed, so that two
     * devices holding the same deck data can each build an IDENTICAL
     * shuffled/dealt game locally, without ever sending card data between
     * them. Used for nearby multiplayer: the host picks a random seed and
     * sends just that number to the guest; both sides call this constructor
     * with the same seed and end up with the same game state.
     * @param playerCount Total players (2-4).
     * @param fullDeck The complete list of cards to be used.
     * @param shuffleSeed The seed used to shuffle the deck.
     */
    public Game(int playerCount, List<CardInfo> fullDeck, long shuffleSeed) {
        this.playerCount = playerCount;
        this.playerDecks = new ArrayList<>();

        // Create an empty deck for each player.
        for (int i = 0; i < playerCount; i++) {
            playerDecks.add(new ArrayList<>());
        }

        // Shuffle the starting deck using the given seed, so the same seed
        // always produces the same shuffle order.
        List<CardInfo> shuffledDeck = new ArrayList<>(fullDeck);
        Collections.shuffle(shuffledDeck, new java.util.Random(shuffleSeed));

        // Distribute cards evenly among players.
        for (int i = 0; i < shuffledDeck.size(); i++) {
            playerDecks.get(i % playerCount).add(shuffledDeck.get(i));
        }
    }

    public int getCurrentPlayerTurn() {
        return currentPlayerTurn;
    }

    /**
     * Retrieves the top card currently held by a specific player.
     * @param playerId The index of the player.
     * @return The top CardInfo object, or null if the player has no cards left.
     */
    public CardInfo getPlayerCard(int playerId) {
        if (playerId < 0 || playerId >= playerDecks.size()) {
            return null;
        }

        List<CardInfo> playerDeck = playerDecks.get(playerId);
        if (playerDeck.isEmpty()) {
            return null;
        }

        return playerDeck.get(0);
    }

    /**
     * Retrieves the top card of the player whose turn it is.
     */
    public CardInfo getCurrentCard() {
        return getPlayerCard(currentPlayerTurn);
    }

    /**
     * Plays a round by comparing the selected statistic across all active players.
     * The player with the highest value wins all cards played in the round
     * (plus anything left over from a previous tie). If two or more players
     * tie for the highest value, no one wins yet - the cards carry over into
     * the pot and get claimed by the winner of the next round.
     * @param statIndex The index of the statistic being compared (0-5).
     * @return A RoundResult describing the winner (or tie) and each player's stat value.
     */
    public RoundResult playRound(int statIndex) {
        double[] statValues = new double[playerCount];
        java.util.Arrays.fill(statValues, Double.NaN);
        CardInfo[] played = new CardInfo[playerCount];

        // Is a SuperUltima on the table this round?
        int superOwner = -1;
        for (int i = 0; i < playerCount; i++) {
            List<CardInfo> deck = playerDecks.get(i);
            if (!deck.isEmpty() && deck.get(0).superUltima) {
                superOwner = i;
            }
        }

        // Which cards can win this round.
        boolean[] competes = new boolean[playerCount];
        double highestValue = Double.NEGATIVE_INFINITY;

        // Collect the top card from every player who still has cards.
        for (int i = 0; i < playerCount; i++) {
            List<CardInfo> playerDeck = playerDecks.get(i);
            if (playerDeck.isEmpty()) {
                continue;
            }

            CardInfo card = playerDeck.remove(0);
            played[i] = card;

            CardInfo.Statistic stat = card.statistics[statIndex];
            if (stat == null) {
                continue;
            }
            statValues[i] = stat.value;

            // SuperUltima beats every card except the number 1 cards.
            competes[i] = superOwner == -1 || card.superUltima || card.number == 1;

            if (competes[i] && stat.value > highestValue) {
                highestValue = stat.value;
            }
        }

        // Find the winner (or a tie) among the cards that can win.
        boolean[] best = new boolean[playerCount];
        int roundWinner = -1;
        int bestCount = 0;
        for (int i = 0; i < playerCount; i++) {
            if (competes[i] && statValues[i] == highestValue) {
                best[i] = true;
                roundWinner = i;
                bestCount++;
            }
        }
        boolean tie = bestCount > 1;

        // Cards that lost to SuperUltima go straight to its owner.
        // The cards that compared go into the pot.
        for (int i = 0; i < playerCount; i++) {
            if (played[i] == null) {
                continue;
            }
            if (competes[i]) {
                pot.add(played[i]);
            } else {
                playerDecks.get(superOwner).add(played[i]);
            }
        }

        if (tie) {
            // The pot carries over. If the player who chooses has no
            // cards left, the turn moves to the next player with cards.
            while (playerDecks.get(currentPlayerTurn).isEmpty() && !isGameOver()) {
                currentPlayerTurn = (currentPlayerTurn + 1) % playerCount;
            }
            return new RoundResult(-1, statValues, best);
        }

        // The winner takes the pot and gets the next turn.
        playerDecks.get(roundWinner).addAll(pot);
        pot.clear();
        currentPlayerTurn = roundWinner;

        return new RoundResult(roundWinner, statValues, best);
    }


    /**
     * Checks if the game is over (when only one player has cards left).
     */
    public boolean isGameOver() {
        int activePlayers = 0;
        for (List<CardInfo> deck : playerDecks) {
            if (!deck.isEmpty()) {
                activePlayers++;
            }
        }
        return activePlayers <= 1;
    }

    /**
     * Returns the index of the overall game winner.
     */
    public int getWinner() {
        for (int i = 0; i < playerCount; i++) {
            if (!playerDecks.get(i).isEmpty()) {
                return i;
            }
        }
        return 0;
    }
}