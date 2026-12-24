package com.github.laxika.magicalvibes.model.planar;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.InCopies;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Mutable planar state, accessed under the owning game's monitor. */
@InCopies(InCopies.Treatment.COPIED)
public final class PlanechaseState {
    public final List<Card> deck = new ArrayList<>();
    public final List<PlanarObject> faceUp = new ArrayList<>();
    public final Map<UUID, Integer> specialActionRolls = new HashMap<>();
    public final Set<UUID> blankRollChaosSources = new HashSet<>();
    public UUID controllerId;
    public int rollTurn = -1;
    public long rollSequence;
    public PlanarDieResult lastRoll;
    public UUID lastRollPlayerId;
    /** Turn number in which the currently face-up planes were last entered by planeswalking. */
    public int planeswalkedToTurn = -1;
    /** Plane names entered by planeswalking during that turn. */
    public final Set<String> planeswalkedToNamesThisTurn = new HashSet<>();

    public int rollCost(UUID playerId, int turn) {
        return rollTurn == turn ? specialActionRolls.getOrDefault(playerId, 0) : 0;
    }

    public void recordSpecialAction(UUID playerId, int turn) {
        if (rollTurn != turn) {
            specialActionRolls.clear();
            rollTurn = turn;
        }
        specialActionRolls.merge(playerId, 1, Integer::sum);
    }
}
