package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "52")
public class MuYanlingWindRider extends Card {

    public MuYanlingWindRider() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), CreateTokenEffect.artifact("Vehicle", CardSubtype.VEHICLE)
                .withPowerToughness(3, 2)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        false,
                        null,
                        List.of(new CrewCost(1), AnimatePermanentsEffect.crew()),
                        "Crew 1"))));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.FLYING,
                Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.VEHICLE)));

        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasKeywordPredicate(Keyword.FLYING)))),
                new DrawCardEffect(1));
    }
}
