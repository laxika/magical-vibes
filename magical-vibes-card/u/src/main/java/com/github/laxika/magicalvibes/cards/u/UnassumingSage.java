package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "37")
public class UnassumingSage extends Card {

    public UnassumingSage() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), UnlessPaysEffect.youMayPay("{2}", new CreateTokenAttachedToTargetEffect(sorcererRoleToken(), Subjects.source()))
                .withPrompt("Pay {2} to create a Sorcerer Role token?"));
    }

    private static CreateTokenEffect sorcererRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Sorcerer", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(
                        StaticAbility.of(SequenceEffect.of(
                        new StaticBoostEffect(1, 1, Subjects.attachedCreature()),
                        new GrantTriggeredAbilityEffect(
                                new TriggeredAbility(Triggers.attacks(),
                                new ScryEffect(1)),
                                Subjects.attachedCreature())))));
    }
}
