package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "7ED", collectorNumber = "243")
@CardRegistration(set = "6ED", collectorNumber = "228")
@CardRegistration(set = "WTH", collectorNumber = "127")
public class FamiliarGround extends Card {

    public FamiliarGround() {
        // "Each creature you control can't be blocked by more than one creature."
        addStaticEffect(new GrantNonAbilityEffectEffect(
                BlockerCountRestrictionEffect.atMost(1), Subjects.creaturesYouControl()));
    }
}
