package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1760")
@CardRegistration(set = "MAR", collectorNumber = "63")
@CardRegistration(set = "AA3", collectorNumber = "8")
@CardRegistration(set = "MH2", collectorNumber = "81")
@CardRegistration(set = "TDC", collectorNumber = "176")
public class DauthiVoidwalker extends Card {

    public DauthiVoidwalker() {
        addStaticEffect(GraveyardExileReplacementEffect.cards(GraveyardExileReplacementEffect.Graveyards.OPPONENTS)
                .with(GraveyardExileReplacementEffect.Rider.VOID_COUNTER));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SacrificeSelfCost(),
                        ChooseCardEffect.announced(
                                Subjects.exiledCards(Subjects.eachOpponent(), new CardHasCounterInExilePredicate(CounterType.VOID)),
                                "an exiled card an opponent owns with a void counter on it"),
                        AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .withoutPayingManaCost()),
                "{T}, Sacrifice Dauthi Voidwalker: Choose an exiled card an opponent owns with a void counter on it. You may play it this turn without paying its mana cost."
        ));
    }
}
