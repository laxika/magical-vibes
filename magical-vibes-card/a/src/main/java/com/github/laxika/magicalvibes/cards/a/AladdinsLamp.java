package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import java.util.List;

@CardRegistration(set = "4ED", collectorNumber = "291")
@CardRegistration(set = "SUM", collectorNumber = "231")
@CardRegistration(set = "3ED", collectorNumber = "231")
@CardRegistration(set = "ARN", collectorNumber = "56")
public class AladdinsLamp extends Card {

    public AladdinsLamp() {
        addActivatedAbility(new ActivatedAbility(true, "{X}",
                List.of(RegisterNextDrawReplacementEffect.of(
                        LookAtTopCardsEffect.putOneOnTopRestOnBottomRandom(new XValue()),
                        new DrawCardEffect())),
                "{X}, {T}: The next time you would draw a card this turn, instead look at the top X cards "
                        + "of your library, put all but one of them on the bottom of your library in a "
                        + "random order, then draw a card. X can't be 0.")
                .withMinimumXValue(1));
    }
}
