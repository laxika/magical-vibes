package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.Objects;

/**
 * The cost of one miracle ability (CR 702.94a) of a card, as it is when the card is drawn. {@code xReduction}: the
 * generic mana the {@code {X}} of {@code manaCost} is reduced by once X is announced, 0 for none. {@code halfCosts}: for
 * a miracle cost read from the mana cost of a split card (a Room among them), what each half costs, as only the half
 * being cast is evaluated (CR 709.3a); empty when every way of casting the card costs {@code manaCost}.
 */
public record MiracleCost(String manaCost, int xReduction, List<String> halfCosts) {

    public MiracleCost {
        Objects.requireNonNull(manaCost, "manaCost");
        halfCosts = List.copyOf(halfCosts);
    }

    public MiracleCost(String manaCost) {
        this(manaCost, 0, List.of());
    }

    /**
     * "Its miracle cost is equal to its mana cost reduced by {genericReduction}", or {@code null} for a card with no
     * mana cost. Only the generic part of a cost is reduced (CR 118.7a); what is left of the reduction applies to X.
     */
    public static MiracleCost reducedManaCostOf(GameData gameData, Card card, int genericReduction) {
        String manaCost = gameData.baseManaCostOf(card);
        if (manaCost == null || manaCost.isBlank()) {
            return null;
        }
        List<String> halfCosts = !card.isWholeSplitCard() || gameData.hasPerpetualManaCost(card) ? List.of()
                : card.getSplitHalves().stream().map(half -> reduced(half.manaCost(), genericReduction)).toList();
        return new MiracleCost(reduced(manaCost, genericReduction),
                Math.max(0, genericReduction - new ManaCost(manaCost).getGenericCost()), halfCosts);
    }

    private static String reduced(String manaCost, int genericReduction) {
        return new ManaCost(manaCost).reducedBy(new ManaCost("{" + genericReduction + "}")).toManaCostString();
    }

    /** The cost as its player reads it, each half's own for a split card. */
    public String description() {
        return halfCosts.isEmpty() ? manaCost : String.join(" or ", halfCosts);
    }
}
