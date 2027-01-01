package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "AKH", collectorNumber = "51")
@CardRegistration(set = "AKR", collectorNumber = "59")
@CardRegistration(set = "C20", collectorNumber = "110")
public class DrakeHaven extends Card {

    public DrakeHaven() {
        // Whenever you cycle or discard a card, you may pay {1}. If you do, create a 2/2 blue Drake with
        // flying. Cycling is a discard (CR 702.29e), so the single "controller discards" trigger covers both.
        addTrigger(Triggers.youDiscardCard(),
                UnlessPaysEffect.youMayPay("{1}",
                        CreateTokenEffect.creature("Drake", 2, 2, CardColor.BLUE, CardSubtype.DRAKE)
                                .withKeywords(Keyword.FLYING)).withPrompt("Pay {1} to create a 2/2 blue Drake creature token with flying?"));
    }
}
