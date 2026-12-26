package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "168")
public class SigilOfMyrkul extends Card {

    public SigilOfMyrkul() {
        PermanentPredicate creatureYouControl = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate()));

        Condition fourCreatureCards =
                Conditions.cardsInGraveyardAtLeast(4, new CardTypePredicate(CardType.CREATURE));

        // "When you do, if ...": the reflexive ability triggers only if the condition holds, and checks it again as it
        // resolves (CR 603.4).
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                new MillEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.atLeast(StepKind.MILL, 1),
                        new ConditionalEffect(fourCreatureCards,
                                new QueueReflexiveAbilityEffect(new ConditionalEffect(fourCreatureCards,
                                        SequenceEffect.of(
                                                PutCountersEffect.withTargetRestriction(
                                                        CounterType.PLUS_ONE_PLUS_ONE, 1, creatureYouControl),
                                                new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.target(),
                                                        creatureYouControl)))))));
    }
}
