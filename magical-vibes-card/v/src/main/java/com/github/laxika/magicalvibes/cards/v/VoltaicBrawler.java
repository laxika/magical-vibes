package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KLD", collectorNumber = "189")
@CardRegistration(set = "KLR", collectorNumber = "213")
public class VoltaicBrawler extends Card {

    public VoltaicBrawler() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EnergyCountersEffect(2));

        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay(new PayEnergyCost(1),
                SequenceEffect.of(
                        BoostEffect.self(1, 1),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())))
                .withPrompt("Pay {E} to give Voltaic Brawler +1/+1 and trample until end of turn?"));
    }
}
