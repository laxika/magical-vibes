package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "CHK", collectorNumber = "138")
public class RagDealer extends Card {

    public RagDealer() {
        // {2}{B}, {T}: Exile up to three target cards from a single graveyard.
        // Targets are chosen on activation and ride in on the ability's graveyard target ids;
        // TargetLegalityService enforces the "single graveyard" restriction.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{B}",
                List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 3).fromASingleGraveyard())),
                "{2}{B}, {T}: Exile up to three target cards from a single graveyard."
        ));
    }
}
