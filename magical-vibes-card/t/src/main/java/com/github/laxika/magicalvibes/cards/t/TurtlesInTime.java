package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerShufflesZonesIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "TMT", collectorNumber = "55")
@CardRegistration(set = "TMT", collectorNumber = "263")
@CardRegistration(set = "TMT", collectorNumber = "284")
@CardRegistration(set = "TMT", collectorNumber = "294")
public class TurtlesInTime extends Card {

    public TurtlesInTime() {
        addSpellEffect(ReturnToHandEffect.allPermanentsMatching(new PermanentIsCreaturePredicate()));
        addSpellEffect(EachPlayerMayEffect.of(Subjects.eachPlayer(),
                "Shuffle your hand and graveyard into your library, then draw seven cards?",
                players -> SequenceEffect.of(
                        EachPlayerShufflesZonesIntoLibraryEffect.handsAndGraveyardsOf(players),
                        new DrawCardEffect(7, players))));
        addSpellEffect(new ExileSpellEffect());
    }
}
