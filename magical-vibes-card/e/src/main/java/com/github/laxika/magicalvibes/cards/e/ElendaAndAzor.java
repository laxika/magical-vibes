package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOC", collectorNumber = "6")
@CardRegistration(set = "MOC", collectorNumber = "90")
public class ElendaAndAzor extends Card {

    public ElendaAndAzor() {
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));

        addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPayX("{X}{W}{U}{B}", new DrawCardEffect(new XValue())));
        addTrigger(Triggers.endStep(ActivePlayer.ANY), UnlessPaysEffect.youMayPayLife(4,
                CreateTokenEffect.creature("Vampire Knight", 1, 1, CardColor.BLACK,
                        CardSubtype.VAMPIRE, CardSubtype.KNIGHT)
                        .withAmount(new CardsDrawnThisTurn()).withKeywords(Keyword.LIFELINK)).withPrompt("Pay 4 life to create Vampire Knight tokens?"));
    }
}
