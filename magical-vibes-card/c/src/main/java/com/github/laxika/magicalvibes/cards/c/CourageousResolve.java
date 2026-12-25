package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.ControllerLifeAtMost;
import com.github.laxika.magicalvibes.model.effect.CantLoseGameEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "LTC", collectorNumber = "506")
@CardRegistration(set = "LTC", collectorNumber = "550")
public class CourageousResolve extends Card {

    public CourageousResolve() {
        target(TargetFilters.creatureYouControl(), 0, 1)
                .addSpellEffect(GrantEffectToTargetEffect.untilEndOfTurn(
                        StaticAbility.of(ProtectionFromPlayersEffect.fromEachOpponent())));
        addSpellEffect(new DrawCardEffect());
        addSpellEffect(new ConditionalEffect(new ControllerLifeAtMost(5),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(new PlayersCantLoseLifeEffect(Subjects.you()))));
        addSpellEffect(new ConditionalEffect(new ControllerLifeAtMost(5),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantLoseGameEffect())));
    }
}
