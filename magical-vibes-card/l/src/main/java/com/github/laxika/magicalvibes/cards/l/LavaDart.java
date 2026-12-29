package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "94")
@CardRegistration(set = "SLD", collectorNumber = "2037")
@CardRegistration(set = "SLD", collectorNumber = "2042")
@CardRegistration(set = "MH1", collectorNumber = "134")
public class LavaDart extends Card {

    public LavaDart() {
        addSpellEffect(DealDamageEffect.toAnyTarget(1));
        addCastingOption(new FlashbackCast(List.of(
                SacrificePermanentCost.of(1, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), "a Mountain"))));
    }
}
