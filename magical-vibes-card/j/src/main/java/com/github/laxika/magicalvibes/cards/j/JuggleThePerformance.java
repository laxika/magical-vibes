package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetualAnyManaTypeToCastSelfEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerDirection;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "YMKM", collectorNumber = "25")
public class JuggleThePerformance extends Card {

    public JuggleThePerformance() {
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(ConjureCardsEffect.duplicatesOfRandomLibraryCards(PlayerDirection.RIGHT,
                        ConjureDestination.intoHand())
                .times(7)
                .conjuredBy(Subjects.eachPlayer())
                .withAbilities(List.of(StaticAbility.of(List.of(new PerpetualAnyManaTypeToCastSelfEffect())))));
    }
}
