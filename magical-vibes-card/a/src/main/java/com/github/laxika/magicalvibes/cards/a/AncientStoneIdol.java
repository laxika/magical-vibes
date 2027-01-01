package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOC", collectorNumber = "347")
@CardRegistration(set = "MKC", collectorNumber = "222")
@CardRegistration(set = "C18", collectorNumber = "53")
public class AncientStoneIdol extends Card {

    public AncientStoneIdol() {
        // This spell costs {1} less to cast for each attacking creature.
        addStaticEffect(new ReduceOwnCastCostEffect(new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate())),
                CountScope.ANY_PLAYER)));

        // When this creature dies, create a 6/12 colorless Construct artifact creature token with trample.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Construct", 6, 12, CardSubtype.CONSTRUCT)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TRAMPLE));
    }
}
