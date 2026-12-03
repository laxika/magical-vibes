package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Collect evidence N": exile any number of cards from your graveyard with total mana value N or greater
 * (CR 701.59a), chosen as it resolves; a player who can't reach N can't collect evidence at all (CR 701.59b), and an
 * empty answer to the choice declines. A {@link com.github.laxika.magicalvibes.model.StepKind#COLLECT_EVIDENCE} step:
 * it records the exiled cards as the choice is answered (collect evidence 0 unasked, exiling nothing), so "if you do"
 * / "when you do" is {@code ConditionalEffect(HappenedThisWay.collectedEvidence(), …)} after it. Collecting raises
 * the "whenever you collect evidence" event.
 *
 * <p>With {@code chooseX} it is "collect evidence X": the controller first chooses X (up to the total mana value of
 * the cards they could exile), and the stack entry's event value is X, not the total mana value exiled.</p>
 *
 * <p>{@code evidenceFilter} limits the cards that can be exiled as evidence ({@code null} for any card): "exile it and
 * collect evidence 4", whose own card can't be evidence (Lamplight Phoenix's ruling), is {@link #otherThanThisCard}.</p>
 */
public record CollectEvidenceEffect(int minimumManaValue, boolean chooseX, CardPredicate evidenceFilter)
        implements CardEffect {

    public CollectEvidenceEffect(int minimumManaValue) {
        this(minimumManaValue, false, null);
    }

    public CollectEvidenceEffect {
        if (minimumManaValue < 0) {
            throw new IllegalArgumentException("minimumManaValue cannot be negative");
        }
        if (chooseX && minimumManaValue != 0) {
            throw new IllegalArgumentException("Collect evidence X has no fixed minimum: " + minimumManaValue);
        }
    }

    /** "Collect evidence X" with X chosen as the effect resolves. */
    public static CollectEvidenceEffect withChosenX() {
        return new CollectEvidenceEffect(0, true, null);
    }

    /** "Collect evidence N" from the cards other than the source's own card. */
    public CollectEvidenceEffect otherThanThisCard() {
        return new CollectEvidenceEffect(minimumManaValue, chooseX,
                new CardNotPredicate(new CardIsSelfPredicate()));
    }
}
