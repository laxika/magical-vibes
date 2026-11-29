package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "STX", collectorNumber = "108")
public class IlluminateHistory extends Card {

    public IlluminateHistory() {
        addSpellEffect(SequenceEffect.of(new DiscardAnyNumberEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
        addSpellEffect(new ConditionalEffect(
                new GraveyardCardThreshold(7, null),
                new CreateTokenEffect("Spirit", 3, 2, CardColor.RED,
                        Set.of(CardColor.RED, CardColor.WHITE), List.of(CardSubtype.SPIRIT))));
    }
}
