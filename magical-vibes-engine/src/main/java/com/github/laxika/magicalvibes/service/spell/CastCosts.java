package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Takes;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The one list of the costs a cast may name objects for, each under the {@link CostKey} a {@link CostPayment} names it
 * by: the cast path validates the payments of a cast against it before anything is paid, and the card view publishes
 * it for the client to echo the keys back. A cost group lists its costs here once its payments are keyed; until then
 * its objects travel under a {@code CostId} and are not listed.
 */
@Service
public class CastCosts {

    /**
     * One cost a cast may name objects for.
     *
     * @param key            the key a payment names it by
     * @param label          what the cost asks for, as a player reads it
     * @param cost           the card's cost record the payment pays: a spell's cost effect, a cost of an alternative
     *                       cost or a cast permission, a kicker or a buyback
     * @param permanents     how many permanents its payment may name
     * @param handCards      how many hand cards its payment may name
     * @param graveyardCards how many graveyard cards its payment may name
     */
    public record PayableCost(CostKey key, String label, Object cost, Takes permanents, Takes handCards,
                              Takes graveyardCards) {

        public PayableCost {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(permanents, "permanents");
            Objects.requireNonNull(handCards, "handCards");
            Objects.requireNonNull(graveyardCards, "graveyardCards");
        }
    }

    /**
     * The choices of a cast that decide which costs it has (CR 601.2b): the alternative cost and the cast permission
     * it names, each {@code null} when it names none, and whether it announces its kicker and its buyback.
     */
    public record CastChoices(String alternativeCostId, String castPermissionId, boolean kicked, boolean buyback) {

        /**
         * The choices of a cast that might be made: the alternative cost or permission named, every optional cost
         * announced, as a view offers each cost a cast could name objects for.
         */
        public static CastChoices offering(String alternativeCostId, String castPermissionId) {
            return new CastChoices(alternativeCostId, castPermissionId, true, true);
        }
    }

    /**
     * The costs {@code playerId}'s cast of {@code face}, the face or Adventure being cast, may name objects for, with
     * {@code choices}: those of the spell's own additional costs, of its kicker and buyback when announced, of the
     * alternative cost or permission named, and those imposed on it.
     */
    public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
        return List.of();
    }

    /**
     * Refuses the cast unless each of {@code payments} keyed by a {@link CostKey} pays one of the costs
     * {@link #payableCosts} lists for it and names only the objects that cost takes, before anything is paid
     * (CR 601.2h). Payments under a {@code CostId} are left to the routes that read them.
     *
     * @throws IllegalArgumentException naming the first payment that pays no listed cost or doesn't fit its cost
     */
    public void validate(GameData gameData, UUID playerId, Card face, CastChoices choices,
                         List<CostPayment> payments) {
        List<CostPayment> keyed = payments.stream().filter(payment -> payment.costId() instanceof CostKey).toList();
        if (keyed.isEmpty()) {
            return;
        }
        List<PayableCost> payable = face == null ? List.of() : payableCosts(gameData, playerId, face, choices);
        for (CostPayment payment : keyed) {
            PayableCost cost = payable.stream().filter(listed -> listed.key().equals(payment.costId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "The spell has no cost " + payment.costId() + " to pay"));
            payment.requireFits(cost.permanents(), cost.handCards(), cost.graveyardCards());
        }
    }
}
