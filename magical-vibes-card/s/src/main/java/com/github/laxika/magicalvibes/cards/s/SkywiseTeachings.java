package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DTK", collectorNumber = "79")
@CardRegistration(set = "IMA", collectorNumber = "73")
public class SkywiseTeachings extends Card {

    public SkywiseTeachings() {
        CardNotPredicate noncreatureSpell = new CardNotPredicate(new CardTypePredicate(CardType.CREATURE));
        addTrigger(Triggers.youCastSpell().withFilter(noncreatureSpell),
                UnlessPaysEffect.youMayPay("{1}{U}",
                        CreateTokenEffect.creature("Djinn Monk", 2, 2, CardColor.BLUE,
                                CardSubtype.DJINN, CardSubtype.MONK)
                                .withKeywords(Keyword.FLYING)).withPrompt("Pay {1}{U} to create a 2/2 blue Djinn Monk creature token with flying?"));
    }
}
