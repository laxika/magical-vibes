package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "66")
@CardRegistration(set = "DDD", collectorNumber = "42")
@CardRegistration(set = "GVL", collectorNumber = "42")
@CardRegistration(set = "MMA", collectorNumber = "86")
@CardRegistration(set = "SPG", collectorNumber = "134")
@CardRegistration(set = "MB2", collectorNumber = "42")
public class FaerieMacabre extends Card {

    public FaerieMacabre() {
        // Flying comes from Scryfall.
        // Discard this card: Exile up to two target cards from graveyards.
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                null,
                List.of(ExileCardsEffect.cards(
                        Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2))),
                "Discard this card: Exile up to two target cards from graveyards."));
    }
}
