package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerShufflesZonesIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "70")
public class StepBetweenWorlds extends Card {

    public StepBetweenWorlds() {
        addSpellEffect(EachPlayerMayEffect.of(Subjects.eachPlayer(),
                "Shuffle your hand and graveyard into your library, then draw seven cards?",
                players -> SequenceEffect.of(
                        EachPlayerShufflesZonesIntoLibraryEffect.handsAndGraveyardsOf(players),
                        new DrawCardEffect(7, players))));
        addSpellEffect(new ExileSpellEffect());

        // Plot {4}{U}{U}
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{4}{U}{U}"))));
    }
}
