package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ClashEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "LRW", collectorNumber = "214")
public class GiltLeafAmbush extends Card {

    public GiltLeafAmbush() {
        // Create two 1/1 green Elf Warrior creature tokens.
        addSpellEffect(
                CreateTokenEffect.creature("Elf Warrior", 1, 1, CardColor.GREEN, CardSubtype.ELF, CardSubtype.WARRIOR)
                        .withAmount(2));

        // Clash with an opponent. If you win, those creatures gain deathtouch until end of turn.
        addSpellEffect(new ClashEffect(
                new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.createdThisResolution())));
    }
}
