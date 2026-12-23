package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;

@CardRegistration(set = "TMT", collectorNumber = "105")
@CardRegistration(set = "TMT", collectorNumber = "237")
public class RaphaelsTechnique extends Card {

    public RaphaelsTechnique() {
        addSneak("{2}{R}");
        addSpellEffect(EachPlayerMayEffect.of(
                Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                "Discard your hand and draw seven cards?",
                players -> SequenceEffect.oneAction(new DiscardHandEffect(players), new DrawCardEffect(7, players))));
    }
}
