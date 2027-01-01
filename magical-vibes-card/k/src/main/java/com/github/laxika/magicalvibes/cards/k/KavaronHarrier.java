package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "EOE", collectorNumber = "139")
public class KavaronHarrier extends Card {

    public KavaronHarrier() {
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay("{2}", SequenceEffect.of(
                        CreateTokenEffect.colorlessCreature("Robot", 2, 2, CardSubtype.ROBOT)
                                .withTypes(CardType.ARTIFACT).tappedAndAttacking(),
                        new SacrificeCreatedPermanentsAtEndOfCombatEffect())).withPrompt("Pay {2} to create a Robot token?"));
    }
}
