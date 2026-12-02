package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersHaveNoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPCA", collectorNumber = "73")
public class StairsToInfinity extends Card {

    public StairsToInfinity() {
        addStaticEffect(new PlayersHaveNoMaximumHandSizeEffect());
        addTrigger(Triggers.youRollOneOrMoreDice(), new DrawCardEffect(1));
        addTrigger(Triggers.chaosEnsues(), RevealCardsFromTopUntilEffect.topOfPlanarDeck(1),
                new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL, 1),
                        new MayEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()),
                                "Put it on the bottom of your planar deck?")));
    }
}
