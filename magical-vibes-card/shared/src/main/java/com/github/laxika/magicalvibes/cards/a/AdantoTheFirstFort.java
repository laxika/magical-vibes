package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

/**
 * Adanto, the First Fort — back face of Legion's Landing.
 * Legendary Land.
 * {T}: Add {W}.
 * {2}{W}, {T}: Create a 1/1 white Vampire creature token with lifelink.
 */
public class AdantoTheFirstFort extends Card {

    public AdantoTheFirstFort() {
        // {T}: Add {W}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.WHITE));

        // {2}{W}, {T}: Create a 1/1 white Vampire creature token with lifelink.
        addActivatedAbility(new ActivatedAbility(
                true, "{2}{W}",
                List.of(CreateTokenEffect.creature("Vampire", 1, 1, CardColor.WHITE, CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.LIFELINK)),
                "{2}{W}, {T}: Create a 1/1 white Vampire creature token with lifelink."
        ));
    }
}
