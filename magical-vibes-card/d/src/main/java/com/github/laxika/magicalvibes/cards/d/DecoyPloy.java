package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "94")
public class DecoyPloy extends Card {

    public DecoyPloy() {
        CardSubtypePredicate villain = new CardSubtypePredicate(CardSubtype.VILLAIN);
        CardSubtypePredicate hero = new CardSubtypePredicate(CardSubtype.HERO);

        setAllowSharedTargets(true);
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Villain card from your graveyard to your hand",
                        PutCardsIntoHandEffect.targetFromYourGraveyard(villain)),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target Hero card from your graveyard to your hand",
                        PutCardsIntoHandEffect.targetFromYourGraveyard(hero))
        )));
    }
}
