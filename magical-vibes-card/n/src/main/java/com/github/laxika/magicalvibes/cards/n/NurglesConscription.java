package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "40K", collectorNumber = "44")
public class NurglesConscription extends Card {

    public NurglesConscription() {
        CardSubject.TargetGraveyardCards target = Subjects.targetCard(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.OPPONENT_GRAVEYARD);
        addSpellEffect(new PutCardsOntoBattlefieldEffect(target).underControlOf(Subjects.you()).enteringTapped());
        addSpellEffect(ExileCardsEffect.cards(Subjects.cardsInGraveyards(Subjects.ownersOf(target), null)));
    }
}
