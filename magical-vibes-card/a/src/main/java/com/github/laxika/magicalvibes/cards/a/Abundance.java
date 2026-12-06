package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "249")
@CardRegistration(set = "USG", collectorNumber = "229")
@CardRegistration(set = "DDR", collectorNumber = "2")
@CardRegistration(set = "40K", collectorNumber = "210")
@CardRegistration(set = "C17", collectorNumber = "145")
@CardRegistration(set = "ZNC", collectorNumber = "58")
public class Abundance extends Card {

    public Abundance() {
        CardTypePredicate land = new CardTypePredicate(CardType.LAND);
        addStaticEffect(DrawReplacementEffect.mayInstead(new ChooseOneAtResolutionEffect(new ChooseOneEffect(List.of(
                revealUntil("Land", land),
                revealUntil("Nonland", new CardNotPredicate(land)))))));
    }

    private static ChooseOneEffect.ChooseOneOption revealUntil(String kind, CardPredicate filter) {
        return new ChooseOneEffect.ChooseOneOption(kind, List.of(
                new RevealCardsFromTopUntilEffect(Subjects.you(), filter),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(filter)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay())));
    }
}
