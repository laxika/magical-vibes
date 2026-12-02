package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AvatarYangchen;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLA", collectorNumber = "27")
public class TheLegendOfYangchen extends Card {

    public TheLegendOfYangchen() {
        setBackFaceCard(new AvatarYangchen());

        // I — Starting with you, each player chooses up to one permanent with mana value 3 or greater from among
        // permanents your opponents control. Exile those permanents.
        addTrigger(Triggers.chapter(1),
                ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentMinManaValuePredicate(3)),
                                "a permanent with mana value 3 or greater")
                        .startingWith(ChoosePermanentsEffect.FirstChooser.YOU)
                        .eachMayChooseNone(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent."
        )).addTrigger(Triggers.chapter(2), new MayEffect(
                SequenceEffect.of(
                        new DrawCardEffect(3, Subjects.targetPlayer()),
                        new DrawCardEffect(3)),
                "Have target opponent draw three cards?"));

        addTrigger(Triggers.chapter(3), new ExileSelfAndReturnTransformedEffect(true));
    }

    @Override
    public String getBackFaceClassName() {
        return "AvatarYangchen";
    }
}
