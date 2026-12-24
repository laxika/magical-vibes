package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Zone;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * <p>What a spell was as it became cast, and how it was cast ({@link SpellEvent.AsCast}), is read from its cast event,
 * never from its card now: a card cast again this turn is a new object (CR 400.7), whose latest cast is the one asked
 * about by card id.
 *
 * <p>The counts the casting and land-play checks ask for, and the per-player casts and per-card latest casts the cost
 * modifiers and predicates ask for, are answered from {@link TurnHistory#fold}s.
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

    /** The spells each player cast, oldest first, by caster. */
    private static final TurnHistory.Fold<Map<UUID, List<SpellEvent.Cast>>> CASTS_BY_CASTER = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, List<SpellEvent.Cast>> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, List<SpellEvent.Cast>> copy(Map<UUID, List<SpellEvent.Cast>> answer) {
            Map<UUID, List<SpellEvent.Cast>> copy = new HashMap<>();
            answer.forEach((playerId, casts) -> copy.put(playerId, new ArrayList<>(casts)));
            return copy;
        }

        @Override
        public void add(Map<UUID, List<SpellEvent.Cast>> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof SpellEvent.Cast cast) {
                answer.computeIfAbsent(cast.castingPlayerId(), ignored -> new ArrayList<>()).add(cast);
            }
        }
    };

    /** The latest cast of each card, by card id. */
    private static final TurnHistory.Fold<Map<UUID, SpellEvent.Cast>> LATEST_CAST_BY_CARD = new TurnHistory.Fold<>() {
        @Override
        public Map<UUID, SpellEvent.Cast> empty() {
            return new HashMap<>();
        }

        @Override
        public Map<UUID, SpellEvent.Cast> copy(Map<UUID, SpellEvent.Cast> answer) {
            return new HashMap<>(answer);
        }

        @Override
        public void add(Map<UUID, SpellEvent.Cast> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof SpellEvent.Cast cast) {
                answer.put(cast.spellCard().getId(), cast);
            }
        }
    };

    /**
     * The players who, while they were the active player, cast a spell or put a nontoken permanent onto the battlefield.
     */
    private static final TurnHistory.Fold<Set<UUID>> ACTED_WHILE_ACTIVE = new TurnHistory.Fold<>() {
        @Override
        public Set<UUID> empty() {
            return new HashSet<>();
        }

        @Override
        public Set<UUID> copy(Set<UUID> answer) {
            return new HashSet<>(answer);
        }

        @Override
        public void add(Set<UUID> answer, TurnHistory.Entry entry) {
            UUID actingPlayerId = switch (entry.event()) {
                case SpellEvent.Cast cast -> cast.castingPlayerId();
                case ZoneChangeEvent entered when entered.enteredBattlefield() && entered.permanent() != null
                        && !entered.permanent().getCard().isToken() -> entered.permanent().getPutOntoBattlefieldBy() != null
                        ? entered.permanent().getPutOntoBattlefieldBy() : entered.controllerId();
                default -> null;
            };
            if (actingPlayerId != null && actingPlayerId.equals(entry.activePlayerId())) {
                answer.add(actingPlayerId);
            }
        }
    };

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
        return history.fold(CASTS_BY_CASTER).getOrDefault(playerId, List.of()).stream();
    }

    /**
     * The spells {@code playerId} cast, oldest first, by an id of each cast: a card cast again after it changed zones is
     * another spell (CR 400.7), so the card's id names only its first cast this turn, and every later one has an id of
     * its own, the same each time it is asked for.
     */
    public static Map<UUID, SpellEvent.Cast> castsById(TurnHistory history, UUID playerId) {
        Map<UUID, Integer> castsOfCard = new HashMap<>();
        Map<UUID, SpellEvent.Cast> casts = new LinkedHashMap<>();
        casts(history).forEach(cast -> {
            UUID cardId = cast.spellCard().getId();
            UUID castId = castId(cardId, castsOfCard.merge(cardId, 1, Integer::sum));
            if (cast.castingPlayerId().equals(playerId)) {
                casts.put(castId, cast);
            }
        });
        return casts;
    }

    /** The id {@link #castsById} gives the {@code number}th cast this turn of the card {@code cardId}. */
    static UUID castId(UUID cardId, int number) {
        return number <= 1 ? cardId
                : UUID.nameUUIDFromBytes((cardId + "/" + number).getBytes(StandardCharsets.UTF_8));
    }

    /** The latest cast of the card {@code cardId}, or {@code null} when it wasn't cast. */
    public static SpellEvent.Cast latestCastOf(TurnHistory history, UUID cardId) {
        return cardId == null ? null : history.fold(LATEST_CAST_BY_CARD).get(cardId);
    }

    /**
     * The colors the card {@code cardId}'s latest cast had as it became cast, or {@code null} when it wasn't cast or
     * they weren't recorded.
     */
    public static Set<CardColor> colorsWhenCast(TurnHistory history, UUID cardId) {
        SpellEvent.Cast cast = latestCastOf(history, cardId);
        return cast == null ? null : cast.asCast().colors();
    }

    /** Whether mana a Treasure produced was spent on the card {@code cardId}'s latest cast. */
    public static boolean castUsingTreasureMana(TurnHistory history, UUID cardId) {
        SpellEvent.Cast cast = latestCastOf(history, cardId);
        return cast != null && cast.asCast().treasureManaSpent();
    }

    /** Whether the card {@code cardId}'s latest cast had convoke from a "next spell has convoke" grant. */
    public static boolean castWithConvokeGrant(TurnHistory history, UUID cardId) {
        SpellEvent.Cast cast = latestCastOf(history, cardId);
        return cast != null && cast.asCast().convokeGranted();
    }

    /** The mana {@code playerId} spent to cast spells. */
    public static int manaSpentToCast(TurnHistory history, UUID playerId) {
        return castsBy(history, playerId).mapToInt(cast -> cast.asCast().manaSpent()).sum();
    }

    /** Whether {@code playerId} cast a spell that targeted a creature as it became cast. */
    public static boolean castTargetingCreature(TurnHistory history, UUID playerId) {
        return castsBy(history, playerId).anyMatch(cast -> cast.asCast().targetsCreature());
    }

    /** Whether a spell was cast for its warp cost (CR 702.185a), by any player. */
    public static boolean spellWarped(TurnHistory history) {
        return history.fold(CASTS_BY_CASTER).values().stream().flatMap(List::stream)
                .anyMatch(cast -> cast.asCast().warped());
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

    /** Whether one player cast {@code count} or more spells. */
    public static boolean anyPlayerCastAtLeast(TurnHistory history, int count) {
        return history.fold(SPELLS_BY_CASTER).values().stream().anyMatch(spells -> spells.size() >= count);
    }

    /**
     * Whether {@code playerId}, while they were the active player, cast a spell or put a nontoken permanent onto the
     * battlefield, whoever controlled it.
     */
    public static boolean castOrPutPermanentWhileActive(TurnHistory history, UUID playerId) {
        return history.fold(ACTED_WHILE_ACTIVE).contains(playerId);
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
