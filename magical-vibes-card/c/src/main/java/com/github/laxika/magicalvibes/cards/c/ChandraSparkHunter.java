package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DFT", collectorNumber = "116")
public class ChandraSparkHunter extends Card {

    public ChandraSparkHunter() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.VEHICLE),
                        new PermanentControlledBySourceControllerPredicate()
                )),
                "Target must be a Vehicle you control"), 0, 1)
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), new AnimatePermanentsEffect(
                        null, null, List.of(), Set.of(Keyword.HASTE), null, Set.of(CardType.CREATURE),
                        Subjects.target(), Duration.UNTIL_END_OF_TURN, null).asArtifactCreature());

        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(new MayEffect(
                        new ChooseOneEffect(List.of(
                                new ChooseOneEffect.ChooseOneOption(
                                        "Sacrifice an artifact. If you do, draw a card",
                                        SequenceEffect.of(
                                                new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.you()),
                                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                                        new DrawCardEffect(1)))),
                                new ChooseOneEffect.ChooseOneOption(
                                        "Discard a card. If you do, draw a card",
                                        SequenceEffect.of(
                                                new DiscardEffect(1, Subjects.you()),
                                                new ConditionalEffect(HappenedThisWay.discarded(),
                                                        new DrawCardEffect(1))))
                        )),
                        "You may sacrifice an artifact or discard a card.")),
                "+2: You may sacrifice an artifact or discard a card. If you do, draw a card."
        ));

        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new CreateTokenEffect(
                        CardType.ARTIFACT,
                        1,
                        "Vehicle",
                        3,
                        2,
                        null,
                        null,
                        List.of(CardSubtype.VEHICLE),
                        Set.of(),
                        Set.of(),
                        false,
                        false,
                        List.of(),
                        List.of(new ActivatedAbility(
                                false,
                                null,
                                List.of(new CrewCost(1), AnimatePermanentsEffect.crew()),
                                "Crew 1")),
                        false,
                        false,
                        false,
                        0,
                        Set.of()
                )),
                "0: Create a 3/2 colorless Vehicle artifact token with crew 1."
        ));

        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.enters(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL),
                                DealDamageEffect.toAnyTarget(3)),
                        "Whenever an artifact you control enters, this emblem deals 3 damage to any target.")),
                "−7: You get an emblem with \"Whenever an artifact you control enters, this emblem deals "
                        + "3 damage to any target.\""
        ));
    }
}
