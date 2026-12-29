package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

@CardRegistration(set = "RNA", collectorNumber = "115")
@CardRegistration(set = "SLD", collectorNumber = "2051")
@CardRegistration(set = "SLD", collectorNumber = "2056")
@CardRegistration(set = "RVR", collectorNumber = "124")
@CardRegistration(set = "OTP", collectorNumber = "26")
public class SkewerTheCritics extends Card {

    public SkewerTheCritics() {
        addCastingOption(new AlternateHandCast(
                "{R}",
                Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                false));
        addSpellEffect(DealDamageEffect.toAnyTarget(3));
    }
}
