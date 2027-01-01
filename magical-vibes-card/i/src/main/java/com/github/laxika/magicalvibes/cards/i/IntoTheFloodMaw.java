package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "BLB", collectorNumber = "52")
public class IntoTheFloodMaw extends Card {

    public IntoTheFloodMaw() {
        addStaticEffect(new GiftEffect());
        target(TargetFilters.withGift(
                TargetFilters.creatureAnOpponentControls(),
                TargetFilters.nonlandPermanentAnOpponentControls()))
                .addSpellEffect(new ConditionalEffect(new GiftPromised(),
                        fishToken().forController(Subjects.giftOpponent())))
                .addSpellEffect(ReturnToHandEffect.target());
    }

    private static CreateTokenEffect fishToken() {
        return CreateTokenEffect.creature("Fish", 1, 1, CardColor.BLUE, CardSubtype.FISH).tapped();
    }
}
