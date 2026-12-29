package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExploreEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "XLN", collectorNumber = "99")
public class DeadeyeTracker extends Card {

    public DeadeyeTracker() {
        // {1}{B}, {T}: Exile two target cards from an opponent's graveyard. Deadeye Tracker explores.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{B}",
                List.of(
                        ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                                GraveyardSearchScope.OPPONENT_GRAVEYARD, 2).exactly().fromASingleGraveyard()),
                        new ExploreEffect()
                ),
                "{1}{B}, {T}: Exile two target cards from an opponent's graveyard. Deadeye Tracker explores."
        ));
    }
}
