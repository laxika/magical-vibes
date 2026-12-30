package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "184")
@CardRegistration(set = "MOM", collectorNumber = "369")
public class DeeprootWayfinder extends Card {

    public DeeprootWayfinder() {
        addTrigger(Triggers.dealsCombatDamageToPlayerOrBattle(),
                SequenceEffect.of(
                        new SurveilEffect(1),
                        PutCardsOntoBattlefieldEffect.upToFromYourGraveyard(
                                new Fixed(1),
                                new CardTypePredicate(CardType.LAND),
                                "a land card",
                                PutCardsOntoBattlefieldEffect::enteringTapped)));
    }
}
