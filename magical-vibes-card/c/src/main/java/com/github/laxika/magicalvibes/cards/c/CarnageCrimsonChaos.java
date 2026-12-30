package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "125")
@CardRegistration(set = "SPM", collectorNumber = "227")
@CardRegistration(set = "OM1", collectorNumber = "133")
public class CarnageCrimsonChaos extends Card {

    public CarnageCrimsonChaos() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardMaxManaValuePredicate(3)))),
                new GrantEffectToTargetEffect(
                        StaticAbility.of(new MustAttackEffect()),
                        Duration.PERMANENT,
                        false,
                        Subjects.returned()),
                new GrantEffectToTargetEffect(
                        new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(), new SacrificeSelfEffect()),
                        Duration.PERMANENT,
                        false,
                        Subjects.returned()));
        addCastingOption(new GraveyardCast(null, "{B}{R}", List.of(), new CardDiscardedThisTurn()));
    }
}
