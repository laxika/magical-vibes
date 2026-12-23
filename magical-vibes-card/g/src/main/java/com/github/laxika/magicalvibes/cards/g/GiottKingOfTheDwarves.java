package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.Set;

@CardRegistration(set = "FIN", collectorNumber = "223")
@CardRegistration(set = "FIN", collectorNumber = "488")
public class GiottKingOfTheDwarves extends Card {

    public GiottKingOfTheDwarves() {
        addTrigger(Triggers.enters(
                        new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.DWARF, CardSubtype.EQUIPMENT)),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                loot());
    }

    private static UnlessPaysEffect loot() {
        return UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1));
    }
}
