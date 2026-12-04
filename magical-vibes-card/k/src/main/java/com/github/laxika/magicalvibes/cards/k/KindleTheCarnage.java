package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.LastDiscardedCardManaValue;
import com.github.laxika.magicalvibes.model.condition.CardsInHandMatchingAtLeast;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DIS", collectorNumber = "66")
public class KindleTheCarnage extends Card {

    public KindleTheCarnage() {
        // Asked after each iteration (ruling); with no card left to discard a repeat would do nothing.
        addSpellEffect(RepeatEffect.youMayRepeat(SequenceEffect.of(
                        new DiscardEffect(1, Subjects.you(), true),
                        new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD),
                                DealDamageEffect.toEachCreature(new LastDiscardedCardManaValue()))),
                "Repeat the discard and damage process?",
                new CardsInHandMatchingAtLeast(1, null)));
    }
}
