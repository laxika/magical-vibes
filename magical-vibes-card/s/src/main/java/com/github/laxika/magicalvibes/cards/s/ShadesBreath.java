package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "167")
public class ShadesBreath extends Card {

    public ShadesBreath() {
        addSpellEffect(BecomeColorsEffect.of(CardColor.BLACK, Subjects.creaturesYouControl(), Duration.UNTIL_END_OF_TURN));
        addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.SHADE),
                Subjects.creaturesYouControl()));
        addSpellEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false,
                        "{B}",
                        List.of(BoostEffect.self(1, 1)),
                        "{B}: This creature gets +1/+1 until end of turn."
                ),
                Subjects.otherCreaturesYouControl(),
                null,
                Duration.UNTIL_END_OF_TURN
        ));
    }
}
