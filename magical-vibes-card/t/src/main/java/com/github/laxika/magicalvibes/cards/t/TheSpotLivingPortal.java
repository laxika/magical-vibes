package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "153")
@CardRegistration(set = "SPM", collectorNumber = "231")
@CardRegistration(set = "OM1", collectorNumber = "150")
public class TheSpotLivingPortal extends Card {

    public TheSpotLivingPortal() {
        CardPredicate nonlandPermanentCard = new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                new CardNotPredicate(new CardTypePredicate(CardType.LAND))));
        // One ability of two target groups: up to one nonland permanent, up to one nonland permanent card from a
        // graveyard, each exiled with The Spot.
        CardEffect exilePermanent = new ExileTargetPermanentEffect().withSource();
        CardEffect exileCard = ExileCardsEffect.cardsWithSource(Subjects.targetGraveyardCards(nonlandPermanentCard,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1));
        addTrigger(Triggers.enters(ObjectRelation.THIS), exilePermanent, exileCard);
        target(TargetFilters.nonlandPermanent(), 0, 1).bindEffect(exilePermanent);
        target(new GraveyardCardPredicateTargetFilter(nonlandPermanentCard, GraveyardSearchScope.ALL_GRAVEYARDS),
                0, 1).bindEffect(exileCard);

        addTrigger(Triggers.dies(ObjectRelation.THIS),
                PutCardsIntoLibraryEffect.onBottom(Subjects.sourceCard()),
                new ConditionalEffect(new HappenedThisWay(StepKind.PUT_INTO_LIBRARY),
                        new PutCardsIntoHandEffect(Subjects.exiledWithSource())));
    }
}
