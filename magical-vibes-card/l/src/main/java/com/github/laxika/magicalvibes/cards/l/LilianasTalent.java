package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOC", collectorNumber = "76")
@CardRegistration(set = "MOC", collectorNumber = "84")
public class LilianasTalent extends Card {

    public LilianasTalent() {
        target(new PermanentPredicateTargetFilter(
                new PermanentIsPlaneswalkerPredicate(),
                "Target must be a planeswalker"));

        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        -8,
                        List.of(ReturnCardFromGraveyardEffect.builder()
                                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                                .filter(new CardTypePredicate(CardType.CREATURE))
                                .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                                .returnAll(true)
                                .build()),
                        "-8: Put all creature cards from all graveyards onto the battlefield under your control."),
                Subjects.attached(),
                new PermanentIsPlaneswalkerPredicate()));

        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE)
                        .to(Recipient.permanent(ObjectRelation.ENCHANTED, new PermanentIsPlaneswalkerPredicate())),
                new DestroyTargetPermanentEffect(Subjects.triggering()));
    }
}
