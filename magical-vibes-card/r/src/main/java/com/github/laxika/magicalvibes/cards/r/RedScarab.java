package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.Set;

@CardRegistration(set = "ICE", collectorNumber = "49")
public class RedScarab extends Card {

    public RedScarab() {
        target(TargetFilters.creature())
                // Enchanted creature can't be blocked by red creatures.
                .addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                        new PermanentColorInPredicate(Set.of(CardColor.RED))))
                // Enchanted creature gets +2/+2 as long as an opponent controls a red permanent.
                .addStaticEffect(new ConditionalEffect(
                        Conditions.anOpponent(new ControlsPermanent(new PermanentColorInPredicate(Set.of(CardColor.RED)))),
                        new StaticBoostEffect(2, 2, Subjects.attachedCreature())));
    }
}
