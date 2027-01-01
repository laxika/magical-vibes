package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EMN", collectorNumber = "80")
@CardRegistration(set = "SIR", collectorNumber = "96")
public class WharfInfiltrator extends Card {

    public WharfInfiltrator() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new MayEffect(
                SequenceEffect.of(new DrawCardEffect(1), new DiscardEffect(1, Subjects.you())),
                "Draw a card and discard a card?"
        ));

        addTrigger(Triggers.youDiscardCard()
                .withFilter(new CardTypePredicate(CardType.CREATURE)),
                UnlessPaysEffect.youMayPay("{2}",
                        CreateTokenEffect.colorlessCreature("Eldrazi Horror", 3, 2,
                                CardSubtype.ELDRAZI, CardSubtype.HORROR)).withPrompt("Pay {2} to create a 3/2 colorless Eldrazi Horror creature token?"));
    }
}
