package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "7")
@CardRegistration(set = "SOS", collectorNumber = "308")
public class AntiquitiesOnTheLoose extends Card {

    public AntiquitiesOnTheLoose() {
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 2, 2, List.of(CardColor.WHITE, CardColor.RED), CardSubtype.SPIRIT)
                        .withAmount(2));
        addSpellEffect(new ConditionalEffect(new CastNotFromHand(), 
                PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))
        ));
        addCastingOption(new FlashbackCast("{4}{W}{W}"));
    }
}
