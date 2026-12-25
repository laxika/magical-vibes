package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "TLA", collectorNumber = "143")
public class JetsBrainwashing extends Card {

    public JetsBrainwashing() {
        addStaticEffect(new KickerEffect("{3}"));
        target(TargetFilters.creature())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()))
                .addSpellEffect(new ConditionalEffect(new Kicked(),
                        new GainControlOfTargetEffect(Duration.UNTIL_END_OF_TURN)))
                .addSpellEffect(new ConditionalEffect(new Kicked(),
                        new UntapPermanentsEffect(Subjects.target())))
                .addSpellEffect(new ConditionalEffect(new Kicked(),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.target())));
        addSpellEffect(CreateTokenEffect.ofClueToken(1).withInvestigate(false));
    }
}
