package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.amount.XValue;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "204")
public class FormAPosse extends Card {

    public FormAPosse() {
        addSpellEffect(CreateTokenEffect.creature("Mercenary", 1, 1, CardColor.RED, CardSubtype.MERCENARY)
                .withAmount(new XValue())
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true,
                        null,
                        List.of(BoostEffect.target(1, 0)),
                        "{T}: Target creature you control gets +1/+0 until end of turn. Activate only as a sorcery.",
                        TargetFilters.creatureYouControl(),
                        null,
                        null,
                        ActivationTimingRestriction.SORCERY_SPEED
                ))));
    }
}
