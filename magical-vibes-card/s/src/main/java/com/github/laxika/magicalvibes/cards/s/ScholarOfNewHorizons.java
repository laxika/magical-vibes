package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "252")
@CardRegistration(set = "BRC", collectorNumber = "6")
@CardRegistration(set = "BRC", collectorNumber = "53")
public class ScholarOfNewHorizons extends Card {

    public ScholarOfNewHorizons() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1)));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new RemoveCounterFromControlledPermanentCost(),
                        new SearchLibraryEffect(
                                new CardSubtypePredicate(CardSubtype.PLAINS),
                                LibrarySearchDestination.REVEAL_ONLY, null, false),
                        new ConditionalEffect(
                                new AllOf(List.of(HappenedThisWay.searched(),
                                        Conditions.anOpponentHasMore(PermanentCount.landsYouControl()))),
                                new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay(), true),
                                        "Put the revealed card onto the battlefield tapped?")),
                        new PutCardsIntoHandEffect(Subjects.foundThisWay()),
                        new ShuffleLibraryEffect(false)
                ),
                "{T}, Remove a counter from a permanent you control: Search your library for a Plains card and reveal it. "
                        + "If an opponent controls more lands than you, you may put that card onto the battlefield tapped. "
                        + "If you don't put the card onto the battlefield, put it into your hand. Then shuffle."
        ));
    }
}
