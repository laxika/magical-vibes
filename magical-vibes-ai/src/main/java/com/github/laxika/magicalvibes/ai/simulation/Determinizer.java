package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Randomizes hidden information for Information Set MCTS (IS-MCTS).
 * Creates a "determinization" by shuffling unknown cards (opponent's hand, both decks)
 * while preserving all information the AI has, the top card of a library it can see included.
 */
public class Determinizer {

    private final UnaryOperator<GameData> copier;

    /** @param copier copies a game for the simulator that plays on it ({@link GameSimulator#copyOf}) */
    public Determinizer(UnaryOperator<GameData> copier) {
        this.copier = copier;
    }

    /**
     * Produces a determinized copy of the game state where hidden information
     * (opponent's hand, opponent's deck, AI's deck order) is randomized.
     *
     * @param gd                 The game state to determinize (will be deep-copied first)
     * @param aiPlayerId         The AI player's ID (whose hand is known and preserved)
     * @param visibleLibraryTops The ids of the cards on top of a library the AI player can see (CR 401.5), which stay
     *                           there
     * @param rng                Random source for shuffling, and for the seed of each game's own random source: what is
     *                           random in the copy differs from what the real game will do, and between copies
     * @return A new GameData with randomized hidden info
     */
    public GameData determinize(GameData gd, UUID aiPlayerId, Set<UUID> visibleLibraryTops, Random rng) {
        GameData copy = copier.apply(gd);
        for (GameData frame : copy.session.frames()) {
            randomizeFrame(frame, aiPlayerId, visibleLibraryTops, rng);
            frame.random = new GameRandom(rng.nextLong());
        }
        return copy;
    }

    private void randomizeFrame(GameData copy, UUID aiPlayerId, Set<UUID> visibleLibraryTops, Random rng) {

        UUID opponentId = null;
        for (UUID id : copy.orderedPlayerIds) {
            if (!id.equals(aiPlayerId)) {
                opponentId = id;
                break;
            }
        }
        if (opponentId == null) return;

        // Collect all cards the AI cannot see
        List<Card> unknownPool = new ArrayList<>();

        // Opponent's hand — unknown to AI
        List<Card> oppHand = copy.playerHands.get(opponentId);
        int oppHandSize = oppHand != null ? oppHand.size() : 0;
        if (oppHand != null) {
            unknownPool.addAll(oppHand);
            oppHand.clear();
        }

        // Opponent's deck — unknown order and content, but for a top card the AI sees
        List<Card> oppDeck = copy.playerDecks.get(opponentId);
        if (oppDeck != null) {
            List<Card> unseen = unseenCards(oppDeck, visibleLibraryTops);
            unknownPool.addAll(unseen);
            unseen.clear();
        }

        // AI's own deck — known content but unknown order
        List<Card> aiDeck = copy.playerDecks.get(aiPlayerId);
        if (aiDeck != null) {
            Collections.shuffle(unseenCards(aiDeck, visibleLibraryTops), rng);
        }

        // Shuffle the unknown pool
        Collections.shuffle(unknownPool, rng);

        // Redistribute: fill opponent's hand with the correct number of cards
        if (oppHand != null) {
            for (int i = 0; i < oppHandSize && !unknownPool.isEmpty(); i++) {
                oppHand.add(unknownPool.removeFirst());
            }
        }

        // Remaining cards go to opponent's deck
        if (oppDeck != null) {
            oppDeck.addAll(unknownPool);
        }


    }

    /** The part of {@code library} the AI doesn't see, as a view of it: all of it, or all but a top card it sees. */
    private static List<Card> unseenCards(List<Card> library, Set<UUID> visibleLibraryTops) {
        boolean topVisible = !library.isEmpty() && visibleLibraryTops.contains(library.getFirst().getId());
        return library.subList(topVisible ? 1 : 0, library.size());
    }
}
