package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "WHO", collectorNumber = "112")
@CardRegistration(set = "WHO", collectorNumber = "401")
@CardRegistration(set = "WHO", collectorNumber = "717")
@CardRegistration(set = "WHO", collectorNumber = "992")
public class AlistairTheBrigadier extends Card {

    public AlistairTheBrigadier() {
        // Whenever you cast a historic spell, create a 1/1 white Soldier creature token.
        addTrigger(Triggers.youCastSpell().withFilter(new CardIsHistoricPredicate()),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER));

        // Whenever Alistair attacks, you may pay {8}. If you do, creatures you control get +X/+X
        // until end of turn, where X is the number of historic permanents you control.
        PermanentCount historicPermanents = new PermanentCount(
                new PermanentIsHistoricPredicate(), CountScope.CONTROLLER);
        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay("{8}", BoostEffect.creaturesYouControl(historicPermanents, historicPermanents))
                .withPrompt("Pay {8} to boost creatures you control?"));
    }
}
