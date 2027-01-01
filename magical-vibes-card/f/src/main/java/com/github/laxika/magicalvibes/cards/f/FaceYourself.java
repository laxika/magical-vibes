package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "83")
public class FaceYourself extends Card {

    public FaceYourself() {
        // For each creature target player controls, create a token that's a copy of that creature, except it has
        // haste and "At the beginning of the end step, if you don't control a planeswalker, sacrifice this creature."
        TriggeredAbility sacrificeUnlessPlaneswalker = new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new NotCondition(new ControlsPermanent(new PermanentIsPlaneswalkerPredicate()))),
                List.of(new EffectRegistration(new SacrificeSelfEffect())));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(
                CreateTokenCopyOfTargetPermanentEffect.of(Subjects.controlledBy(Subjects.targetPlayer(), new PermanentIsCreaturePredicate()))
                        .except(CopyExceptions.withKeywords(Keyword.HASTE)
                        .alsoWithAbilities(sacrificeUnlessPlaneswalker)));
    }
}
