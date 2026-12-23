package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControllerActivatedArtifactAbilityThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NEO", collectorNumber = "84")
@CardRegistration(set = "MKC", collectorNumber = "120")
public class TezzeretBetrayerOfFlesh extends Card {

    private static final String EMBLEM_TEXT =
            "Whenever an artifact you control becomes tapped, draw a card.";

    public TezzeretBetrayerOfFlesh() {
        addStaticEffect(new ReduceActivatedAbilityCostEffect(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentControlledBySourceControllerPredicate(),
                        new PermanentNotPredicate(new ControllerActivatedArtifactAbilityThisTurnPredicate()))),
                2));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        new DrawCardEffect(2),
                        UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(new CardTypePredicate(CardType.ARTIFACT), "artifact"),
                new DiscardEffect(2, Subjects.you()))),
                "+1: Draw two cards. Then discard two cards unless you discard an artifact card."
        ));

        AnimatePermanentsEffect animateArtifact = new AnimatePermanentsEffect(
                null, null, List.of(), Set.of(), null, Set.of(CardType.CREATURE),
                Subjects.target(), Duration.PERMANENT, null).asArtifactCreature();
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        animateArtifact,
                        new ConditionalEffect(
                                new NotCondition(new TargetPermanentMatches(
                                        new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))),
                                new AnimatePermanentsEffect(
                                        4, 4, List.of(), Set.of(), null, Set.of(),
                                        Subjects.target(), Duration.PERMANENT).asArtifactCreature())),
                "−2: Target artifact becomes an artifact creature. If it isn't a Vehicle, it has base power and toughness 4/4.",
                TargetFilters.artifact()
        ));

        addActivatedAbility(new ActivatedAbility(
                -6,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.permanentYouControlBecomesTapped().withFilter(Triggers.ARTIFACT),
                                new DrawCardEffect(1)),
                        EMBLEM_TEXT)),
                "−6: You get an emblem with \"" + EMBLEM_TEXT + "\""
        ));
    }
}
