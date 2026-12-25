package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "THB", collectorNumber = "73")
@CardRegistration(set = "THB", collectorNumber = "308")
@CardRegistration(set = "SLD", collectorNumber = "1280")
@CardRegistration(set = "MB2", collectorNumber = "175")
public class ThassasOracle extends Card {

    public ThassasOracle() {
        Devotion blueDevotion = new Devotion(ManaColor.BLUE);
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new LookAtTopCardsEffect(
                        blueDevotion, new Fixed(1), null,
                        LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false,
                        LibrarySearchDestination.TOP_OF_LIBRARY, true),
                new ConditionalEffect(
                        new AmountComparison(blueDevotion, Comparison.AT_LEAST,
                                new CardsInLibrary(CountScope.CONTROLLER)),
                        new WinGameEffect())));
    }
}
