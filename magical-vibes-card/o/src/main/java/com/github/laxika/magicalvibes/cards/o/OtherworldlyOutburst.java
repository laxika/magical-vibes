package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ResolveEffectOnTargetDeathThisTurnEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "EMN", collectorNumber = "138")
public class OtherworldlyOutburst extends Card {

    public OtherworldlyOutburst() {
        target(TargetFilters.creature())
                .addSpellEffect(BoostEffect.target(1, 0))
                .addSpellEffect(new ResolveEffectOnTargetDeathThisTurnEffect(
                        CreateTokenEffect.colorlessCreature("Eldrazi Horror", 3, 2,
                                CardSubtype.ELDRAZI, CardSubtype.HORROR)));
    }
}
