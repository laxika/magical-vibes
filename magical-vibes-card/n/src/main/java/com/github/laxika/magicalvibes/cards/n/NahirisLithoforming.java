package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterPermanentsOfTypesTappedEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayAdditionalLandsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "ZNR", collectorNumber = "151")
public class NahirisLithoforming extends Card {

    public NahirisLithoforming() {
        addSpellEffect(new SacrificePermanentsEffect(
                new XValue(), new PermanentIsLandPredicate(), Subjects.you()));
        addSpellEffect(new DrawCardEffect(new AmountThisWay(StepKind.SACRIFICE)));
        addSpellEffect(new PlayAdditionalLandsEffect(new XValue()));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                EnterPermanentsOfTypesTappedEffect.matching(new PermanentIsLandPredicate(), Subjects.you())));
    }
}
