package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "M21", collectorNumber = "148")
public class GoblinWizardry extends Card {

    public GoblinWizardry() {
        CreateTokenEffect goblinWizardToken = new CreateTokenEffect(
                CardType.CREATURE, 2, "Goblin Wizard", 1, 1,
                CardColor.RED, null, List.of(CardSubtype.GOBLIN, CardSubtype.WIZARD),
                Set.of(Keyword.PROWESS), Set.of(), false, false, List.of(), List.of(),
                false, false, false, 0, Set.of());

        addSpellEffect(goblinWizardToken);
    }
}
