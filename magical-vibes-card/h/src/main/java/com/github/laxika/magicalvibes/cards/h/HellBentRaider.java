package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;

import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "TOR", collectorNumber = "101")
public class HellBentRaider extends Card {

    public HellBentRaider() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new DiscardRandomCardCost(),
                        GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromColorsEffect(Set.of(CardColor.WHITE))), Subjects.source())
                ),
                "Discard a card at random: This creature gains protection from white until end of turn."
        ));
    }
}
