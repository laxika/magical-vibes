package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.TopCardOfLibraryMatchesPredicate;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOR", collectorNumber = "102")
public class SensationGorger extends Card {

    public SensationGorger() {
        // Kinship — At the beginning of your upkeep, you may look at the top card of your library.
        // If it shares a creature type with this creature, you may reveal it. If you do, each player
        // discards their hand, then draws four cards.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                new ConditionalEffect(
                        new TopCardOfLibraryMatchesPredicate(new CardSharesCreatureTypeWithSourcePredicate()),
                        new MayEffect(new RevealTopCardOfLibraryEffect(Subjects.you()),
                                "Reveal the top card of your library?")),
                new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL), SequenceEffect.of(
                        new DiscardHandEffect(Subjects.eachPlayer()),
                        new DrawCardEffect(4, Subjects.eachPlayer()))));
    }
}
