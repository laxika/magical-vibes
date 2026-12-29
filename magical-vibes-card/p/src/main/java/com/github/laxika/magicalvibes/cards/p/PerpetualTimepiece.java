package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "KLD", collectorNumber = "227")
@CardRegistration(set = "SOC", collectorNumber = "354")
@CardRegistration(set = "OTC", collectorNumber = "263")
public class PerpetualTimepiece extends Card {

    public PerpetualTimepiece() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new MillEffect(2, Subjects.you())),
                "{T}: Mill two cards."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(
                        new ExileSelfCost(),
                        PutCardsIntoLibraryEffect.shuffledIn(
                                Subjects.anyNumberOfTargetGraveyardCards(null,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                                .alwaysShuffling(Subjects.you())
                ),
                "{2}, Exile this artifact: Shuffle any number of target cards from your graveyard into your library."
        ));
    }
}
