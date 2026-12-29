package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "33")
@CardRegistration(set = "GN3", collectorNumber = "26")
@CardRegistration(set = "C21", collectorNumber = "120")
@CardRegistration(set = "OTC", collectorNumber = "96")
@CardRegistration(set = "SCD", collectorNumber = "47")
public class DiluvianPrimordial extends Card {

    public DiluvianPrimordial() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));

        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        target(new GraveyardCardPredicateTargetFilter(instantOrSorcery, GraveyardSearchScope.OPPONENT_GRAVEYARD), 0, 99)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        CastCardEffect.of(Subjects.anyNumberOfTargetGraveyardCards(
                                        instantOrSorcery, GraveyardSearchScope.OPPONENT_GRAVEYARD))
                                .withoutPayingItsManaCost()
                                .exilingInsteadOfGraveyard()
                                .offeringEach());
    }
}
