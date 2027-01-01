package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

public class OraclesGift extends Card {

    public OraclesGift() {
        addSpellEffect(
                CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE),
                        CardSubtype.FRACTAL)
                        .withAmount(new XValue()));
        addSpellEffect(PutCountersEffect.onEach(CounterType.PLUS_ONE_PLUS_ONE, new XValue(), new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.FRACTAL),
                        new PermanentControlledBySourceControllerPredicate()))));
    }
}
