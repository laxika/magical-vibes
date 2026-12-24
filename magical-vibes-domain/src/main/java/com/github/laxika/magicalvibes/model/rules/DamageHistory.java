package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.SaturatingMath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The damage a {@link TurnHistory} records: every {@link DamageRecord}, one for each source and recipient of damage
 * dealt, oldest first. Questions are a filter over the records ({@link #sum}, {@link #any}, the matchers below);
 * a source's and a recipient's characteristics and controller are read as the damage was dealt, so a source that has
 * left the battlefield, changed controller or lost a type since still dealt the damage it dealt.
 *
 * <p>A permanent that leaves the battlefield is a new object (CR 400.7): {@link #creatureCardsDamaged} keeps a damaged
 * creature only while the permanent dealt the damage is still on the battlefield, and
 * {@link #damagedCreatureDeaths} pairs each damaged creature with its death, if it died before it left otherwise.
 *
 * <p>The records are folded once for each drained history ({@link TurnHistory#fold}), so the layered pass and the
 * target checks that ask for each permanent read a kept list.
 */
public final class DamageHistory {

    /** The damage records, oldest first. */
    private static final TurnHistory.Fold<List<DamageRecord>> RECORDS = new TurnHistory.Fold<>() {
        @Override
        public List<DamageRecord> empty() {
            return new ArrayList<>();
        }

        @Override
        public List<DamageRecord> copy(List<DamageRecord> answer) {
            return new ArrayList<>(answer);
        }

        @Override
        public void add(List<DamageRecord> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof DamageRecord damage) {
                answer.add(damage);
            }
        }
    };

    private DamageHistory() {
    }

    /**
     * Whether the permanent {@code sourceId} dealt damage to the permanent {@code creatureId} while that was a creature:
     * "a creature dealt damage by this creature this turn".
     */
    public static boolean creatureDamagedByPermanent(TurnHistory history, UUID creatureId, UUID sourceId) {
        return any(history, toPermanent(creatureId).and(toCreature()).and(byPermanent()).and(by(sourceId)));
    }

    /** The damage records, oldest first. The list is shared: never change it. */
    public static List<DamageRecord> records(TurnHistory history) {
        return Collections.unmodifiableList(history.fold(RECORDS));
    }

    /** The damage records matching {@code filter}, oldest first. */
    public static Stream<DamageRecord> damage(TurnHistory history, Predicate<DamageRecord> filter) {
        return history.fold(RECORDS).stream().filter(filter);
    }

    /**
     * The damage the spell cast as {@code castId} ({@link CastHistory#castsById}) dealt. A damage record names a spell by
     * its card, and a card is one spell at a time, so its damage belongs to the card's latest cast before it. A copy of
     * a spell wasn't cast (CR 707.10) and shares its original's card id, so its damage isn't counted.
     */
    public static int dealtByCastSpell(TurnHistory history, UUID castId) {
        if (castId == null) {
            return 0;
        }
        Map<UUID, Integer> castsOfCard = new HashMap<>();
        int[] total = {0};
        history.events().forEach(event -> {
            if (event instanceof SpellEvent.Cast cast) {
                castsOfCard.merge(cast.spellCard().getId(), 1, Integer::sum);
            } else if (event instanceof DamageRecord damage && damage.source().permanentId() == null
                    && damage.source().spell() && !damage.source().spellCopy()
                    && castId.equals(CastHistory.castId(damage.source().id(),
                    castsOfCard.getOrDefault(damage.source().id(), 0)))) {
                total[0] = SaturatingMath.add(total[0], damage.amount());
            }
        });
        return total[0];
    }

    /** The total damage of the records matching {@code filter}. */
    public static int sum(TurnHistory history, Predicate<DamageRecord> filter) {
        int total = 0;
        for (DamageRecord damage : history.fold(RECORDS)) {
            if (filter.test(damage)) {
                total = SaturatingMath.add(total, damage.amount());
            }
        }
        return total;
    }

    /** The total excess damage (CR 120.10) of the records matching {@code filter}. */
    public static int excess(TurnHistory history, Predicate<DamageRecord> filter) {
        return damage(history, filter).mapToInt(DamageRecord::excess).reduce(0, SaturatingMath::add);
    }

    /** Whether any damage matching {@code filter} was dealt. */
    public static boolean any(TurnHistory history, Predicate<DamageRecord> filter) {
        for (DamageRecord damage : history.fold(RECORDS)) {
            if (filter.test(damage)) {
                return true;
            }
        }
        return false;
    }

    /**
     * How many records there are: a mark to read the damage dealt after it with {@link #since}, for "the damage dealt
     * this way".
     */
    public static int mark(TurnHistory history) {
        return history.fold(RECORDS).size();
    }

    /** The records added after {@code mark} was taken ({@link #mark}), oldest first. */
    public static List<DamageRecord> since(TurnHistory history, int mark) {
        List<DamageRecord> records = history.fold(RECORDS);
        return mark >= records.size() ? List.of() : List.copyOf(records.subList(Math.max(0, mark), records.size()));
    }

    /**
     * The controller of the last red instant or sorcery spell that dealt damage to {@code playerId}, as it dealt it,
     * or {@code null} when none did.
     */
    public static UUID lastRedSpellControllerThatDealtDamageTo(TurnHistory history, UUID playerId) {
        UUID controllerId = null;
        for (DamageRecord damage : history.fold(RECORDS)) {
            if (damage.toPlayer(playerId) && damage.source().spell()
                    && damage.source().colors().contains(CardColor.RED)) {
                controllerId = damage.source().controllerId();
            }
        }
        return controllerId;
    }

    /** The players dealt damage matching {@code filter}, in the order they were first dealt it. */
    public static Set<UUID> playersDealtDamage(TurnHistory history, Predicate<DamageRecord> filter) {
        return damage(history, filter.and(toAnyPlayer())).map(damage -> damage.recipient().playerId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The sources of the damage matching {@code filter}, in the order they first dealt it; unknown sources left out. */
    public static Set<UUID> sources(TurnHistory history, Predicate<DamageRecord> filter) {
        return damage(history, filter).map(damage -> damage.source().id()).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The names of the sources of the damage matching {@code filter} that had one. */
    public static Set<String> sourceNames(TurnHistory history, Predicate<DamageRecord> filter) {
        return damage(history, filter).map(damage -> damage.source().name()).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The controllers of the sources of the damage matching {@code filter}. */
    public static Set<UUID> sourceControllers(TurnHistory history, Predicate<DamageRecord> filter) {
        return damage(history, filter).map(damage -> damage.source().controllerId()).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * The greatest damage one source dealt one player or permanent, each source's damage to a recipient added up, of
     * the damage matching {@code filter}.
     */
    public static int greatestDamageBySourceToOneRecipient(TurnHistory history, Predicate<DamageRecord> filter) {
        Map<List<UUID>, Integer> totals = new HashMap<>();
        damage(history, filter).filter(damage -> damage.source().id() != null).forEach(damage -> {
            UUID recipient = damage.recipient().isPlayer() ? damage.recipient().playerId()
                    : damage.recipient().permanentId();
            totals.merge(List.of(damage.source().id(), recipient), damage.amount(), SaturatingMath::add);
        });
        return totals.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    /** The damage each permanent was dealt, by permanent. */
    public static Map<UUID, Integer> damageToPermanents(TurnHistory history) {
        Map<UUID, Integer> totals = new LinkedHashMap<>();
        damage(history, toAnyPermanent()).forEach(damage ->
                totals.merge(damage.recipient().permanentId(), damage.amount(), SaturatingMath::add));
        return totals;
    }

    /** The permanents dealt the damage in {@code records}, as creatures, in the order they were first dealt it. */
    public static Set<UUID> creaturesDealtDamage(List<DamageRecord> records) {
        return records.stream().filter(damage -> damage.recipient().creature())
                .map(damage -> damage.recipient().permanentId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The permanents dealt the damage in {@code records}, in the order they were first dealt it. */
    public static Set<UUID> permanentsDealtDamage(List<DamageRecord> records) {
        return records.stream().filter(toAnyPermanent()).map(damage -> damage.recipient().permanentId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * The cards of the creatures dealt damage matching {@code filter} that are still the permanents dealt it: a
     * creature that has left the battlefield since is a new object (CR 400.7).
     */
    public static Set<UUID> creatureCardsDamaged(TurnHistory history, Predicate<DamageRecord> filter) {
        Map<UUID, Set<UUID>> damaged = new LinkedHashMap<>();
        for (TurnHistory.Entry entry : history) {
            if (entry.event() instanceof DamageRecord damage) {
                if (damage.recipient().creature() && filter.test(damage)) {
                    damaged.computeIfAbsent(damage.recipient().permanentId(), ignored -> new LinkedHashSet<>())
                            .add(damage.recipient().cardId());
                }
            } else if (entry.event() instanceof ZoneChangeEvent move && move.leftBattlefield()) {
                damaged.remove(departedPermanentId(move));
            }
        }
        Set<UUID> cardIds = new LinkedHashSet<>();
        damaged.values().forEach(cardIds::addAll);
        return cardIds;
    }

    /**
     * The deaths of creatures dealt damage matching {@code filter}: each departure that put into a graveyard a
     * creature that was still the permanent dealt that damage, oldest first.
     */
    public static List<ZoneChangeEvent> damagedCreatureDeaths(TurnHistory history, Predicate<DamageRecord> filter) {
        Set<UUID> damaged = new LinkedHashSet<>();
        List<ZoneChangeEvent> deaths = new ArrayList<>();
        for (TurnHistory.Entry entry : history) {
            if (entry.event() instanceof DamageRecord damage) {
                if (damage.recipient().creature() && filter.test(damage)) {
                    damaged.add(damage.recipient().permanentId());
                }
            } else if (entry.event() instanceof ZoneChangeEvent move && move.leftBattlefield()
                    && damaged.remove(departedPermanentId(move)) && move.died()) {
                deaths.add(move);
            }
        }
        return deaths;
    }

    /**
     * The ids of the cards the deaths of creatures dealt damage matching {@code filter} put into a graveyard that are
     * still there: a card that has left the graveyard since is a new object (CR 400.7).
     */
    public static Set<UUID> damagedCreatureCardsInGraveyard(TurnHistory history, Predicate<DamageRecord> filter) {
        Set<UUID> inGraveyard = DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(history);
        Set<UUID> cardIds = new LinkedHashSet<>();
        for (ZoneChangeEvent death : damagedCreatureDeaths(history, filter)) {
            for (var card : DepartureHistory.cardsMoved(death)) {
                if (inGraveyard.contains(card.getId())) {
                    cardIds.add(card.getId());
                }
            }
        }
        return cardIds;
    }

    /** Matches damage dealt to any player. */
    public static Predicate<DamageRecord> toAnyPlayer() {
        return damage -> damage.recipient().isPlayer();
    }

    /** Matches damage dealt to {@code playerId}. */
    public static Predicate<DamageRecord> toPlayer(UUID playerId) {
        return damage -> damage.toPlayer(playerId);
    }

    /** Matches damage dealt to a player other than {@code playerId}: an opponent of theirs. */
    public static Predicate<DamageRecord> toPlayerOtherThan(UUID playerId) {
        return damage -> damage.recipient().isPlayer() && !damage.recipient().playerId().equals(playerId);
    }

    /** Matches damage dealt to any permanent. */
    public static Predicate<DamageRecord> toAnyPermanent() {
        return damage -> damage.recipient().permanentId() != null;
    }

    /** Matches damage dealt to the permanent {@code permanentId}. */
    public static Predicate<DamageRecord> toPermanent(UUID permanentId) {
        return damage -> damage.toPermanent(permanentId);
    }

    /** Matches damage dealt to a permanent that was a creature as it was dealt it. */
    public static Predicate<DamageRecord> toCreature() {
        return damage -> damage.recipient().creature();
    }

    /** Matches damage the source {@code sourceId} dealt. */
    public static Predicate<DamageRecord> by(UUID sourceId) {
        return damage -> damage.dealtBy(sourceId);
    }

    /** Matches damage dealt by a source {@code controllerId} controlled as it dealt it. */
    public static Predicate<DamageRecord> byController(UUID controllerId) {
        return damage -> controllerId != null && controllerId.equals(damage.source().controllerId());
    }

    /** Matches damage a permanent dealt. */
    public static Predicate<DamageRecord> byPermanent() {
        return damage -> damage.source().permanentId() != null;
    }

    /** Matches damage dealt by a source that was a creature as it dealt it. */
    public static Predicate<DamageRecord> byCreature() {
        return damage -> damage.source().creature();
    }

    /** Matches damage dealt by a source with {@code subtype} as it dealt it (a changeling has every creature type). */
    public static Predicate<DamageRecord> bySubtype(CardSubtype subtype) {
        return damage -> damage.source().card() != null && damage.source().card().getSubtypes().contains(subtype);
    }

    /** Matches damage dealt by a source of {@code color} as it dealt it. */
    public static Predicate<DamageRecord> byColor(CardColor color) {
        return damage -> damage.source().colors().contains(color);
    }

    /** Matches combat damage. */
    public static Predicate<DamageRecord> combat() {
        return DamageRecord::combat;
    }

    /** Matches noncombat damage. */
    public static Predicate<DamageRecord> noncombat() {
        return damage -> !damage.combat();
    }

    /** Matches damage that was in part excess damage (CR 120.10). */
    public static Predicate<DamageRecord> excess() {
        return damage -> damage.excess() > 0;
    }

    private static UUID departedPermanentId(ZoneChangeEvent move) {
        return move.permanent() != null ? move.permanent().getId() : null;
    }
}
