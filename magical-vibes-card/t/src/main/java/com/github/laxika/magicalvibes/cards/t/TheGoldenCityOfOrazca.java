package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ControllerHasCityBlessing;
import com.github.laxika.magicalvibes.model.effect.AscendEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "52")
public class TheGoldenCityOfOrazca extends Card {

    public TheGoldenCityOfOrazca() {
        addStaticEffect(new AscendEffect());
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentIsCreaturePredicate()),
                SequenceEffect.of(
                        CreateTokenEffect.ofTreasureToken(1),
                        new ConditionalEffect(new ControllerHasCityBlessing(), new DrawCardEffect(1))));
        addTrigger(Triggers.chaosEnsues(), new MayEffect(
                PutCardsOntoBattlefieldEffect.fromYourHandTapped(new CardIsPermanentPredicate(), "a permanent card"),
                "Put a permanent card from your hand onto the battlefield tapped?"));
    }
}
