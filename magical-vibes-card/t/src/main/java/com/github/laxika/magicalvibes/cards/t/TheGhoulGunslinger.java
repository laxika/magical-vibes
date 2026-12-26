package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIsController;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GiveRadCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "2448")
public class TheGhoulGunslinger extends Card {

    private static final CardEffect RAD_AND_TREASURE = SequenceEffect.of(
            new GiveRadCountersEffect(2, Subjects.targetPlayer()),
            new ConditionalEffect(new TargetPlayerIsController(),
                    CreateTokenEffect.ofTreasureToken(1)));

    public TheGhoulGunslinger() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"))
                .addTrigger(Triggers.dies(new PermanentAllOfPredicate(List.of(Triggers.NONTOKEN, new PermanentAnyOfPredicate(List.of(
                                        new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE),
                                        new PermanentHasSubtypePredicate(CardSubtype.MUTANT))))),
                                ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                        RAD_AND_TREASURE);
    }
}
