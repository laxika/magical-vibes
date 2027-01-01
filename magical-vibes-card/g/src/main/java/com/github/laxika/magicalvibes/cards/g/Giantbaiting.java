package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "SHM", collectorNumber = "207")
@CardRegistration(set = "MM3", collectorNumber = "208")
public class Giantbaiting extends Card {

    public Giantbaiting() {
        // Create a 4/4 red and green Giant Warrior creature token with haste.
        // Exile it at the beginning of the next end step.
        // (Conspire is handled entirely by the casting flow via the Scryfall keyword.)
        addSpellEffect(
                CreateTokenEffect.creature("Giant Warrior", 4, 4, List.of(CardColor.RED, CardColor.GREEN),
                        CardSubtype.GIANT, CardSubtype.WARRIOR)
                        .withKeywords(Keyword.HASTE).exiledAtNextEndStep());
    }
}
