package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKC", collectorNumber = "20")
@CardRegistration(set = "MKC", collectorNumber = "330")
public class CopyCatchers extends Card {

    public CopyCatchers() {
        addTrigger(Triggers.youSurveil(),
                UnlessPaysEffect.youMayPay("{1}{U}", CreateTokenCopyOfTargetPermanentEffect.sourceCopy())
                        .withPrompt("Pay {1}{U} to create a token that's a copy of Copy Catchers?"));
    }
}
