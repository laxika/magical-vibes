package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.condition.GainedLifeThisTurn;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "5")
public class EnlightenedConfidant extends Card {

    public EnlightenedConfidant() {
        // At the beginning of your end step, if you gained life this turn, surveil 1. If you put a card with mana
        // value less than or equal to the amount of life you gained this turn into your graveyard this way, put that
        // card into your hand.
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new GainedLifeThisTurn()),
                new SurveilEffect(1),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.PUT_INTO_GRAVEYARD,
                        new CardManaValueAtMostAmountPredicate(new LifeGainedThisTurn(CountScope.CONTROLLER)))));
    }
}
