package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "242")
public class TendThePests extends Card {

    public TendThePests() {
        addCastingCost(SacrificePermanentCost.creature().trackingPower());
        addSpellEffect(
                CreateTokenEffect.creature("Pest", 1, 1, List.of(CardColor.BLACK, CardColor.GREEN), CardSubtype.PEST)
                        .withAmount(new XValue())
                        .withAbilities(List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new GainLifeEffect(1)))));
    }
}
