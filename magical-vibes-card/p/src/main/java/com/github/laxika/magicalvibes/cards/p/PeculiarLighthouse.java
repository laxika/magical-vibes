package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;

import java.util.List;

@CardRegistration(set = "DSK", collectorNumber = "265")
public class PeculiarLighthouse extends Card {

    public PeculiarLighthouse() {
        addStaticEffect(new ConditionalReplacementEffect(
                new NotCondition(new AnyOf(List.of(
                        Conditions.lifeAtMost(13),
                        Conditions.anOpponent(Conditions.lifeAtMost(13))))), new EntersTappedEffect()));

        // {T}: Add {U} or {R}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLUE));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.RED));
    }
}
