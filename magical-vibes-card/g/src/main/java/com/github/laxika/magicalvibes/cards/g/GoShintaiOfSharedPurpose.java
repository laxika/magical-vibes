package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "NEO", collectorNumber = "14")
public class GoShintaiOfSharedPurpose extends Card {

    public GoShintaiOfSharedPurpose() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{1}",
                        CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT)
                                .withAmount(new PermanentCount(
                                        new PermanentHasSubtypePredicate(CardSubtype.SHRINE),
                                        CountScope.CONTROLLER))).withPrompt("Pay {1} to create a Spirit token for each Shrine you control?"));
    }
}
