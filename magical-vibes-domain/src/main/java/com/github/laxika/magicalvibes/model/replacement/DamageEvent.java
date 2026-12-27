package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Damage about to be dealt while replacement and prevention effects modify it (CR 120.4b). The
 * damaged player, or the damaged permanent's controller, orders the effects (CR 616.1); a
 * redirection changes the recipient and with it the chooser (CR 616.2).
 *
 * <p>Combat damage is one event per recipient carrying a {@link DamagePortion} per source, since
 * all combat damage of a step is dealt simultaneously (CR 510.2); {@link #amount()} is then the
 * portions' sum. Other damage has a single source, the stack entry, and no portions, unless several
 * sources deal it to the recipient at once ({@link #together}).
 *
 * @param entry                   the stack entry dealing the damage; for combat damage, the first
 *                                portion's source as a combat-damage entry, and for other damage of
 *                                several sources the first portion's entry
 * @param recipientPlayerId       the player the damage would be dealt to, or for a permanent its
 *                                controller when the event began
 * @param recipientPermanentId    the permanent the damage would be dealt to; {@code null} for a player
 * @param explicitSource          the permanent dealing the damage when it isn't the entry's source
 *                                (a fight or a bite), otherwise {@code null}; only damage to a
 *                                permanent has one (see {@link #dealtThrough})
 * @param amount                  the damage still to be dealt
 * @param unpreventable           the damage can't be prevented, whatever the board says later
 * @param cantBeRedirected        the damage can't be redirected
 * @param journalSlot             the slot of the resolving effect's {@code DamageJournal} this
 *                                event fills, or -1
 * @param combat                  the event is combat damage
 * @param portions                the per-source parts of combat damage and of several sources' other
 *                                damage; empty otherwise
 * @param redirected              combat damage a redirection effect sent here from another
 *                                recipient (CR 614.9); still combat damage of the same step
 * @param unpreventablePart       how much of the amount can't be prevented when the event presents several sources'
 *                                damage as one without portions; 0 otherwise
 * @param undivided               damage an effect prevents or redirects out of several sources' while its division among
 *                                them is still to be chosen, still part of the amount; {@code null} otherwise
 */
public record DamageEvent(StackEntry entry, UUID recipientPlayerId, UUID recipientPermanentId,
                          Permanent explicitSource, int amount, boolean unpreventable, boolean cantBeRedirected,
                          int journalSlot, Set<String> appliedKeys,
                          boolean combat, List<DamagePortion> portions, boolean redirected,
                          int unpreventablePart, UndividedDamage undivided)
        implements ReplacementEvent {

    public DamageEvent {
        appliedKeys = Set.copyOf(appliedKeys);
        portions = List.copyOf(portions);
        if (!portions.isEmpty()) {
            amount = portions.stream().mapToInt(DamagePortion::amount).sum();
        }
    }

    /** Damage to a player. */
    public static DamageEvent toPlayer(StackEntry entry, UUID playerId, int amount, boolean unpreventable) {
        return new DamageEvent(entry, playerId, null, null, amount, unpreventable, false,
                -1, Set.of(), false, List.of(), false, 0, null);
    }

    /** Damage to a permanent controlled by {@code controllerId}. */
    public static DamageEvent toPermanent(StackEntry entry, UUID controllerId, UUID permanentId,
                                          Permanent explicitSource, int amount, boolean unpreventable,
                                          boolean cantBeRedirected) {
        return new DamageEvent(entry, controllerId, permanentId, explicitSource, amount, unpreventable,
                cantBeRedirected, -1, Set.of(), false, List.of(), false, 0, null);
    }

    /** The combat damage one recipient is dealt in a damage step, a portion for each source. */
    public static DamageEvent combat(UUID chooserId, UUID recipientPermanentId, boolean unpreventable,
                                     boolean cantBeRedirected, List<DamagePortion> portions) {
        return new DamageEvent(portions.getFirst().own().entry, chooserId, recipientPermanentId, null, 0,
                unpreventable, cantBeRedirected, -1, Set.of(), true, portions, false, 0, null);
    }

    /** The combat damage {@code entry}'s source permanent deals, for a portion of an event that has the rest. */
    static DamageEvent combatBy(StackEntry entry) {
        return new DamageEvent(entry, null, null, null, 0, false, false, -1, Set.of(), true, List.of(), false, 0, null);
    }

    /** This combat damage with {@code more}, other combat damage the same recipient is dealt at once (CR 510.2). */
    public DamageEvent joinedWith(DamageEvent more) {
        List<DamagePortion> joined = new ArrayList<>(portions);
        for (DamagePortion portion : more.portions) {
            int same = -1;
            for (int i = 0; i < joined.size() && same < 0; i++) {
                if (joined.get(i).sourceId().equals(portion.sourceId())) same = i;
            }
            if (same < 0) {
                joined.add(portion);
            } else {
                joined.set(same, portion.withAmount(joined.get(same).amount() + portion.amount()));
            }
        }
        return with(0, joined, recipientPlayerId, recipientPermanentId, appliedKeys);
    }

    /**
     * The noncombat damage of {@code events}, each another source's damage to the same recipient dealt at the same
     * time, as one event with a portion for each: a prevention of "that damage" applies to all of it once (CR 615.13).
     *
     * @param appliedKeys the effects that already applied to the damage (CR 614.5)
     */
    public static DamageEvent together(List<DamageEvent> events, Set<String> appliedKeys) {
        DamageEvent first = events.getFirst();
        return new DamageEvent(first.entry, first.recipientPlayerId, first.recipientPermanentId, null, 0,
                events.stream().allMatch(DamageEvent::unpreventable), first.cantBeRedirected, -1, appliedKeys, false,
                events.stream().map(DamagePortion::of).toList(), false, 0, null);
    }

    /**
     * {@code amount} of this damage as damage from {@code portion}'s source alone, the way it would deal it
     * by itself, with the effects that already applied to that source's part applied. Combat damage keeps naming the
     * source in the keys of those effects: redirected, it becomes one source's portion of another recipient's event.
     */
    public DamageEvent dealtBy(DamagePortion portion, int newAmount, boolean cantBePrevented,
                               int newUnpreventablePart) {
        DamageEvent own = portion.own();
        String suffix = "@" + portion.sourceId();
        Set<String> keys = new HashSet<>();
        for (String key : appliedKeys) {
            keys.add(!combat && key.endsWith(suffix) ? key.substring(0, key.length() - suffix.length()) : key);
        }
        return new DamageEvent(own.entry, recipientPlayerId, recipientPermanentId, own.explicitSource, newAmount,
                cantBePrevented, cantBeRedirected, journalSlot, keys, combat, List.of(), redirected,
                newUnpreventablePart, null);
    }

    /** Each source's part of this damage as damage of its own; this event alone when it has one source. */
    public List<DamageEvent> bySource() {
        return !hasPortions() ? List.of(this) : portions.stream()
                .map(portion -> dealtBy(portion, portion.amount(), portion.unpreventable() || unpreventable, 0))
                .toList();
    }

    /** The object dealing the damage: its permanent, or the card of a source without one. */
    public UUID sourceId() {
        if (explicitSource != null) {
            return explicitSource.getId();
        }
        return entry.getSourcePermanentId() != null ? entry.getSourcePermanentId()
                : entry.getEffectiveDamageSourceCard().getId();
    }

    public boolean toPermanent() {
        return recipientPermanentId != null;
    }

    /** Combat damage, or other damage of several sources, so effects act per source or on the whole. */
    public boolean hasPortions() {
        return !portions.isEmpty();
    }

    @Override
    public UUID chooserId() {
        return recipientPlayerId;
    }

    /**
     * This event with {@code newAmount} damage left. Damage with portions spreads the change over
     * them: a multiple scales every portion, anything less is taken from the portions in order.
     */
    public DamageEvent withAmount(int newAmount) {
        int target = Math.max(0, newAmount);
        if (!hasPortions()) {
            return with(target, portions, recipientPlayerId, recipientPermanentId, appliedKeys);
        }
        return with(target, spread(portions, target, false), recipientPlayerId, recipientPermanentId, appliedKeys);
    }

    /** The damage that can still be prevented: everything unless a portion's source can't be. */
    public int preventableAmount() {
        if (!hasPortions()) {
            return unpreventable ? 0 : Math.max(0, amount - unpreventablePart);
        }
        return portions.stream().filter(portion -> !portion.unpreventable()).mapToInt(DamagePortion::amount).sum();
    }

    /** This event after a prevention left {@code remaining} of its preventable damage. */
    public DamageEvent withPreventableAmount(int remaining) {
        if (!hasPortions()) {
            return withAmount(remaining);
        }
        return with(0, spread(portions, Math.max(0, remaining), true), recipientPlayerId, recipientPermanentId,
                appliedKeys);
    }

    /**
     * This event once a prevention effect asked about all of it prevented {@code prevented} of its preventable damage.
     * When that is only part of what several sources would deal, the affected player chooses which sources' damage it
     * is (CR 615.7), so it stays {@link #undivided()} until {@link #withTakenFromNext} took it off their portions.
     */
    public DamageEvent withPrevented(int prevented) {
        int preventable = preventableAmount();
        if (prevented <= 0) {
            return this;
        }
        return prevented >= preventable || !hasSeveralSources(false) ? withPreventableAmount(preventable - prevented)
                : withUndivided(new UndividedDamage(prevented, nextPortion(0, false), null, List.of()));
    }

    /**
     * This damage of several sources with {@code redirected} of it, less than all, to be dealt to {@code destinationId}
     * instead once the affected player chose which sources' damage that is.
     */
    public DamageEvent withRedirectionToDivide(int redirected, UUID destinationId) {
        return withUndivided(new UndividedDamage(redirected, nextPortion(0, true), destinationId, List.of()));
    }

    /** Whether at least two sources deal some of it, counting damage that can't be prevented or not. */
    public boolean hasSeveralSources(boolean countUnpreventable) {
        int first = nextPortion(0, countUnpreventable);
        return first >= 0 && nextPortion(first + 1, countUnpreventable) >= 0;
    }

    /** The first portion from {@code index} on that the {@link #undivided()} damage can be taken from, or -1. */
    public int nextUndividedPortion(int index) {
        return nextPortion(index, undivided.isRedirected());
    }

    private int nextPortion(int index, boolean countUnpreventable) {
        for (int i = index; i < portions.size(); i++) {
            if (portions.get(i).amount() > 0 && (countUnpreventable || !portions.get(i).unpreventable())) {
                return i;
            }
        }
        return -1;
    }

    /** This event with {@code amount} of the {@link #undivided()} damage taken off its next portion. */
    public DamageEvent withTakenFromNext(int amount) {
        int index = undivided.nextPortion();
        int left = undivided.amount() - amount;
        int next = left > 0 ? nextUndividedPortion(index + 1) : -1;
        return withPortionAmount(index, portions.get(index).amount() - amount).withUndivided(next < 0 ? null
                : new UndividedDamage(left, next, undivided.destinationId(), takenWithNext(amount)));
    }

    /** The {@link #undivided()} damage alone, once {@code lastAmount} is taken off the next portion. */
    public DamageEvent takenDamage(int lastAmount) {
        return with(0, takenWithNext(lastAmount), recipientPlayerId, recipientPermanentId, appliedKeys)
                .withUndivided(null);
    }

    private List<DamagePortion> takenWithNext(int amount) {
        List<DamagePortion> taken = new ArrayList<>(undivided.taken());
        if (amount > 0) {
            taken.add(portions.get(undivided.nextPortion()).withAmount(amount));
        }
        return taken;
    }

    private DamageEvent withUndivided(UndividedDamage newUndivided) {
        return new DamageEvent(entry, recipientPlayerId, recipientPermanentId, explicitSource, amount, unpreventable,
                cantBeRedirected, journalSlot, appliedKeys, combat, portions, redirected, unpreventablePart,
                newUndivided);
    }

    /** This event with portion {@code index} at {@code newAmount}. */
    public DamageEvent withPortionAmount(int index, int newAmount) {
        List<DamagePortion> updated = new ArrayList<>(portions);
        updated.set(index, updated.get(index).withAmount(newAmount));
        return with(0, updated, recipientPlayerId, recipientPermanentId, appliedKeys);
    }

    /** The same damage dealt to another player instead (CR 614.9). */
    public DamageEvent withRecipient(UUID newRecipientPlayerId) {
        return with(amount, portions, newRecipientPlayerId, null, appliedKeys);
    }

    /**
     * {@code redirectedAmount} of this noncombat damage dealt to another player or permanent instead
     * (CR 614.9), as an event of its own for the new recipient's effects. It keeps the source and
     * whether the damage can be prevented or redirected; an effect that already applied stays spent
     * (CR 614.5) when {@code stillSpent} accepts its key.
     *
     * @param controllerId the new recipient player, or the new recipient permanent's controller
     * @param permanentId  the new recipient permanent, or {@code null} for a player
     */
    public DamageEvent redirectedTo(UUID controllerId, UUID permanentId, int redirectedAmount,
                                    Predicate<String> stillSpent) {
        Set<String> keys = new HashSet<>();
        for (String key : appliedKeys) {
            if (stillSpent.test(key)) {
                keys.add(key);
            }
        }
        return new DamageEvent(entry, controllerId, permanentId, explicitSource, Math.max(0, redirectedAmount),
                unpreventable, cantBeRedirected, -1, keys, false, List.of(), false, 0, null);
    }

    /**
     * This damage as dealt through {@code dealerEntry}, the entry its {@link #explicitSource()} deals its own damage
     * through, with no explicit source left: a player event names its source only by its entry, so a fought or bitten
     * permanent's damage redirected to a player keeps that permanent as its source (CR 120.1, 120.3).
     */
    public DamageEvent dealtThrough(StackEntry dealerEntry) {
        return new DamageEvent(dealerEntry, recipientPlayerId, recipientPermanentId, null, amount, unpreventable,
                cantBeRedirected, journalSlot, appliedKeys, combat, portions, redirected, unpreventablePart, undivided);
    }

    /** This damage, to a permanent, with {@code source} as the permanent that deals it. */
    public DamageEvent dealtByPermanent(Permanent source) {
        return new DamageEvent(entry, recipientPlayerId, recipientPermanentId, source, amount, unpreventable,
                cantBeRedirected, journalSlot, appliedKeys, combat, portions, redirected, unpreventablePart, undivided);
    }

    /**
     * This combat damage as damage a redirection effect sent to its recipient from another one
     * (CR 614.9), with the effects {@code spentKeys} names already applied to it (CR 614.5).
     */
    public DamageEvent asRedirectedCombat(Set<String> spentKeys) {
        return new DamageEvent(entry, recipientPlayerId, recipientPermanentId, explicitSource, amount, unpreventable,
                cantBeRedirected, journalSlot, spentKeys, combat, portions, true, unpreventablePart, undivided);
    }

    public DamageEvent withJournalSlot(int slot) {
        return new DamageEvent(entry, recipientPlayerId, recipientPermanentId, explicitSource, amount, unpreventable,
                cantBeRedirected, slot, appliedKeys, combat, portions, redirected, unpreventablePart, undivided);
    }

    @Override
    public DamageEvent withApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.add(key);
        return with(amount, portions, recipientPlayerId, recipientPermanentId, keys);
    }

    @Override
    public DamageEvent withoutAppliedKeys() {
        return with(amount, portions, recipientPlayerId, recipientPermanentId, Set.of());
    }

    private DamageEvent with(int newAmount, List<DamagePortion> newPortions, UUID playerId, UUID permanentId,
                             Set<String> keys) {
        return new DamageEvent(entry, playerId, permanentId, explicitSource, newAmount, unpreventable,
                cantBeRedirected, journalSlot, keys, combat, newPortions, redirected, unpreventablePart, undivided);
    }

    /**
     * Spreads a new total over {@code portions}. Raising it by a whole multiple scales each portion;
     * any other increase goes to the first portion. Lowering it takes damage away from the portions
     * in order, skipping portions that can't be prevented when {@code preventableOnly}.
     */
    private static List<DamagePortion> spread(List<DamagePortion> portions, int target, boolean preventableOnly) {
        List<DamagePortion> updated = new ArrayList<>(portions);
        int total = portions.stream()
                .filter(portion -> !preventableOnly || !portion.unpreventable())
                .mapToInt(DamagePortion::amount).sum();
        if (target >= total) {
            if (total > 0 && target % total == 0) {
                int factor = target / total;
                for (int i = 0; i < updated.size(); i++) {
                    DamagePortion portion = updated.get(i);
                    if (!preventableOnly || !portion.unpreventable()) {
                        updated.set(i, portion.withAmount(portion.amount() * factor));
                    }
                }
            } else if (target > total) {
                for (int i = 0; i < updated.size(); i++) {
                    DamagePortion portion = updated.get(i);
                    if (!preventableOnly || !portion.unpreventable()) {
                        updated.set(i, portion.withAmount(portion.amount() + target - total));
                        break;
                    }
                }
            }
            return updated;
        }
        int toRemove = total - target;
        for (int i = 0; i < updated.size() && toRemove > 0; i++) {
            DamagePortion portion = updated.get(i);
            if (preventableOnly && portion.unpreventable()) {
                continue;
            }
            int removed = Math.min(portion.amount(), toRemove);
            updated.set(i, portion.withAmount(portion.amount() - removed));
            toRemove -= removed;
        }
        return updated;
    }
}
