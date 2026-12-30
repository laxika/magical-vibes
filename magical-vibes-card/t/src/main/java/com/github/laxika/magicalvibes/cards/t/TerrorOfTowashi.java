package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "331")
@CardRegistration(set = "MOM", collectorNumber = "378")
public class TerrorOfTowashi extends Card {

    public TerrorOfTowashi() {
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay("{3}{B}", new QueueReflexiveAbilityEffect(
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                        .enteringWith(new GrantSubtypeEffect(CardSubtype.PHYREXIAN, Subjects.target())))).withPrompt("Pay {3}{B} to return target creature card from your graveyard to the battlefield?"));
    }
}
