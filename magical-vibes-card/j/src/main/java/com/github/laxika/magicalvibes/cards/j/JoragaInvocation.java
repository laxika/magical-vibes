package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ORI", collectorNumber = "183")
@CardRegistration(set = "FDN", collectorNumber = "555")
public class JoragaInvocation extends Card {

    public JoragaInvocation() {
        addSpellEffect(BoostEffect.creaturesYouControl(3, 3));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new MustBeBlockedIfAbleEffect(Subjects.creaturesYouControl())));
    }
}
