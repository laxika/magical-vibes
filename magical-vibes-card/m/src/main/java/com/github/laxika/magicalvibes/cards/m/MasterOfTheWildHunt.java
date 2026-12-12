package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "M10", collectorNumber = "191")
@CardRegistration(set = "A25", collectorNumber = "181")
@CardRegistration(set = "SLD", collectorNumber = "1249")
public class MasterOfTheWildHunt extends Card {

    public MasterOfTheWildHunt() {
        // At the beginning of your upkeep, create a 2/2 green Wolf creature token.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new CreateTokenEffect(
                "Wolf", 2, 2, CardColor.GREEN,
                List.of(CardSubtype.WOLF),
                Set.of(), Set.of()
        ));

        // {T}: Tap all untapped Wolf creatures you control. Each Wolf tapped this way deals damage equal to its power
        // to target creature, all at once. That creature deals damage equal to its power, read after that damage,
        // divided as its controller chooses among any number of those Wolves as the ability resolves (its rulings).
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(new TapPermanentsEffect(Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentHasSubtypePredicate(CardSubtype.WOLF),
                                new PermanentNotPredicate(new PermanentIsTappedPredicate()))))),
                        DealDamageEffect.toTargetCreature(new SourcePower()).dealtBy(Subjects.thisWay(StepKind.TAP)),
                        DealDamageEffect.toEach(Subjects.thisWay(StepKind.TAP), new SourcePower())
                                .dealtBy(Subjects.target())
                                .dividedAsChosenBy(Subjects.controllerOf(Subjects.target()))),
                "{T}: Tap all untapped Wolf creatures you control. Each Wolf tapped this way deals damage equal to its power to target creature. That creature deals damage equal to its power divided as its controller chooses among any number of those Wolves.",
                TargetFilters.creature()
        ));
    }
}
