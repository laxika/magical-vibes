package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "44")
@CardRegistration(set = "LCI", collectorNumber = "292")
public class AkalPakalFirstAmongEquals extends Card {

    public AkalPakalFirstAmongEquals() {
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.permanentsEnteredThisTurnAtLeast(1, new CardTypePredicate(CardType.ARTIFACT))),
                LookAtTopCardsEffect.chooseExactlyNToHandRestToGraveyard(2, 1));
    }
}
