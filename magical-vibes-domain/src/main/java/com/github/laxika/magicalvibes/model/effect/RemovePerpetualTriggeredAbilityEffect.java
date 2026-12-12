package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.trigger.Trigger;

import java.util.Objects;

/**
 * "[It] perpetually loses this ability" (digital only): the triggered abilities with {@code triggeredAbilityTrigger}
 * and an effect of {@code triggeredAbilityType} stop being part of a card in every zone.
 *
 * <ul>
 *   <li>{@code (trigger, type)}: a perpetually granted ability of "this creature" / "this spell", the ability's source
 *       while it is still that object, the permanent or the spell on the stack (Racketeer Boss's and Pass the Torch's
 *       grants). A card it became in another zone is a new object (CR 400.7) and keeps the ability.</li>
 *   <li>{@link #printedAbilityOf}: a printed ability of each card {@code cards} names (Runeblade Raiser's "return it to
 *       the battlefield under its owner's control. It perpetually loses this ability" over
 *       {@code Subjects.sourceObjectCard()}: the permanent the return made, else the card still in the graveyard its
 *       dies trigger found it in; nothing once that card has left).</li>
 * </ul>
 *
 * @param triggeredAbilityTrigger a trigger of the ability to remove
 * @param triggeredAbilityType    the class of one of its effects
 * @param cards                   whose ability it is; {@code null} for the ability's source object (a grant only)
 * @param printed                 whether the ability is printed on each card, else a perpetual grant
 */
public record RemovePerpetualTriggeredAbilityEffect(
        Trigger triggeredAbilityTrigger, Class<? extends CardEffect> triggeredAbilityType, CardSubject cards,
        boolean printed) implements CardEffect {

    public RemovePerpetualTriggeredAbilityEffect {
        Objects.requireNonNull(triggeredAbilityTrigger, "triggeredAbilityTrigger");
        Objects.requireNonNull(triggeredAbilityType, "triggeredAbilityType");
        if (cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The card that loses the ability is no target: " + cards);
        }
        if (printed && cards == null) {
            throw new IllegalArgumentException("A printed ability is lost by the cards a card subject names");
        }
    }

    /** A perpetually granted ability of the ability's source object. */
    public RemovePerpetualTriggeredAbilityEffect(Trigger triggeredAbilityTrigger,
                                                 Class<? extends CardEffect> triggeredAbilityType) {
        this(triggeredAbilityTrigger, triggeredAbilityType, null, false);
    }

    /** A printed ability of each card {@code cards} names: "it perpetually loses this ability". */
    public static RemovePerpetualTriggeredAbilityEffect printedAbilityOf(CardSubject cards, Trigger trigger,
                                                                         Class<? extends CardEffect> type) {
        return new RemovePerpetualTriggeredAbilityEffect(trigger, type, Objects.requireNonNull(cards, "cards"), true);
    }
}
