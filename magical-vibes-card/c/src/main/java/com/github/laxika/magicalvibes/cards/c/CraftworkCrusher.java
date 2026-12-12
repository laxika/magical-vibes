package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "127")
public class CraftworkCrusher extends Card {

    public CraftworkCrusher() {
        // When this creature enters, choose two —
        // • This creature deals 4 damage to target creature or planeswalker.
        // • Create a 2/2 colorless Wizard Soldier creature token named Cadet.
        // • Draw a card.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "This creature deals 4 damage to target creature or planeswalker",
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(4),
                        new PermanentPredicateTargetFilter(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsPlaneswalkerPredicate())),
                                "Target must be a creature or planeswalker")),
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 2/2 colorless Wizard Soldier creature token named Cadet",
                        new CreateTokenEffect(1, "Cadet", 2, 2, null,
                                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of())),
                new ChooseOneEffect.ChooseOneOption(
                        "Draw a card",
                        new DrawCardEffect(1))
        ), 2)));
    }
}
