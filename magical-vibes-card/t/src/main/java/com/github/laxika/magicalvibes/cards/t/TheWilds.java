package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Min;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "71")
public class TheWilds extends Card {

    public TheWilds() {
        CreateTokenEffect food = CreateTokenEffect.ofFoodToken(1);
        addTrigger(Triggers.planeswalkToThis(), food);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), food);
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"))
                .addTrigger(Triggers.chaosEnsues(),
                        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayer()),
                        // One Food, two if the sacrificed creature's last-known toughness was 4 or greater
                        // (CR 608.2h): its toughness minus 2, kept between 1 and 2.
                        new ConditionalEffect(HappenedThisWay.sacrificed(), food.withAmount(new Min(new Fixed(2),
                                new Max(new Fixed(1), new Sum(AmountThisWay.sacrificedToughness(), new Fixed(-2)))))));
    }
}
