package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;

/**
 * Additional cast cost to behold a number of distinct matching permanents and/or cards in hand.
 * Unlike {@link BeholdAndExileCost}, paying this cost does not move the chosen objects.
 */
public record BeholdCost(CardSubtype subtype, int count, boolean optional, boolean chosenCreatureType, String alternativeManaCost) implements CostEffect {

    public BeholdCost(CardSubtype subtype, int count, boolean optional, boolean chosenCreatureType) {
        this(subtype, count, optional, chosenCreatureType, null);
    }

    public BeholdCost(CardSubtype subtype, int count) {
        this(subtype, count, false, false);
    }

    public static BeholdCost optional(CardSubtype subtype) {
        return new BeholdCost(subtype, 1, true, false);
    }

    public static BeholdCost orPayMana(CardSubtype subtype, String manaCost) {
        return new BeholdCost(subtype, 1, true, false, manaCost);
    }

    public static BeholdCost optionalChosenCreatureType(int count) {
        return new BeholdCost(null, count, true, true);
    }

    /** This cost for the creature type {@code type} its payer chose. */
    public BeholdCost ofType(CardSubtype type) {
        return new BeholdCost(type, count, optional, chosenCreatureType, alternativeManaCost);
    }

    /** What is beheld, with its number: "a Dragon you control or a Dragon card in your hand". */
    public String phrase() {
        if (count == 1 && !chosenCreatureType) {
            return phrase(subtype);
        }
        return CountWords.of(count) + " " + subtype.getDisplayName() + (chosenCreatureType
                ? " creatures you control or creature cards in your hand"
                : " permanents you control or cards in your hand");
    }

    /** One object of {@code subtype} to behold. */
    static String phrase(CardSubtype subtype) {
        String one = CountWords.withArticle(subtype.getDisplayName());
        return one + " you control or " + one + " card in your hand";
    }

    @Override
    public PaidWith paidWith() {
        return PaidWith.permanentsOrHandCards(CostAction.BEHOLD, "Behold", PaidWith.OPEN, Takes.ANY);
    }
}
