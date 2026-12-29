package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.TargetCardsManaValueSum;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "AFC", collectorNumber = "42")
public class SongOfInspiration extends Card {

    public SongOfInspiration() {
        PutCardsIntoHandEffect returnCards =
                new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardIsPermanentPredicate(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2));

        addSpellEffect(RollD20Effect.withAddedAmount(
                new TargetCardsManaValueSum(true),
                returnCards,
                // Life gain is evaluated while the cards are still in the graveyard, so only
                // targets that are still there (and are thus returned) count.
                SequenceEffect.of(
                        new GainLifeEffect(new TargetCardsManaValueSum(true)),
                        returnCards)));
    }
}
