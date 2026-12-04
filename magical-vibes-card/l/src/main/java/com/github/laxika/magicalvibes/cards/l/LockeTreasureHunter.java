package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIC", collectorNumber = "87")
@CardRegistration(set = "FIC", collectorNumber = "177")
@CardRegistration(set = "FIC", collectorNumber = "475")
public class LockeTreasureHunter extends Card {

    public LockeTreasureHunter() {
        // Locke can't be blocked by creatures with greater power.
        addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                new PermanentNotPredicate(new PermanentPowerAtMostSourcePowerPredicate())));

        // Mug — Each player mills a card. If a land card was milled this way, create a Treasure token. Until end of
        // turn, you may cast a spell from among those cards, wherever each of them went (CR 701.17c).
        addTrigger(Triggers.attacks(),
                new MillEffect(1, Subjects.eachPlayer()),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, new CardTypePredicate(CardType.LAND)),
                        CreateTokenEffect.ofTreasureToken(1)),
                AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL))
                        .mayOnlyCast().alsoFromGraveyard().withPlayLimit(1));
    }
}
