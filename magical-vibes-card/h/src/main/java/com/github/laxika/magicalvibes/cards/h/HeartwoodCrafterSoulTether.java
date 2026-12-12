package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SoulTether;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;

import java.util.List;

/** Heartwood Crafter // Soul Tether (FRA 105). */
@CardRegistration(set = "FRA", collectorNumber = "105")
public class HeartwoodCrafterSoulTether extends Card {

    public HeartwoodCrafterSoulTether() {
        setBackFaceCard(new SoulTether());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
        // {T}: Add {C}. This mana can't be spent to cast spells from your hand.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardRestrictedManaEffect(ManaColor.COLORLESS, 1, new ManaRestriction.NonHandSpells())),
                "{T}: Add {C}. This mana can't be spent to cast spells from your hand."
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "SoulTether";
    }
}
