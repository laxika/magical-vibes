package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DRC", collectorNumber = "1")
public class HashatonScarabsFist extends Card {

    public HashatonScarabsFist() {
        CreateTokenCopyOfTargetPermanentEffect zombieCopy = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(CopyExceptions.withSubtypes(CardSubtype.ZOMBIE).alsoWithBasePowerToughness(4, 4)
                .alsoOfColor(CardColor.BLACK)).tapped();

        addTrigger(Triggers.youDiscardCard()
                .withFilter(new CardTypePredicate(CardType.CREATURE)),
                UnlessPaysEffect.youMayPay("{2}{U}", CreateTokenCopyOfCardEffect.fromTriggeringCard(zombieCopy))
                        .withPrompt("Pay {2}{U} to create a tapped 4/4 black Zombie?"));
    }
}
