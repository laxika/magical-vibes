package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.ManaSpendContext.Purpose;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The payments mana carrying a restriction may be spent on (CR 106.6), as a predicate over what a payment pays for
 * ({@link ManaPaidFor}). The engine's {@code ManaSpendRules} judges it against a payment it knows in full. A payment
 * that only says what kind it is is judged by {@link #acceptsEvery}: the mana may be spent on it only when the
 * predicate accepts every payment of that kind. A payment of kind {@link Purpose#OTHER} doesn't say what it pays for
 * and is judged as a spell, since nearly all of them are.
 */
public sealed interface ManaPaymentPredicate {

    /** Whether this accepts every payment of kind {@code purpose}, whatever it pays for. */
    boolean acceptsEvery(Purpose purpose);

    /** Whether this accepts no payment of kind {@code purpose}, whatever it pays for. */
    boolean acceptsNone(Purpose purpose);

    /**
     * Whether this accepts any payment of a cost of {@code shape}, whatever it pays for. The cost being paid knows
     * its shape, so the pool judges this part of the predicate; a predicate that isn't about the cost's shape
     * returns {@code false}.
     */
    default boolean acceptsCost(ManaSpendContext.CostShape shape) {
        return false;
    }

    /** {@code purpose}, with a payment that doesn't say what it pays for judged as a spell. */
    private static Purpose judged(Purpose purpose) {
        return purpose == Purpose.OTHER ? Purpose.SPELL : purpose;
    }

    /** Casting a spell matching {@code spell}, or any spell when it is {@code null}. */
    record Spells(CardPredicate spell) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return judged(purpose) == Purpose.SPELL && spell == null;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting a spell face down (CR 708.4). */
    record FaceDownSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting the paying player's commander. */
    record CommanderSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /**
     * Activating an ability of kind {@code kind} (any kind when {@code null}) whose source is a permanent matching
     * {@code source} (any source when {@code null}).
     */
    record Abilities(ManaPaidFor.AbilityKind kind, PermanentPredicate source) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.ABILITY && kind == null && source == null;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.ABILITY;
        }
    }

    /**
     * Activating any ability of a creature source (CR 109.2): a creature on the battlefield, or a creature card
     * anywhere else.
     */
    record CreatureSourceAbilities() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.ABILITY;
        }
    }

    /**
     * Activating an ability of a source matching a description that names a "source" (CR 109.2): a permanent on the
     * battlefield matching {@code permanent}, or a card in any other zone matching {@code card}.
     */
    record SourceAbilities(PermanentPredicate permanent, CardPredicate card) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.ABILITY;
        }
    }

    /** Taking a special action (CR 116.2). */
    record SpecialActions() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.SPECIAL_ACTION;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.SPECIAL_ACTION;
        }
    }

    /**
     * Turning a face-down permanent face up (CR 116.2b) by paying one of {@code costs} (any cost when {@code null}),
     * when the permanent matches {@code permanent} (any permanent when {@code null}).
     */
    record TurnFaceUp(Set<ManaPaidFor.FaceUpCost> costs, PermanentPredicate permanent)
            implements ManaPaymentPredicate {
        public TurnFaceUp {
            costs = costs == null ? null : Set.copyOf(costs);
        }

        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.SPECIAL_ACTION;
        }
    }

    /** Unlocking a Room's door (CR 709.5e). */
    record UnlockDoors() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.SPECIAL_ACTION;
        }
    }

    /** Paying a cost while a spell or ability resolves. */
    record ResolutionCosts() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return purpose == Purpose.RESOLUTION_COST;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.RESOLUTION_COST;
        }
    }

    /** Any payment at all: the mana's restriction is on which symbols it pays, not on what it pays for. */
    record AllPayments() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return true;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsCost(ManaSpendContext.CostShape shape) {
            return true;
        }
    }

    /** Casting a kicked spell (CR 702.33d). */
    record KickedSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /**
     * Paying a cost that contains {X}, of any kind: a spell's total cost, an activated ability's cost, a special
     * action's cost or a cost paid while a spell or ability resolves (Rosheen Meanderer's rulings).
     */
    record CostsWithX() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsCost(ManaSpendContext.CostShape shape) {
            return shape.hasX();
        }
    }

    /** Paying a cumulative upkeep cost (CR 702.24a), which its trigger asks for as it resolves. */
    record CumulativeUpkeepCosts() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose == Purpose.SPELL || purpose == Purpose.ABILITY || purpose == Purpose.SPECIAL_ACTION;
        }

        @Override
        public boolean acceptsCost(ManaSpendContext.CostShape shape) {
            return shape.cumulativeUpkeep();
        }
    }

    /**
     * Casting a spell from {@code zone}; when {@code yours}, from that zone of the paying player, which for a hand,
     * library or graveyard means a card the player owns (CR 400.3).
     */
    record SpellsCastFrom(Zone zone, boolean yours) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting a spell with flashback (CR 702.34a), whether or not it is cast by paying its flashback cost. */
    record FlashbackSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting a spell by paying its disturb cost (CR 702.146a). */
    record DisturbSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting a spell that has foretell (CR 702.143a), from any zone. */
    record ForetellSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Foretelling a card from hand, a special action (CR 116.2h). */
    record Foretelling() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return purpose != Purpose.SPECIAL_ACTION;
        }
    }

    /** Casting a spell the paying player owns. */
    record OwnedSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting a spell whose card began the game in the paying player's deck. */
    record StartingDeckSpells() implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /** Casting the card whose id is {@code cardId}. */
    record CardSpell(UUID cardId) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return false;
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return judged(purpose) != Purpose.SPELL;
        }
    }

    /**
     * Any payment every one of {@code options} accepts. Its cost's shape shows that only when it does so for every
     * option.
     */
    record AllOf(List<ManaPaymentPredicate> options) implements ManaPaymentPredicate {
        public AllOf {
            options = List.copyOf(options);
        }

        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return options.stream().allMatch(option -> option.acceptsEvery(purpose));
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return options.stream().anyMatch(option -> option.acceptsNone(purpose));
        }

        @Override
        public boolean acceptsCost(ManaSpendContext.CostShape shape) {
            return options.stream().allMatch(option -> option.acceptsCost(shape));
        }
    }

    /** Any payment one of {@code options} accepts. */
    record AnyOf(List<ManaPaymentPredicate> options) implements ManaPaymentPredicate {
        public AnyOf {
            options = List.copyOf(options);
        }

        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return options.stream().anyMatch(option -> option.acceptsEvery(purpose));
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return options.stream().allMatch(option -> option.acceptsNone(purpose));
        }

        @Override
        public boolean acceptsCost(ManaSpendContext.CostShape shape) {
            return options.stream().anyMatch(option -> option.acceptsCost(shape));
        }
    }

    /**
     * Any payment {@code negated} doesn't accept. A cost's shape alone never shows that {@code negated} rejects a
     * payment, so {@link #acceptsCost} stays {@code false}.
     */
    record Not(ManaPaymentPredicate negated) implements ManaPaymentPredicate {
        @Override
        public boolean acceptsEvery(Purpose purpose) {
            return negated.acceptsNone(purpose);
        }

        @Override
        public boolean acceptsNone(Purpose purpose) {
            return negated.acceptsEvery(purpose);
        }
    }
}
