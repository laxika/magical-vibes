package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongOwnedCommanders;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;

@CardRegistration(set = "VOC", collectorNumber = "24")
@CardRegistration(set = "VOC", collectorNumber = "62")
public class ImposingGrandeur extends Card {

    public ImposingGrandeur() {
        addSpellEffect(EachPlayerMayEffect.of(
                Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                "Discard your hand and draw cards?",
                players -> SequenceEffect.oneAction(new DiscardHandEffect(players),
                        DrawCardEffect.eachEvaluatedFor(new GreatestManaValueAmongOwnedCommanders(), players))));
    }
}
