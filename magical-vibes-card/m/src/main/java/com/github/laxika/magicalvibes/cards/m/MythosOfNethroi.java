package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "97")
public class MythosOfNethroi extends Card {

    public MythosOfNethroi() {
        target(TargetFilters.nonlandPermanent()).addSpellEffect(new ConditionalEffect(
                new AnyOf(List.of(
                        new TargetPermanentMatches(new PermanentIsCreaturePredicate()),
                        new AllConditions(List.of(
                                Conditions.spentToCast(ManaColor.GREEN),
                                Conditions.spentToCast(ManaColor.WHITE)))
                )),
                new DestroyTargetPermanentEffect()));
    }
}
