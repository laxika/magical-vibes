package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A permanent became tapped or untapped, or was tapped for mana (CR 106.12): the events the tap, untap and
 * tapped-for-mana abilities trigger on (CR 603.2). Each is an occurrence of its own, emitted as the permanent's status
 * changes or as its mana ability is activated. The permanents an event names are the live objects, which the abilities
 * read as they trigger; a simulation copy of the event copies them.
 */
public sealed interface TapEvent extends RulesEvent {

    /**
     * {@code permanent} became tapped, by {@code tappingPlayerId} (or, when {@code tappedByResolvingController}, by the
     * controller of the spell or ability resolving as it happened).
     */
    record BecameTapped(Permanent permanent, UUID tappingPlayerId, boolean tappedByResolvingController)
            implements TapEvent {

        public BecameTapped {
            Objects.requireNonNull(permanent, "permanent");
        }

        @Override
        public BecameTapped deepCopy() {
            return new BecameTapped(new Permanent(permanent), tappingPlayerId, tappedByResolvingController);
        }
    }

    /** {@code permanent} became untapped. */
    record BecameUntapped(Permanent permanent) implements TapEvent {

        public BecameUntapped {
            Objects.requireNonNull(permanent, "permanent");
        }

        @Override
        public BecameUntapped deepCopy() {
            return new BecameUntapped(new Permanent(permanent));
        }
    }

    /** {@code controllerId} untapped {@code untappedCount} permanents during their untap step. */
    record UntappedDuringUntapStep(UUID controllerId, int untappedCount) implements TapEvent {

        @Override
        public UntappedDuringUntapStep deepCopy() {
            return this;
        }
    }

    /** {@code creature} was tapped to pay a teamwork cost. */
    record TappedForTeamwork(Permanent creature) implements TapEvent {

        @Override
        public TappedForTeamwork deepCopy() {
            return new TappedForTeamwork(new Permanent(creature));
        }
    }

    /**
     * The mana an activated mana ability produced, as the abilities that trigger on it read it: the {@code types} it
     * added to any player's pool. While {@code pending}, a choice the ability waits for still decides what it adds (its
     * color, its amount, or whether it adds any).
     */
    record ProducedMana(Set<ManaColor> types, boolean pending) {

        public ProducedMana {
            types = Set.copyOf(types);
        }

        /** The mana types added between the pools {@code before} and {@code after}, each by player. */
        public static ProducedMana between(Map<UUID, Map<ManaColor, Integer>> before,
                                           Map<UUID, Map<ManaColor, Integer>> after) {
            Set<ManaColor> added = EnumSet.noneOf(ManaColor.class);
            after.forEach((playerId, mana) -> mana.forEach((type, amount) -> {
                if (amount > before.getOrDefault(playerId, Map.of()).getOrDefault(type, 0)) {
                    added.add(type);
                }
            }));
            return new ProducedMana(added, false);
        }

        /** This mana, more of which a choice still decides. */
        public ProducedMana asPending() {
            return new ProducedMana(types, true);
        }

        /**
         * Whether the ability produced no mana. A "tapped for mana" ability triggers only when the mana ability resolves
         * and produces mana (CR 106.12a).
         */
        public boolean isNone() {
            return types.isEmpty() && !pending;
        }
    }

    /** A mana ability of a permanent was activated: the events its production of mana triggers abilities on. */
    sealed interface ManaProduced extends TapEvent {

        ProducedMana produced();
    }

    /** {@code permanent}, which {@code controllerId} controls, was tapped for mana: its own "whenever you tap this". */
    record SelfTappedForMana(Permanent permanent, UUID controllerId, ProducedMana produced) implements ManaProduced {

        @Override
        public SelfTappedForMana deepCopy() {
            return new SelfTappedForMana(new Permanent(permanent), controllerId, produced);
        }
    }

    /** {@code tappingPlayerId} tapped the land {@code landId} for mana. */
    record LandTappedForMana(UUID tappingPlayerId, UUID landId, ProducedMana produced) implements ManaProduced {

        @Override
        public LandTappedForMana deepCopy() {
            return this;
        }
    }

    /**
     * A mana ability of the land {@code landId} without {T} in its cost was activated by {@code playerId}. A land
     * tapped for mana is {@link LandTappedForMana}.
     */
    record LandManaAbilityAddedMana(UUID playerId, UUID landId, ProducedMana produced) implements ManaProduced {

        @Override
        public LandManaAbilityAddedMana deepCopy() {
            return this;
        }
    }

    /** {@code tappingPlayerId} tapped the creature {@code creatureId} for mana. */
    record CreatureTappedForMana(UUID tappingPlayerId, UUID creatureId, ProducedMana produced)
            implements ManaProduced {

        @Override
        public CreatureTappedForMana deepCopy() {
            return this;
        }
    }

    /**
     * {@code tappingPlayerId} tapped {@code permanent} for mana.
     *
     * @param anyPermanent whether this is the event "a player taps a permanent for mana" (every permanent) rather than
     *                     "you tap a nonland permanent for mana"
     */
    record PermanentTappedForMana(UUID tappingPlayerId, Permanent permanent, ProducedMana produced,
                                  boolean anyPermanent) implements ManaProduced {

        public PermanentTappedForMana {
            Objects.requireNonNull(permanent, "permanent");
        }

        @Override
        public PermanentTappedForMana deepCopy() {
            return new PermanentTappedForMana(tappingPlayerId, new Permanent(permanent), produced, anyPermanent);
        }
    }
}
