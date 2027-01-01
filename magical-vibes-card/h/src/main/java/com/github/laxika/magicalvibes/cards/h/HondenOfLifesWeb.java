package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "CHK", collectorNumber = "213")
@CardRegistration(set = "EMA", collectorNumber = "172")
@CardRegistration(set = "HA3", collectorNumber = "20")
public class HondenOfLifesWeb extends Card {

    public HondenOfLifesWeb() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.colorlessCreature("Spirit", 1, 1, CardSubtype.SPIRIT)
                        .withAmount(new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.SHRINE), CountScope.CONTROLLER)));
    }
}
