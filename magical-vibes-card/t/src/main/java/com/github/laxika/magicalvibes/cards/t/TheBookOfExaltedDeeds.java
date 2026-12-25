package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantLoseGameEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "AFR", collectorNumber = "4")
public class TheBookOfExaltedDeeds extends Card {

    public TheBookOfExaltedDeeds() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.lifeGainedThisTurnAtLeast(3)),
                new CreateTokenEffect("Angel", 3, 3, CardColor.WHITE,
                        List.of(CardSubtype.ANGEL), Set.of(Keyword.FLYING), Set.of()));

        var angel = new PermanentHasSubtypePredicate(CardSubtype.ANGEL);
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}{W}{W}",
                List.of(
                        new ExileSelfCost(),
                        PutCountersEffect.withTargetRestriction(CounterType.ENLIGHTENED, 1, angel),
                        new GrantEffectToTargetEffect(StaticAbility.of(new CantLoseGameEffect()), Duration.PERMANENT, false)
                ),
                "{W}{W}{W}, {T}, Exile The Book of Exalted Deeds: Put an enlightened counter on target Angel. "
                        + "It gains \"You can't lose the game and your opponents can't win the game.\" "
                        + "Activate only as a sorcery.",
                new PermanentPredicateTargetFilter(angel, "Target must be an Angel"),
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
