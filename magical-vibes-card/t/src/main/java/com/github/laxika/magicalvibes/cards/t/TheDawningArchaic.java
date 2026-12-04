package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "1")
public class TheDawningArchaic extends Card {

    public TheDawningArchaic() {
        // This spell costs {1} less to cast for each instant and sorcery card in your graveyard.
        addStaticEffect(new ReduceOwnCastCostEffect(
                new CardsInGraveyard(
                        new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY))),
                        CountScope.CONTROLLER)));

        // Whenever The Dawning Archaic attacks, you may cast target instant or sorcery card from your
        // graveyard without paying its mana cost. If that spell would be put into your graveyard,
        // exile it instead.
        addTrigger(Triggers.attacks(), CastCardEffect.of(Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard());
    }
}
