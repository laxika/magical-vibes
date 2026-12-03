package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOR", collectorNumber = "139")
public class WinnowerPatrol extends Card {

    public WinnowerPatrol() {
        // Kinship — At the beginning of your upkeep, you may look at the top card of your library.
        // If it shares a creature type with this creature, you may reveal it. If you do, put a
        // +1/+1 counter on this creature.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                new ConditionalEffect(
                        new TopCardOfLibraryMatchesPredicate(new CardSharesCreatureTypeWithSourcePredicate()),
                        new MayEffect(new RevealTopCardOfLibraryEffect(Subjects.you()),
                                "Reveal the top card of your library?")),
                new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));
    }
}
