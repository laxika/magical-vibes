package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.trigger.Trigger;

import java.util.List;
import java.util.Objects;

/**
 * "It perpetually gains "[ability]"", "they perpetually gain "...", "each [card] in your hand perpetually gains
 * "..."": the cards {@code cards} names gain {@code abilities} for as long as they are those cards (digital only).
 * A choice, random or the player's, is the {@code ChooseCardEffect} before it, over
 * {@code Subjects.cardsThisWay(StepKind.CHOOSE)}.
 *
 * <p>An activated ability that functions from a graveyard ("this card perpetually gains "{2}, Exile this card from
 * your graveyard: ..."", "it perpetually gains unearth {5}") is granted with {@code withZones(AbilityZones.GRAVEYARD)};
 * it is activated from the graveyard only, never from the battlefield.</p>
 *
 * @param cards     the cards that gain them ("target creature card in your graveyard" declares the target); a hand's
 *                  or library's are named in no log (CR 400.2)
 * @param abilities what each gains
 */
public record PerpetuallyGrantAbilitiesEffect(CardSubject cards, List<Ability> abilities) implements CardEffect {

    public PerpetuallyGrantAbilitiesEffect {
        Objects.requireNonNull(cards, "cards");
        abilities = List.copyOf(abilities);
        if (abilities.isEmpty()) {
            throw new IllegalArgumentException("Something is granted");
        }
    }

    /** One triggered ability with {@code trigger} and {@code effect}. */
    public PerpetuallyGrantAbilitiesEffect(CardSubject cards, Trigger trigger, CardEffect effect) {
        this(cards, List.of(new TriggeredAbility(trigger, effect)));
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
