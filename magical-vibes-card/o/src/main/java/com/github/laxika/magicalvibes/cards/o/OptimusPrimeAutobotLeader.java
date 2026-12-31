package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.NotControllerTurn;
import com.github.laxika.magicalvibes.model.effect.BolsterEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedWatchedCreaturesCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Back face of Optimus Prime, Hero. */
public class OptimusPrimeAutobotLeader extends Card {

    public OptimusPrimeAutobotLeader() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(new NotControllerTurn()),
                new GrantCardTypeEffect(CardType.CREATURE, Subjects.source())));

        addTrigger(Triggers.youAttack(), SequenceEffect.of(
                new BolsterEffect(2),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.thisWay(StepKind.CHOOSE)),
                RegisterDelayedWatchedCreaturesCombatDamageEffect.forChosenCreatureThisTurn(
                        List.of(new TransformSelfEffect(Subjects.granter())))));
    }
}
