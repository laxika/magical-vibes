package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.BendingType;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The keyword and game actions a {@link TurnHistory} records players taking: investigating (CR 701.16a), foretelling
 * (CR 702.143a), bending, exerting (CR 701.43), flipping coins (CR 705.1), fighting (CR 701.14a), exploring
 * (CR 701.44a), venturing into the dungeon (CR 701.49a), and the spells and abilities that caused a guess or a pile
 * grouping.
 */
public final class KeywordActionHistory {

    private KeywordActionHistory() {
    }

    /** Whether {@code playerId} investigated. */
    public static boolean investigated(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.Investigated.class)
                .anyMatch(investigated -> playerId.equals(investigated.playerId()));
    }

    /** Whether {@code playerId} foretold a card. */
    public static boolean foretold(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.Foretold.class)
                .anyMatch(foretold -> playerId.equals(foretold.playerId()));
    }

    /** The kinds of bending {@code playerId} did. */
    public static Set<BendingType> bendingTypes(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Set.of();
        }
        return history.events(ActionEvent.Bent.class)
                .filter(bent -> playerId.equals(bent.playerId()) && bent.type() != null)
                .map(ActionEvent.Bent::type)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(BendingType.class)));
    }

    /** Whether {@code playerId} waterbent, earthbent, firebent and airbent. */
    public static boolean bentEveryWay(TurnHistory history, UUID playerId) {
        return bendingTypes(history, playerId).containsAll(EnumSet.allOf(BendingType.class));
    }

    /** Whether the permanent {@code permanentId} was exerted. */
    public static boolean exerted(TurnHistory history, UUID permanentId) {
        return permanentId != null && history.events(ActionEvent.Exerted.class)
                .anyMatch(exerted -> permanentId.equals(exerted.creatureId()));
    }

    /** Whether {@code playerId} flipped a coin. */
    public static boolean flippedCoins(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.CoinsFlipped.class)
                .anyMatch(flipped -> playerId.equals(flipped.playerId()));
    }

    /** Whether the permanent {@code permanentId} fought. */
    public static boolean fought(TurnHistory history, UUID permanentId) {
        return permanentId != null && history.events(ActionEvent.Fought.class)
                .anyMatch(fought -> permanentId.equals(fought.creature().getId()));
    }

    /** Whether a permanent {@code playerId} controlled explored. */
    public static boolean controlledPermanentThatExplored(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.Explored.class)
                .anyMatch(explored -> playerId.equals(explored.controllerId()));
    }

    /** Whether {@code playerId} ventured into the dungeon. */
    public static boolean ventured(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.Ventured.class)
                .anyMatch(ventured -> playerId.equals(ventured.playerId()));
    }

    /** How many spells and abilities caused a guess or a pile grouping, each counted once. */
    public static int pileGroupingOrGuessCount(TurnHistory history) {
        return (int) history.events(ActionEvent.PileGroupingOrGuessCaused.class).count();
    }
}
