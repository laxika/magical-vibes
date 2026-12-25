package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "CHK", collectorNumber = "8")
@CardRegistration(set = "EMA", collectorNumber = "7")
public class EightAndAHalfTails extends Card {

    public EightAndAHalfTails() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{W}",
                List.of(GrantEffectToTargetEffect.untilEndOfTurn(StaticAbility.of(
                        new ProtectionFromColorsEffect(Set.of(CardColor.WHITE)))).onAnyPermanent()),
                "{1}{W}: Target permanent you control gains protection from white until end of turn.",
                TargetFilters.permanentYouControl()
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(BecomeColorsEffect.of(CardColor.WHITE, Subjects.target(), Duration.UNTIL_END_OF_TURN).orTargetSpell()),
                "{1}: Target spell or permanent becomes white until end of turn."
        ));
    }
}
