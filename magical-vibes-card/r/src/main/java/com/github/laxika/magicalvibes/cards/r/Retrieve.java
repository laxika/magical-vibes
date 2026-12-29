package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "215")
@CardRegistration(set = "DBL", collectorNumber = "482")
public class Retrieve extends Card {

    public Retrieve() {
        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        CardPredicate noncreaturePermanent = new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))));

        addSpellEffect(new PutCardsIntoHandEffect(Subjects.upToOneTargetGraveyardCardForEach(
                List.of(creature, noncreaturePermanent), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addSpellEffect(new ExileSpellEffect());
    }
}
