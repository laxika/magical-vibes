package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M13", collectorNumber = "180")
@CardRegistration(set = "CMM", collectorNumber = "313")
public class PredatoryRampage extends Card {

    public PredatoryRampage() {
        addSpellEffect(BoostEffect.creaturesYouControl(3, 3));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                                new MustBlockEachCombatEffect(Subjects.creaturesYourOpponentsControl())));
    }
}
