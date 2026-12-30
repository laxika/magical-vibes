package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "225")
public class RiseToGlory extends Card {

    public RiseToGlory() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        CardIsAuraPredicate aura = new CardIsAuraPredicate();
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card from your graveyard to the battlefield",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creature),
                        new GraveyardCardPredicateTargetFilter(
                                creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Aura card from your graveyard to the battlefield",
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(aura),
                        new GraveyardCardPredicateTargetFilter(
                                aura, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
        )));
    }
}
