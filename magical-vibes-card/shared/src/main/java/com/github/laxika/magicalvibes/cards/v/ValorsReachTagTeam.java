package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

public class ValorsReachTagTeam extends Card {

    public ValorsReachTagTeam() {
        addSpellEffect(
                CreateTokenEffect.creature("Warrior", 3, 2, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.WARRIOR)
                        .withAmount(2)
                        .withAbilities(List.of(
                        new TriggeredAbility(Triggers.youAttack(), TriggerOptions.DEFAULT.withEventCondition(
                                new AllConditions(List.of(
                                        new SourceIsAttacking(),
                                        Conditions.attackedWithAtLeast(2, new PermanentAllOfPredicate(List.of(
                                                new PermanentIsCreaturePredicate(),
                                                new PermanentIsTokenPredicate())))))),
                                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)))));
    }
}
