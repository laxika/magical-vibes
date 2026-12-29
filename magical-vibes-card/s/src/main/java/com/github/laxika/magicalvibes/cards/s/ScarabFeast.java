package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;


@CardRegistration(set = "AKH", collectorNumber = "106")
@CardRegistration(set = "AKR", collectorNumber = "122")
public class ScarabFeast extends Card {

    public ScarabFeast() {
        // Exile up to three target cards from a single graveyard.
        addSpellEffect(ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 3).fromASingleGraveyard()));

        // Cycling {B} ({B}, Discard this card: Draw a card.) — discard cost is intrinsic.
        addCycling("{B}");
    }
}
