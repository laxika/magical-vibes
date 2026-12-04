package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NEC", collectorNumber = "22")
@CardRegistration(set = "NEC", collectorNumber = "62")
public class SmokeSpiritsAid extends Card {

    public SmokeSpiritsAid() {
        targetUpTo(new XValue(), TargetFilters.creature(), 100)
                .addSpellEffect(new CreateTokenAttachedToTargetEffect(smokeBlessingToken(), PlayerRelation.ANY));
    }

    private static CreateTokenEffect smokeBlessingToken() {
        return new CreateTokenEffect(
                CardType.ENCHANTMENT,
                1,
                "Smoke Blessing",
                0,
                0,
                CardColor.RED,
                null,
                List.of(CardSubtype.AURA),
                Set.of(),
                Set.of(),
                false,
                false,
                List.of(
                        new TriggeredAbility(Triggers.dies(ObjectRelation.ENCHANTED), SequenceEffect.of(
                                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 1).byTriggeringPermanent(),
                                CreateTokenEffect.ofTreasureToken(1)))),
                List.of(),
                false,
                false,
                false,
                0,
                Set.of()).withTokenTargetFilter(TargetFilters.creature());
    }
}
