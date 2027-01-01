package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "131")
@CardRegistration(set = "DBL", collectorNumber = "131")
public class BurnDownTheHouse extends Card {

    public BurnDownTheHouse() {
        List<Ability> tokenEffects =
                List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1)));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Burn Down the House deals 5 damage to each creature and each planeswalker",
                        DealDamageEffect.toEachCreatureAndPlaneswalker(5)),
                new ChooseOneEffect.ChooseOneOption(
                        "Create three 1/1 red Devil creature tokens with haste",
                        CreateTokenEffect.creature("Devil", 1, 1, CardColor.RED, CardSubtype.DEVIL).withAmount(3)
                                .withAbilities(tokenEffects).gainingUntilEndOfTurn(Keyword.HASTE)
        ))));
    }
}
