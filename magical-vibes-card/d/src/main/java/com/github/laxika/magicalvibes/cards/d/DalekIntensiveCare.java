package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WHO", collectorNumber = "577")
public class DalekIntensiveCare extends Card {

    public DalekIntensiveCare() {
        CreateTokenEffect dalekToken = new CreateTokenEffect(
                CardType.CREATURE, 1, "Dalek", 3, 3, CardColor.BLACK, null,
                List.of(CardSubtype.DALEK), Set.of(Keyword.MENACE), Set.of(CardType.ARTIFACT),
                false, false, List.of(), List.of(), false, false, false, 0,
                Set.of(Keyword.HASTE));
        var nonDalekCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.DALEK))));
        var intensiveCare = SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), nonDalekCreature),
                        "a non-Dalek creature you control"),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.exiled(), dalekToken));

        addTrigger(Triggers.planeswalkToThis(), intensiveCare);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), intensiveCare);

        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.DALEK))),
                "Target must be a Dalek you control"));
        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.chaosEnsues(),
                        DealDamageEffect.toTargetPermanentOfGroup(1, new SourcePower()).dealtBy(Subjects.target(0)));
    }
}
