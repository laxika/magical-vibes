package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "MSC", collectorNumber = "614")
public class WallOff extends Card {

    public WallOff() {
        // This spell costs {1} less to cast for each creature your opponents control.
        addStaticEffect(new ReduceOwnCastCostEffect(
                new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.OPPONENTS)));

        // Create a 0/4 colorless Wall creature token with defender. You gain 4 life.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Wall", 0, 4, CardSubtype.WALL)
                .withKeywords(Keyword.DEFENDER));
        addSpellEffect(new GainLifeEffect(4));
    }
}
