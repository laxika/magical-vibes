package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "[This creature] perpetually has base power and toughness N/M": the card of each permanent {@code subject} names
 * gets base power {@code power} and base toughness {@code toughness}, for as long as it is that card (digital only).
 * "Its base power and toughness perpetually become 2/2" after a conjure onto the battlefield is the step over
 * {@link Subjects#createdThisResolution()}. "It perpetually has base power and toughness 1/1" of a card outside the
 * battlefield ("return target creature card from your graveyard to your hand. It perpetually ...") is
 * {@link #toCards} over the card subject ({@code Subjects.cardsThisWay(StepKind.RETURN)}).
 *
 * @param power     the new base power
 * @param toughness the new base toughness
 * @param subject   whose card, or {@code null} when {@code cards} names the cards; never a target
 * @param cards     the cards outside the battlefield that get it, or {@code null} for {@code subject}'s; never a target
 */
public record PerpetuallySetSourceBasePowerToughnessEffect(int power, int toughness, PermanentSubject subject,
                                                           CardSubject cards)
        implements CardEffect {

    public PerpetuallySetSourceBasePowerToughnessEffect {
        if ((subject == null) == (cards == null)) {
            throw new IllegalArgumentException("Exactly one of a permanent subject and a card subject is named");
        }
        if (subject != null && subject.declaresTarget() || cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The permanent or card is named, not targeted: "
                    + Objects.requireNonNullElse(subject, cards));
        }
    }

    public PerpetuallySetSourceBasePowerToughnessEffect(int power, int toughness, PermanentSubject subject) {
        this(power, toughness, Objects.requireNonNull(subject, "subject"), null);
    }

    /** "This creature perpetually has base power and toughness {@code power}/{@code toughness}." */
    public PerpetuallySetSourceBasePowerToughnessEffect(int power, int toughness) {
        this(power, toughness, Subjects.source());
    }

    /** "It perpetually has base power and toughness {@code power}/{@code toughness}" of the cards {@code cards} names. */
    public static PerpetuallySetSourceBasePowerToughnessEffect toCards(CardSubject cards, int power, int toughness) {
        return new PerpetuallySetSourceBasePowerToughnessEffect(power, toughness, null,
                Objects.requireNonNull(cards, "cards"));
    }
}
