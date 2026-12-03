package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.ChooseTargetsAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;

@CardRegistration(set = "MB1", collectorNumber = "54")
public class HighTroller extends Card {

    public HighTroller() {
        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(null, -2, CostModificationScope.ALL)
                .andAbilities(ActivatedAbilityKind.ANY));
        addStaticEffect(new ChooseTargetsAtRandomEffect());
    }
}
