package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import java.util.List;
import java.util.Objects;

/**
 * "[This creature] perpetually has base power and toughness N/M": the card of each permanent {@code subject} names
 * gets base power {@code power} and base toughness {@code toughness}, for as long as it is that card (digital only).
 * "Its base power and toughness perpetually become 2/2" after a conjure onto the battlefield is the step over
 * {@link Subjects#createdThisResolution()}. "It perpetually has base power and toughness 1/1" of a card outside the
 * battlefield ("return target creature card from your graveyard to your hand. It perpetually ...") is
 * {@link #toCards} over the card subject ({@code Subjects.cardsThisWay(StepKind.RETURN)}).
 *
 * @param power     the new base power, counted once as the effect applies (CR 608.2h)
 * @param toughness the new base toughness; {@code null} for a change to the power only
 * @param subject   whose card, or {@code null} when {@code cards} names the cards; never a target
 * @param cards     the cards outside the battlefield that get it, or {@code null} for {@code subject}'s; a target group's among them
 *                  for "return target card ... Its base power perpetually becomes ..."
 */
public record PerpetuallySetSourceBasePowerToughnessEffect(DynamicAmount power, DynamicAmount toughness,
                                                           PermanentSubject subject, CardSubject cards)
        implements CardEffect {

    public PerpetuallySetSourceBasePowerToughnessEffect {
        Objects.requireNonNull(power, "power");
        if ((subject == null) == (cards == null)) {
            throw new IllegalArgumentException("Exactly one of a permanent subject and a card subject is named");
        }
        if (subject != null && subject.declaresTarget() || cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The permanent or card is named, not targeted: "
                    + Objects.requireNonNullElse(subject, cards));
        }
    }

    public PerpetuallySetSourceBasePowerToughnessEffect(int power, int toughness, PermanentSubject subject) {
        this(new Fixed(power), new Fixed(toughness), Objects.requireNonNull(subject, "subject"), null);
    }

    /** "Its base power perpetually becomes equal to {@code power}" of the cards {@code cards} names. */
    public static PerpetuallySetSourceBasePowerToughnessEffect power(CardSubject cards, DynamicAmount power) {
        return new PerpetuallySetSourceBasePowerToughnessEffect(power, null, null, cards);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return cards == null ? List.of() : CardSubject.graveyardTargetsOf(cards);
    }

    /** "This creature perpetually has base power and toughness {@code power}/{@code toughness}." */
    public PerpetuallySetSourceBasePowerToughnessEffect(int power, int toughness) {
        this(power, toughness, Subjects.source());
    }

    /** "It perpetually has base power and toughness {@code power}/{@code toughness}" of the cards {@code cards} names. */
    public static PerpetuallySetSourceBasePowerToughnessEffect toCards(CardSubject cards, int power, int toughness) {
        return new PerpetuallySetSourceBasePowerToughnessEffect(new Fixed(power), new Fixed(toughness), null,
                Objects.requireNonNull(cards, "cards"));
    }
}
