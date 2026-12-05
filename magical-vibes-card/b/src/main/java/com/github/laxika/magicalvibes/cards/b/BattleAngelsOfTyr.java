package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.PlayerMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMostLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMostCardsInHandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMostLifePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "875")
public class BattleAngelsOfTyr extends Card {

    public BattleAngelsOfTyr() {
        addTrigger(Triggers.attacks(),
                CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffect.myriad());
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new ConditionalEffect(
                        new PlayerMatches(Subjects.triggeringPlayer(), PlayerHasMostCardsInHandPredicate.strictly()),
                        new DrawCardEffect(1)),
                new ConditionalEffect(
                        new PlayerMatches(Subjects.triggeringPlayer(), PlayerControlsMostLandsPredicate.strictly()),
                        CreateTokenEffect.ofTreasureToken(1)),
                new ConditionalEffect(
                        new PlayerMatches(Subjects.triggeringPlayer(), PlayerHasMostLifePredicate.strictly()),
                        new GainLifeEffect(3)));
    }
}
