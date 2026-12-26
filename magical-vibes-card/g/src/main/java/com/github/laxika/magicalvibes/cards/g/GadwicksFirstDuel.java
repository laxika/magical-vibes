package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WOE", collectorNumber = "51")
public class GadwicksFirstDuel extends Card {

    public GadwicksFirstDuel() {
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(1),
                        new CreateTokenAttachedToTargetEffect(cursedRoleToken(), PlayerRelation.ANY));
        addTrigger(Triggers.chapter(2), new ScryEffect(2));
        addTrigger(Triggers.chapter(3), RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                CardPredicateUtils.instantOrSorceryWithManaValueAtMost(3), List.of(new CopyTriggeringSpellEffect())));
    }

    private static CreateTokenEffect cursedRoleToken() {
        return new CreateTokenEffect(
                CardType.ENCHANTMENT,
                1,
                "Cursed",
                0,
                0,
                null,
                null,
                List.of(CardSubtype.AURA, CardSubtype.ROLE),
                Set.of(),
                Set.of(),
                false,
                false,
                List.of(StaticAbility.of(new SetBasePowerToughnessEffect(1, 1, Subjects.attachedCreature()))),
                List.of(),
                false,
                false,
                false,
                0,
                Set.<Keyword>of());
    }
}
