package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "MMQ", collectorNumber = "33")
public class OrimsCure extends Card {

    public OrimsCure() {
        addCastingOption(new AlternateHandCast(
                List.of(new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate()).withDescription("creature")),
                new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.PLAINS)),
                false));
        addSpellEffect(PreventDamageEffect.nextToTarget(4));
    }
}
