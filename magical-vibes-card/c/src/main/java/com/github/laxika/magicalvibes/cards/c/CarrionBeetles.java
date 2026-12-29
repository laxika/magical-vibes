package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "USG", collectorNumber = "122")
public class CarrionBeetles extends Card {

    public CarrionBeetles() {
        // {2}{B}, {T}: Exile up to three target cards from a single graveyard.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{B}",
                List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 3).fromASingleGraveyard())),
                "{2}{B}, {T}: Exile up to three target cards from a single graveyard."
        ));
    }
}
