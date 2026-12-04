package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "MH2", collectorNumber = "83")
public class EchoingReturn extends Card {

    public EchoingReturn() {
        // Return target creature card and all other cards with the same name as that card from your graveyard to
        // your hand.
        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        addSpellEffect(DeclareTargetEffect.of(
                TargetPredicates.graveyardCards(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsInYourGraveyardSharingNameWith(
                Subjects.targetCard(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))));
    }
}
