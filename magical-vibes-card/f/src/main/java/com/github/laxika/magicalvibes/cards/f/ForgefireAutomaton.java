package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetSourceBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YBRO", collectorNumber = "26")
public class ForgefireAutomaton extends Card {

    private static final CardSubject.TargetGraveyardCards TARGET = Subjects.targetCard(new CardAllOfPredicate(List.of(
            new CardTypePredicate(CardType.CREATURE),
            new CardPowerLessThanSourcePowerPredicate())),
            GraveyardSearchScope.CONTROLLERS_GRAVEYARD);

    public ForgefireAutomaton() {
        addPrototype("{2}{B}", CardColor.BLACK, 3, 2);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new PutCardsOntoBattlefieldEffect(TARGET).underControlOf(Subjects.you()),
                // The card changes even if it stays in the graveyard.
                PerpetuallySetSourceBasePowerToughnessEffect.power(Subjects.allOf(Subjects.cardsOf(Subjects.returned()), TARGET), new SourcePower()));
    }
}
