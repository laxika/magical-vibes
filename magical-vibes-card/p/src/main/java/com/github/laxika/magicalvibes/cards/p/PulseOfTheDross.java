package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.TargetRevealsCardsControllerChoosesDiscardEffect;

@CardRegistration(set = "DST", collectorNumber = "50")
public class PulseOfTheDross extends Card {

    public PulseOfTheDross() {
        addSpellEffect(new TargetRevealsCardsControllerChoosesDiscardEffect(3));
        addSpellEffect(new ConditionalEffect(
                Conditions.targetPlayerHasMore(new CardsInHand(CountScope.CONTROLLER)), ReturnToHandEffect.selfSpell()));
    }
}
