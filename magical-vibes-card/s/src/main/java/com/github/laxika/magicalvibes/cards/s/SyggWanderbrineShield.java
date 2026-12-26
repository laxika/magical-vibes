package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.EnumSet;

/** Back face of {@link SyggWanderwineWisdom}. */
public class SyggWanderbrineShield extends Card {

    public SyggWanderbrineShield() {
        addStaticEffect(new CantBeBlockedEffect());

        // Whenever this creature transforms into Sygg, Wanderbrine Shield, target creature you control
        // gains protection from each color until your next turn.
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.transformsToBackFace(ObjectRelation.THIS),
                        new GrantEffectToTargetEffect(
                                StaticAbility.of(new ProtectionFromColorsEffect(EnumSet.allOf(CardColor.class))),
                                Duration.UNTIL_YOUR_NEXT_TURN, false));

        // At the beginning of your first main phase, you may pay {U}. If you do, transform Sygg.
        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{U}", new TransformSelfEffect()).withPrompt("Pay {U} to transform Sygg?"));
    }
}
