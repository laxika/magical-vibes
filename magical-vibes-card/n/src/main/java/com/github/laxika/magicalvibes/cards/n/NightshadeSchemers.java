package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOR", collectorNumber = "69")
public class NightshadeSchemers extends Card {

    public NightshadeSchemers() {
        // Kinship — At the beginning of your upkeep, you may look at the top card of your library.
        // If it shares a creature type with this creature, you may reveal it. If you do, each opponent
        // loses 2 life.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                new ConditionalEffect(
                        new TopCardOfLibraryMatchesPredicate(new CardSharesCreatureTypeWithSourcePredicate()),
                        new MayEffect(new RevealTopCardOfLibraryEffect(Subjects.you()),
                                "Reveal the top card of your library?")),
                new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL),
                        new LoseLifeEffect(2, Subjects.eachOpponent())));
    }
}
