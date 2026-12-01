package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;

@CardRegistration(set = "WAR", collectorNumber = "157")
@CardRegistration(set = "FDC", collectorNumber = "194")
public class ChallengerTroll extends Card {

    public ChallengerTroll() {
        addStaticEffect(new GrantNonAbilityEffectEffect(
                BlockerCountRestrictionEffect.atMost(1), Subjects.creaturesYouControl(),
                new PermanentPowerAtLeastPredicate(4)));
    }
}
