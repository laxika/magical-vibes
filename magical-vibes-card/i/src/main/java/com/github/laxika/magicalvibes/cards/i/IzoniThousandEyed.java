package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "180")
@CardRegistration(set = "GK1", collectorNumber = "50")
@CardRegistration(set = "M3C", collectorNumber = "267")
public class IzoniThousandEyed extends Card {

    public IzoniThousandEyed() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Insect", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN),
                        CardSubtype.INSECT)
                        .withAmount(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{B}{G}",
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        new GainLifeEffect(1),
                        new DrawCardEffect(1)
                ),
                "{B}{G}, Sacrifice another creature: You gain 1 life and draw a card."
        ));
    }
}
