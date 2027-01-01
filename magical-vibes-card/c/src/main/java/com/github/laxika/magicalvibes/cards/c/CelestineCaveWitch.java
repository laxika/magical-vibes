package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MB1", collectorNumber = "37")
public class CelestineCaveWitch extends Card {

    public CelestineCaveWitch() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Insect", 1, 1, CardColor.BLACK, CardSubtype.INSECT).withAmount(2));
        addTrigger(Triggers.attacks(), new ConditionalEffect(
                Conditions.controlsAtLeast(1, new PermanentHasSubtypePredicate(CardSubtype.INSECT)),
                new MayEffect(
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, new PermanentHasSubtypePredicate(CardSubtype.INSECT), Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(
                                        CreateTokenAttachedToTargetEffect.attachedToPlayer(
                                                curseToken(), Subjects.defendingPlayer())))),
                        "Sacrifice an Insect?")));
    }

    private static CreateTokenEffect curseToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Curse", List.of(CardColor.BLACK),
                CardSubtype.AURA, CardSubtype.CURSE)
                .withAbilities(List.of(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                        new LoseLifeEffect(1, Subjects.you()))));
    }
}
