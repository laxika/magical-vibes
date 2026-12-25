package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;

import java.util.List;

@CardRegistration(set = "RNA", collectorNumber = "115")
@CardRegistration(set = "SLD", collectorNumber = "2051")
@CardRegistration(set = "SLD", collectorNumber = "2056")
@CardRegistration(set = "RVR", collectorNumber = "124")
@CardRegistration(set = "OTP", collectorNumber = "26")
public class SkewerTheCritics extends Card {

    public SkewerTheCritics() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{R}")),
                Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                false));
        addSpellEffect(DealDamageEffect.toAnyTarget(3));
    }
}
