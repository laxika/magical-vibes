package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.PlayerMeets;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import java.util.List;

@CardRegistration(set = "AVR", collectorNumber = "117")
public class PredatorsGambit extends Card {

    public PredatorsGambit() {
        // Enchant creature
        target(TargetFilters.creature())
                // Enchanted creature gets +2/+1.
                .addStaticEffect(new StaticBoostEffect(2, 1, Subjects.attachedCreature()))
                // Enchanted creature has intimidate as long as its controller controls no other creatures.
                .addStaticEffect(new ConditionalEffect(
                                new PlayerMeets(CountScope.ATTACHED_CONTROLLER, false,
                                        Conditions.controlsAtMost(0, new PermanentAllOfPredicate(List.of(
                                                new PermanentIsCreaturePredicate(),
                                                new PermanentNotPredicate(new PermanentIsHostOfSourceAuraPredicate()))))),
                                new GrantKeywordEffect(Keyword.INTIMIDATE, Subjects.attachedCreature())));
    }
}
