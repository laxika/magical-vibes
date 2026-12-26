package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

@CardRegistration(set = "ZNE", collectorNumber = "20")
@CardRegistration(set = "SLD", collectorNumber = "2440")
@CardRegistration(set = "MSC", collectorNumber = "226")
@CardRegistration(set = "MSC", collectorNumber = "461")
public class BountifulPromenade extends Card {

    public BountifulPromenade() {
        addStaticEffect(new ConditionalReplacementEffect(
                new NotCondition(Conditions.opponentsAtLeast(2)), new EntersTappedEffect()));

        // {T}: Add {G} or {W}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.WHITE));
    }
}
