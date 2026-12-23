package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AER", collectorNumber = "90")
@CardRegistration(set = "M3C", collectorNumber = "215")
@CardRegistration(set = "DRC", collectorNumber = "103")
public class LightningRunner extends Card {

    public LightningRunner() {
        addTrigger(Triggers.attacks(), SequenceEffect.of(
                new EnergyCountersEffect(2),
                UnlessPaysEffect.youMayPay(new PayEnergyCost(8),
                        SequenceEffect.of(
                                new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(),
                                        new PermanentIsCreaturePredicate())),
                                new AdditionalCombatPhaseEffect(1)))
                        .withPrompt("Pay {E}{E}{E}{E}{E}{E}{E}{E} to untap all creatures you control and get an additional combat phase?")));
    }
}
