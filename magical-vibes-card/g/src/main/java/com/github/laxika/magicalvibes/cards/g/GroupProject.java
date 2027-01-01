package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "17")
public class GroupProject extends Card {

    public GroupProject() {
        addSpellEffect(
                CreateTokenEffect.creature("Spirit", 2, 2, List.of(CardColor.WHITE, CardColor.RED),
                        CardSubtype.SPIRIT));
        addCastingOption(new FlashbackCast(List.of(
                new TapMultiplePermanentsCost(3, new PermanentIsCreaturePredicate()).withDescription("creatures")
        )));
    }
}
