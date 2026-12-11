package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NCC", collectorNumber = "39")
@CardRegistration(set = "NCC", collectorNumber = "140")
public class ProtectionRacket extends Card {

    public ProtectionRacket() {
        // The whole process runs for one opponent, then for the next in turn order.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                RepeatEffect.forEachPlayer(Subjects.eachOpponent(), SequenceEffect.of(
                        new RevealTopCardOfLibraryEffect(Subjects.you()),
                        new ConditionalEffect(new HappenedThisWay(StepKind.REVEAL),
                                new UnlessPaysEffect(Subjects.triggeringPlayer(),
                                        new PayLifeCost(AmountThisWay.revealedManaValue()),
                                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.REVEAL)),
                                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.REVEAL)))))));
    }
}
