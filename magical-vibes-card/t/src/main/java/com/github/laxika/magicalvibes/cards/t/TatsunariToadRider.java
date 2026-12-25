package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NEO", collectorNumber = "123")
public class TatsunariToadRider extends Card {

    private static final PermanentPredicate KEIMI = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentNamedPredicate("Keimi")));
    private static final PermanentPredicate FROG = new PermanentHasSubtypePredicate(CardSubtype.FROG);
    private static final PermanentPredicate FLYING_OR_REACH = new PermanentAnyOfPredicate(List.of(
            new PermanentHasKeywordPredicate(Keyword.FLYING),
            new PermanentHasKeywordPredicate(Keyword.REACH)));

    public TatsunariToadRider() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.ENCHANTMENT)),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new ControlsPermanent(KEIMI))),
                new CreateTokenEffect(
                        CardType.CREATURE, 1, "Keimi", 3, 3,
                        CardColor.BLACK, Set.of(CardColor.BLACK, CardColor.GREEN),
                        List.of(CardSubtype.FROG), Set.of(), Set.of(), false, false,
                        List.of(
                                new TriggeredAbility(Triggers.youCastSpell()
                                                .withFilter(new CardTypePredicate(CardType.ENCHANTMENT)),
                                        new LoseLifeEffect(1, Subjects.eachOpponent(), true))),
                        List.of(), false, false, true, 0, Set.of()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G/U}",
                List.of(
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                                FLYING_OR_REACH, "creatures with flying or reach"), Subjects.source()),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                                FLYING_OR_REACH, "creatures with flying or reach"), Subjects.target())),
                "{1}{G/U}: Tatsunari and target Frog you control can't be blocked this turn except by creatures with flying or reach.",
                new ControlledPermanentPredicateTargetFilter(
                        FROG, "Target must be a Frog you control")));
    }
}
