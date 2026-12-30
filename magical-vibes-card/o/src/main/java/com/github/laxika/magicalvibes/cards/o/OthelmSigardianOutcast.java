package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "346")
@CardRegistration(set = "SLX", collectorNumber = "6")
public class OthelmSigardianOutcast extends Card {

    public OthelmSigardianOutcast() {
        // {2}, {T}: Choose target creature card in your graveyard that was put there from the
        // battlefield this turn. Return it to the battlefield tapped.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD))))
                        .enteringTapped()),
                "{2}, {T}: Choose target creature card in your graveyard that was put there from the battlefield this turn. Return it to the battlefield tapped."
        ));
    }
}
