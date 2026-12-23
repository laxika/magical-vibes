package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CastNotFromHand;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BLB", collectorNumber = "63")
public class OtterballAntics extends Card {

    public OtterballAntics() {
        addSpellEffect(otterToken());
        addSpellEffect(new ConditionalEffect(new CastNotFromHand(),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));
        addCastingOption(new FlashbackCast("{3}{U}"));
    }

    private CreateTokenEffect otterToken() {
        return new CreateTokenEffect(
                CardType.CREATURE, 1, "Otter", 1, 1,
                CardColor.BLUE, Set.of(CardColor.BLUE, CardColor.RED), List.of(CardSubtype.OTTER),
                Set.of(Keyword.PROWESS), Set.of(), false, false, List.of(), List.of(),
                false, false, false, 0, Set.of());
    }
}
