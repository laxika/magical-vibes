package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "SNC", collectorNumber = "246")
@CardRegistration(set = "SLD", collectorNumber = "1772")
@CardRegistration(set = "OTP", collectorNumber = "64")
public class UnlicensedHearse extends Card {

    public UnlicensedHearse() {
        CardsExiledWithSource exiledCards = new CardsExiledWithSource();
        addStaticEffect(new SetPowerToughnessToAmountEffect(exiledCards, exiledCards));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(ExileCardsEffect.cardsWithSource(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard())),
                "{T}: Exile up to two target cards from a single graveyard."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(2), AnimatePermanentsEffect.crew()),
                "Crew 2"
        ));
    }
}
