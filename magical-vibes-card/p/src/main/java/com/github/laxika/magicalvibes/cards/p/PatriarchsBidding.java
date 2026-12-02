package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "161")
@CardRegistration(set = "MH2", collectorNumber = "275")
public class PatriarchsBidding extends Card {

    public PatriarchsBidding() {
        addSpellEffect(ChooseCreatureTypeAtResolutionEffect.each(Subjects.eachPlayer()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsInGraveyards(Subjects.eachPlayer(),
                new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                        new CardHasTypeChosenThisResolutionPredicate()))), false, null, null));
    }
}
