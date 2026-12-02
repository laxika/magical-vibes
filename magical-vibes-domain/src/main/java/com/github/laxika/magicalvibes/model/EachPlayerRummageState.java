package com.github.laxika.magicalvibes.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Progress state for a flow in which several players choose cards to discard one after another and the chosen cards
 * are discarded together afterwards ({@code DiscardEffect} over several players, Cait, Cage Brawler). The flow is
 * driven one player at a time and re-runs on each discard choice (via {@code rerunCurrentEffectAfterInteraction}).
 */
public class EachPlayerRummageState {

    /** Whether a flow is in progress (guards fresh initialization). */
    public boolean active;
    /** The player currently choosing/discarding. */
    public UUID currentPlayerId;
    /** Number of cards the current player is drawing after their discard completes. */
    public int pendingDraw;
    /** Players (APNAP order) not yet processed. */
    public final Deque<UUID> remaining = new ArrayDeque<>();
    /** Amount selected by each processed player when the shared result is deferred. */
    public final Map<UUID, Integer> chosenAmounts = new LinkedHashMap<>();
    /** Whether selections are collected before any chosen cards are discarded. */
    public boolean deferDiscards;
    /** Cards selected while discards are deferred. */
    public final List<SelectedDiscard> selectedDiscards = new ArrayList<>();

    public void reset() {
        active = false;
        currentPlayerId = null;
        pendingDraw = 0;
        remaining.clear();
        chosenAmounts.clear();
        deferDiscards = false;
        selectedDiscards.clear();
    }

    /**
     * A card chosen for a deferred discard. {@code applyDiscardToLibraryReplacement} records the
     * owner's answer to an optional "put it on top of your library instead" replacement, taken when
     * the card was chosen.
     */
    public record SelectedDiscard(UUID playerId, UUID cardId, boolean applyDiscardToLibraryReplacement) {

        public SelectedDiscard(UUID playerId, UUID cardId) {
            this(playerId, cardId, true);
        }
    }
}
