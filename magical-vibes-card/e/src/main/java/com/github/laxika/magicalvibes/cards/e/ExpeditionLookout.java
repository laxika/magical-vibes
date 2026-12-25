package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MOM", collectorNumber = "56")
public class ExpeditionLookout extends Card {

    public ExpeditionLookout() {
        Condition threshold = Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8));
        addStaticEffect(new ConditionalEffect(threshold,
                new CanAttackAsThoughNoDefenderEffect()));
        addStaticEffect(new ConditionalEffect(threshold,
                new GrantEffectEffect(new CantBeBlockedEffect(), Subjects.source())));
    }
}
