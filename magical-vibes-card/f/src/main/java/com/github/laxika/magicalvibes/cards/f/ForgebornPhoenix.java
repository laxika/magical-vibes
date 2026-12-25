package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;

@CardRegistration(set = "YNEO", collectorNumber = "23")
public class ForgebornPhoenix extends Card {

    public ForgebornPhoenix() {
        addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()));
        addStaticEffect(new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source(),
                Duration.WHILE_ATTACHED));

        var returnTrigger = new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped();
        var returnAbility = new TriggeredAbility(new TriggerCondition(Triggers.creatureYouControlDealsCombatDamage()
                .to(Recipient.playerOr(DamagedPlayer.ANY, new PermanentIsPlaneswalkerPredicate()))
                .withFilter(new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(), new PermanentIsEquippedPredicate()))),
                        AbilityZones.GRAVEYARD),
                returnTrigger);
        // "It": the card the dying Phoenix or equipped creature became in the graveyard (CR 400.7e).
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                new PerpetuallyGrantAbilitiesEffect(Subjects.sourceCard(), List.of(returnAbility)));
        addTrigger(Triggers.creatureDies(ObjectRelation.EQUIPPED),
                new PerpetuallyGrantAbilitiesEffect(Subjects.triggeringCards(), List.of(returnAbility)));

        var reconfigureTarget = TargetPredicates.permanents(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentControlledBySourceControllerPredicate())));
        addActivatedAbility(new ActivatedAbility(false, "{R}",
                List.of(EquipEffect.reconfigure(reconfigureTarget)),
                "Reconfigure {R}", TargetFilters.creatureYouControl(), null, null,
                ActivationTimingRestriction.SORCERY_SPEED));
        addActivatedAbility(new ActivatedAbility(false, "{R}",
                List.of(UnattachEquipmentEffect.source()),
                "Reconfigure {R} (unattach)", ActivationTimingRestriction.SORCERY_SPEED));
    }
}
