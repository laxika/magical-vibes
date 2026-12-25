package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetNameEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "152")
public class AwakeningOfVituGhazi extends Card {

    public AwakeningOfVituGhazi() {
        target(TargetFilters.landYouControl())
                .addSpellEffect(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 9))
                .addSpellEffect(new AnimatePermanentsEffect(
                        0, 0,
                        List.of(CardSubtype.ELEMENTAL), Set.of(Keyword.HASTE),
                        null, Set.of(), Subjects.target(), Duration.PERMANENT))
                .addSpellEffect(new GrantStaticEffectToPermanentsEffect(
                        GrantSupertypeEffect.adds(CardSupertype.LEGENDARY), Subjects.target()))
                .addSpellEffect(new SetNameEffect("Vitu-Ghazi", Subjects.target()));
    }
}
