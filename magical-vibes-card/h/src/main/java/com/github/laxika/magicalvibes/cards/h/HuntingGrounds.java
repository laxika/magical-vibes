package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JUD", collectorNumber = "138")
@CardRegistration(set = "DMR", collectorNumber = "191")
public class HuntingGrounds extends Card {

    public HuntingGrounds() {
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsInGraveyardAtLeast(7),
                new GrantTriggeredAbilityEffect(
                        new TriggeredAbility(Triggers.opponentCastsSpell().anySpell(),
                                new MayEffect(
                                        PutCardsOntoBattlefieldEffect.fromYourHand(
                                                new CardTypePredicate(CardType.CREATURE), "a creature card"),
                                        "Put a creature card from your hand onto the battlefield?")),
                        Subjects.source())));
    }
}
