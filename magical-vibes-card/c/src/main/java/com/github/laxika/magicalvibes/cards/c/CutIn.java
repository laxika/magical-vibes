package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.condition.SourceMatchesPermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "125")
public class CutIn extends Card {

    public CutIn() {
        setAllowSharedTargets(true);
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(4));
        target(TargetFilters.creatureYouControl(), 0, 1)
                .addSpellEffect(new CreateTokenAttachedToTargetEffect(youngHeroRoleToken()));
    }

    private static CreateTokenEffect youngHeroRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Young Hero", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(
                        StaticAbility.of(new GrantTriggeredAbilityEffect(
                        new TriggeredAbility(Triggers.attacks(),
                                TriggerOptions.DEFAULT.withInterveningIf(
                                        new SourceMatchesPermanentPredicate(new PermanentToughnessAtMostPredicate(3))),
                                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                        Subjects.attachedCreature()))));
    }
}
