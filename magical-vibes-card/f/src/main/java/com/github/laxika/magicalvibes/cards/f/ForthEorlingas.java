package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.BecomeMonarchEffect;

@CardRegistration(set = "LTC", collectorNumber = "56")
@CardRegistration(set = "LTC", collectorNumber = "139")
@CardRegistration(set = "LTC", collectorNumber = "460")
public class ForthEorlingas extends Card {

    public ForthEorlingas() {
        addSpellEffect(
                CreateTokenEffect.creature("Human Knight", 2, 2, CardColor.RED, CardSubtype.HUMAN, CardSubtype.KNIGHT)
                        .withAmount(new XValue()).withKeywords(Keyword.TRAMPLE, Keyword.HASTE));
        addSpellEffect(new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(
                Triggers.creaturesYouControlDealCombatDamageToPlayers(),
                new BecomeMonarchEffect())));
    }
}
