package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MB1", collectorNumber = "92")
public class GraveyardDig extends Card {

    public GraveyardDig() {
        addCastingOption(new AlternateHandCast(List.of(
                new ManaCastingCost("{2}{B/G}{B/G}"))));

        addSpellEffect(new ConditionalEffect(
                new CastForAlternateCost(),
                new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2))));
        addSpellEffect(new ConditionalEffect(
                new NotCondition(new CastForAlternateCost()),
                new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardAnyOfPredicate(List.of(
                                        new CardColorPredicate(CardColor.BLACK),
                                        new CardColorPredicate(CardColor.GREEN))))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2))));
    }
}
