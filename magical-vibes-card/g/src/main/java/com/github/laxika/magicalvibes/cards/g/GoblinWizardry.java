package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "M21", collectorNumber = "148")
public class GoblinWizardry extends Card {

    public GoblinWizardry() {
        CreateTokenEffect goblinWizardToken =
                CreateTokenEffect.creature("Goblin Wizard", 1, 1, CardColor.RED, CardSubtype.GOBLIN, CardSubtype.WIZARD)
                        .withAmount(2).withKeywords(Keyword.PROWESS);

        addSpellEffect(goblinWizardToken);
    }
}
