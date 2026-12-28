package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "211")
public class UnderrealmLich extends Card {

    public UnderrealmLich() {
        addStaticEffect(DrawReplacementEffect.instead(
                LookAtTopCardsEffect.chooseNToHandRestToGraveyard(3, 1)));

        addActivatedAbility(new ActivatedAbility(false, null,
                List.of(
                        new PayLifeCost(4),
                        new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.source()),
                        new TapPermanentsEffect(Subjects.source())
                ),
                "Pay 4 life: This creature gains indestructible until end of turn. Tap it."));
    }
}
