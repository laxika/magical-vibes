package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * The spells a {@link TurnHistory} records being cast and the lands it records being played.
 *
 * <p>A spell is cast when it becomes cast (CR 601.2i, {@link SpellEvent.Cast}); a copy of a spell put onto the stack
 * isn't cast (CR 707.10) and isn't counted, while a copy an effect instructs a player to cast is (CR 707.12). A land is
 * played when a player plays it (CR 305.1, {@link SpellEvent.LandPlayed}), not when an effect puts it onto the
 * battlefield. "Play" covers both: a player who cast a spell or played a land from a zone played a card from it.
 *
 * <p>"From your hand" reads the caster's own hand: a spell cast or a land played from another player's hand (Sen
 * Triplets) wasn't cast or played from its player's hand, and was from somewhere other than it.
 *
 * <p>The counts the casting and land-play checks ask for are answered from {@link TurnHistory#fold}s.
 */
public final class CastHistory {

    /** The spells each player cast, oldest first, by caster. */
    private static final TurnHistory.Fold<Map<UUID, List<Card>>> SPELLS_BY_CASTER =
            cardsByPlayer(entry -> entry.event() instanceof SpellEvent.Cast cast
                    ? new PlayerCard(cast.castingPlayerId(), cast.spellCard()) : null);

    /** The lands each player played, oldest first, by player. */
    private static final TurnHistory.Fold<Map<UUID, List<Card>>> LANDS_BY_PLAYER =
            cardsByPlayer(entry -> entry.event() instanceof SpellEvent.LandPlayed land
                    ? new PlayerCard(land.playingPlayerId(), land.landCard()) : null);

    private CastHistory() {
    }

    private record PlayerCard(UUID playerId, Card card) {
    }

    private interface PlayerCardOf {
        PlayerCard of(TurnHistory.Entry entry);
    }

    private static TurnHistory.Fold<Map<UUID, List<Card>>> cardsByPlayer(PlayerCardOf reader) {
        return new TurnHistory.Fold<>() {
            @Override
            public Map<UUID, List<Card>> empty() {
                return new HashMap<>();
            }

            @Override
            public Map<UUID, List<Card>> copy(Map<UUID, List<Card>> answer) {
                Map<UUID, List<Card>> copy = new HashMap<>();
                answer.forEach((playerId, cards) -> copy.put(playerId, new ArrayList<>(cards)));
                return copy;
            }

            @Override
            public void add(Map<UUID, List<Card>> answer, TurnHistory.Entry entry) {
                PlayerCard read = reader.of(entry);
                if (read != null) {
                    answer.computeIfAbsent(read.playerId(), ignored -> new ArrayList<>()).add(read.card());
                }
            }
        };
    }

    /** The spells cast, oldest first. */
    public static Stream<SpellEvent.Cast> casts(TurnHistory history) {
        return history.events(SpellEvent.Cast.class);
    }

    /** The spells {@code playerId} cast, oldest first. */
    public static Stream<SpellEvent.Cast> castsBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return Stream.empty();
        }
        return casts(history).filter(cast -> playerId.equals(cast.castingPlayerId()));
    }

    /** The cards of the spells {@code playerId} cast, oldest first. */
    public static List<Card> spellsCastBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return List.of();
        }
        return List.copyOf(history.fold(SPELLS_BY_CASTER).getOrDefault(playerId, List.of()));
    }

    /** How many spells {@code playerId} cast. */
    public static int countCastBy(TurnHistory history, UUID playerId) {
        return playerId == null ? 0 : history.fold(SPELLS_BY_CASTER).getOrDefault(playerId, List.of()).size();
    }

    /** How many spells were cast, by every player. */
    public static int countCast(TurnHistory history) {
        return history.fold(SPELLS_BY_CASTER).values().stream().mapToInt(List::size).sum();
    }

    /** The cards of the spells {@code playerId} cast from their {@code zone} ({@link SpellEvent.Cast#wasCastFrom}). */
    public static List<Card> spellsCastFrom(TurnHistory history, UUID playerId, Zone zone) {
        if (zone == null) {
            return List.of();
        }
        return castsBy(history, playerId).filter(cast -> cast.wasCastFrom(zone)).map(SpellEvent.Cast::spellCard)
                .toList();
    }

    /** How many spells {@code playerId} cast from somewhere other than their own hand. */
    public static int countCastFromOutsideHand(TurnHistory history, UUID playerId) {
        return (int) castsBy(history, playerId).filter(CastHistory::castFromOutsideHand).count();
    }

    /** Whether the spell {@code cardId} was cast from a hand, its caster's or another player's. */
    public static boolean castFromAHand(TurnHistory history, UUID cardId) {
        return cardId != null && casts(history)
                .anyMatch(cast -> cast.castZone() == Zone.HAND && cast.spellCard().getId().equals(cardId));
    }

    /** The ids of the spells cast, by every player, oldest first; a card cast again is a new object and listed again. */
    public static List<UUID> castOrder(TurnHistory history) {
        return casts(history).map(cast -> cast.spellCard().getId()).toList();
    }

    /** The card of the spell cast most recently, by any player, or {@code null}. */
    public static Card mostRecentSpell(TurnHistory history) {
        return casts(history).reduce((earlier, later) -> later).map(SpellEvent.Cast::spellCard).orElse(null);
    }

    /** The cards of the lands {@code playerId} played, oldest first. */
    public static List<Card> landsPlayedBy(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return List.of();
        }
        return List.copyOf(history.fold(LANDS_BY_PLAYER).getOrDefault(playerId, List.of()));
    }

    /** How many lands {@code playerId} played. */
    public static int countLandsPlayedBy(TurnHistory history, UUID playerId) {
        return playerId == null ? 0 : history.fold(LANDS_BY_PLAYER).getOrDefault(playerId, List.of()).size();
    }

    /**
     * Whether {@code playerId} played a card from exile: cast a spell whose card left exile to be cast, or played a land
     * from exile. A copy cast from exile is no card.
     */
    public static boolean playedCardFromExile(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return false;
        }
        return history.events().anyMatch(event -> switch (event) {
            case SpellEvent.Cast cast -> playerId.equals(cast.castingPlayerId()) && cast.castZone() == Zone.EXILE
                    && !cast.spellCard().isToken();
            case SpellEvent.LandPlayed land -> playerId.equals(land.playingPlayerId()) && land.playZone() == Zone.EXILE;
            default -> false;
        });
    }

    /** Whether {@code playerId} played a land or cast a spell from somewhere other than their own hand. */
    public static boolean playedOrCastFromOutsideHand(TurnHistory history, UUID playerId) {
        if (playerId == null) {
            return false;
        }
        return history.events().anyMatch(event -> switch (event) {
            case SpellEvent.Cast cast -> playerId.equals(cast.castingPlayerId()) && castFromOutsideHand(cast);
            case SpellEvent.LandPlayed land -> playerId.equals(land.playingPlayerId()) && land.playZone() != null
                    && !land.wasPlayedFrom(Zone.HAND);
            default -> false;
        });
    }

    private static boolean castFromOutsideHand(SpellEvent.Cast cast) {
        return cast.castZone() != null && !cast.wasCastFrom(Zone.HAND);
    }
}
