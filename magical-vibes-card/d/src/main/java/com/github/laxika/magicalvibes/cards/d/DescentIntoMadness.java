package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AVR", collectorNumber = "97")
public class DescentIntoMadness extends Card {

    public DescentIntoMadness() {
        // One ability, not two: the exile count reads the despair counter this trigger just added. Each player
        // chooses in turn, then everything chosen is exiled at once (its ruling).
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.DESPAIR),
                ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), new CountersOnSource(CounterType.DESPAIR),
                        Subjects.allPermanents(), "permanents you control and/or cards from your hand")
                        .andCardsInTheirHand().toExile(),
                SequenceEffect.simultaneous(
                        new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)))));
    }
}
