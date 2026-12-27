package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

@CardRegistration(set = "ATQ", collectorNumber = "14")
@CardRegistration(set = "ME4", collectorNumber = "69")
public class TransmuteArtifact extends Card {

    public TransmuteArtifact() {
        // Sacrifice an artifact. If you do, search your library for an artifact card.
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.you()));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.sacrificed(), new SearchLibraryEffect(
                new CardTypePredicate(CardType.ARTIFACT), LibrarySearchDestination.REVEAL_ONLY, null, false)));
        // If that card's mana value is less than or equal to the sacrificed artifact's mana value, put it onto the
        // battlefield.
        CardPredicate atMostSacrificed = new CardManaValueAtMostAmountPredicate(AmountThisWay.sacrificedManaValue());
        addSpellEffect(new ConditionalEffect(HappenedThisWay.toACard(StepKind.SEARCH, atMostSacrificed),
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay())));
        // If it's greater, you may pay {X}, where X is the difference. If you do, put it onto the battlefield. If you
        // don't, put it into its owner's graveyard.
        addSpellEffect(new ConditionalEffect(
                HappenedThisWay.toACard(StepKind.SEARCH, new CardNotPredicate(atMostSacrificed)),
                UnlessPaysEffect.unlessYouPay(
                                PayManaCost.withGenericIncrease("{0}", new Sum(AmountThisWay.searchedManaValue(),
                                        new Scaled(AmountThisWay.sacrificedManaValue(), -1))),
                                new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.foundThisWay()))
                        .ifPaid(new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay()))));
        // Then shuffle.
        addSpellEffect(new ConditionalEffect(HappenedThisWay.sacrificed(), new ShuffleLibraryEffect(false)));
    }
}
