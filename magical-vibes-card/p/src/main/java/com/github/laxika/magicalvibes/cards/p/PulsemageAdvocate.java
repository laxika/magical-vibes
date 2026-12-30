package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "19")
public class PulsemageAdvocate extends Card {

    public PulsemageAdvocate() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(null,
                                GraveyardSearchScope.OPPONENT_GRAVEYARD, 3).exactly().fromASingleGraveyard()),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                                new CardTypePredicate(CardType.CREATURE))),
                "{T}: Return three target cards from an opponent's graveyard to their hand. Return target creature card from your graveyard to the battlefield."));
    }
}
