package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "160")
@CardRegistration(set = "PIP", collectorNumber = "449")
@CardRegistration(set = "PIP", collectorNumber = "688")
@CardRegistration(set = "PIP", collectorNumber = "977")
@CardRegistration(set = "40K", collectorNumber = "185")
@CardRegistration(set = "C16", collectorNumber = "2")
public class EntrapmentManeuver extends Card {

    public EntrapmentManeuver() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentIsAttackingPredicate())), Subjects.targetPlayer()));
        addSpellEffect(CreateTokenEffect.whiteSoldier(AmountThisWay.sacrificedToughness()));
    }
}
