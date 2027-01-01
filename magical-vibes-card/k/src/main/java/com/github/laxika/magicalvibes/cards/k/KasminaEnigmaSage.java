package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.ShareLoyaltyAbilitiesWithOtherPlaneswalkersEffect;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "196")
public class KasminaEnigmaSage extends Card {

    public KasminaEnigmaSage() {
        ActivatedAbility scryAbility = new ActivatedAbility(
                +2,
                List.of(new ScryEffect(1)),
                "+2: Scry 1."
        );
        ActivatedAbility fractalAbility = ActivatedAbility.variableLoyaltyAbility(
                List.of(
                        CreateTokenEffect.creature("Fractal", 0, 0, List.of(CardColor.GREEN, CardColor.BLUE), CardSubtype.FRACTAL),
                        new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                                new XValue())),
                "−X: Create a 0/0 green and blue Fractal creature token. Put X +1/+1 counters on it.",
                null
        );
        ActivatedAbility searchAbility = new ActivatedAbility(
                -8,
                List.of(new SearchLibraryEffect(new CardAllOfPredicate(List.of(
                                new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.INSTANT),
                                        new CardTypePredicate(CardType.SORCERY))),
                                new CardSharesColorWithPermanentsPredicate(Subjects.source()))),
                        LibrarySearchDestination.EXILE),
                        CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).withoutPayingItsManaCost()),
                "−8: Search your library for an instant or sorcery card that shares a color with this planeswalker, "
                        + "exile that card, then shuffle. You may cast that card without paying its mana cost."
        );

        addActivatedAbility(scryAbility);
        addActivatedAbility(fractalAbility);
        addActivatedAbility(searchAbility);

        addStaticEffect(new ShareLoyaltyAbilitiesWithOtherPlaneswalkersEffect());
    }
}
