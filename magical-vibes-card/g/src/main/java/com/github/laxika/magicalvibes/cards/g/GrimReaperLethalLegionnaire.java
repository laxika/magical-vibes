package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSH", collectorNumber = "98")
public class GrimReaperLethalLegionnaire extends Card {

    public GrimReaperLethalLegionnaire() {
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay("{3}{B}", new QueueReflexiveAbilityEffect(
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                        .enteringTappedAndAttacking()
                        .withCounters(CounterType.FINALITY, 1))).withPrompt("Pay {3}{B} to return target creature card from your graveyard to the battlefield tapped and attacking with a finality counter on it?"));
    }
}
