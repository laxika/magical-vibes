package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsOpponent;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "101")
@CardRegistration(set = "MSC", collectorNumber = "425")
public class WillieLumpkinPostman extends Card {

    public WillieLumpkinPostman() {
        addStaticEffect(new CantBeBlockedEffect());
        // "If they do" asks whether they chose to draw, whatever became of the draw (CR 118.12).
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(new AttackedTargetIsOpponent()), SequenceEffect.of(
                        new DrawCardEffect(),
                        EachPlayerMayEffect.of(Subjects.triggeringPlayer(), "Draw a card?",
                                players -> SequenceEffect.of(
                                        new DrawCardEffect(1, players),
                                        CreaturesCantAttackControllerUntilNextTurnEffect.duringTheirNextTurn(
                                                Subjects.except(players, Subjects.you()),
                                                Subjects.you())))));
    }
}
