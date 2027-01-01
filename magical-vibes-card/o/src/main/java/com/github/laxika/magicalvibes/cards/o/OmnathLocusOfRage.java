package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BFZ", collectorNumber = "217")
@CardRegistration(set = "SLD", collectorNumber = "1256")
@CardRegistration(set = "EA3", collectorNumber = "17")
@CardRegistration(set = "ECC", collectorNumber = "129")
@CardRegistration(set = "OTC", collectorNumber = "236")
@CardRegistration(set = "EOC", collectorNumber = "123")
@CardRegistration(set = "ZNC", collectorNumber = "97")
public class OmnathLocusOfRage extends Card {

    private static final DealDamageEffect DEATH_DAMAGE = DealDamageEffect.toAnyTarget(3);

    public OmnathLocusOfRage() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.creature("Elemental", 5, 5, List.of(CardColor.RED, CardColor.GREEN),
                        CardSubtype.ELEMENTAL));
        addTrigger(Triggers.dies(
                        new PermanentHasSubtypePredicate(CardSubtype.ELEMENTAL),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                DEATH_DAMAGE);
    }
}
