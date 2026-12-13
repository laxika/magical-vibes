package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * What a spell cast during a resolution for an alternative cost (miracle, madness, a suspend cost, life equal to its
 * mana value, "by paying {N} rather than its mana cost") pays, recorded as its cast begins and paid once its targets
 * are chosen (CR 601.2c, 601.2h). The cast already checked it could be paid.
 *
 * @param kind                  how its mana is paid
 * @param manaCost              the mana cost paid: the alternative cost for {@link Kind#POOL},
 *                              {@link Kind#POOL_WITH_GENERIC} and {@link Kind#CONVOKE}, the mana cost the spell is
 *                              charged as for {@link Kind#SPELL_COST}; unused for {@link Kind#FREE_CAST}
 * @param xValue                the announced X
 * @param genericCost           the generic mana added to {@code manaCost} for {@link Kind#POOL_WITH_GENERIC} (its cost
 *                              changes), or the generic mana paid rather than the mana cost for {@link Kind#FREE_CAST}
 * @param zone                  the zone the card is cast from, which its cost changes are judged for
 * @param convokeCreatureIds    the creatures tapped for convoke ({@link Kind#CONVOKE})
 * @param convokeContributions  the mana each of them pays, in order ({@link Kind#CONVOKE})
 * @param lifeCost              the life paid with it
 * @param lifeSource            what the life payment is logged as paying for
 */
public record AlternativeCostPayment(Kind kind, String manaCost, int xValue, int genericCost, Zone zone,
                                     List<UUID> convokeCreatureIds, List<ManaColor> convokeContributions,
                                     int lifeCost, String lifeSource) {

    /** How the mana of an {@link AlternativeCostPayment} is paid. */
    public enum Kind {
        /** From the pool as the mana cost alone ({@code ManaCost.pay}). */
        POOL,
        /** From the pool with its generic cost changes ({@code ManaCost.payWithAdditionalGenericCost}). */
        POOL_WITH_GENERIC,
        /** By tapping the convoke creatures and paying the rest from the pool. */
        CONVOKE,
        /** As a spell with {@code manaCost} as its mana cost, its cost changes applied. */
        SPELL_COST,
        /** As {@code genericCost} generic mana with the spell's cost increases, less its reductions (CR 118.9d). */
        FREE_CAST
    }

    public AlternativeCostPayment {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(zone, "zone");
        convokeCreatureIds = convokeCreatureIds == null ? List.of() : List.copyOf(convokeCreatureIds);
        convokeContributions = convokeContributions == null ? List.of() : List.copyOf(convokeContributions);
    }

    /** Mana alone, from the pool. */
    public static AlternativeCostPayment mana(Kind kind, String manaCost, int xValue, int genericCost, Zone zone) {
        return new AlternativeCostPayment(kind, manaCost, xValue, genericCost, zone, List.of(), List.of(), 0, null);
    }

    /** This payment with {@code lifeCost} life paid as well, logged as paying for {@code lifeSource}. */
    public AlternativeCostPayment withLife(int lifeCost, String lifeSource) {
        return new AlternativeCostPayment(kind, manaCost, xValue, genericCost, zone, convokeCreatureIds,
                convokeContributions, lifeCost, lifeSource);
    }
}
