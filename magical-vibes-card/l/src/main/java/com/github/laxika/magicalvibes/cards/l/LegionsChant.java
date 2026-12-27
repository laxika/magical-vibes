package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.effect.InitializeSourceIntensityEffect;
import com.github.laxika.magicalvibes.model.effect.IntensifyCardsOfSubtypeEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "YLCI", collectorNumber = "2")
public class LegionsChant extends Card {

    public LegionsChant() {
        setSubtypes(List.of(CardSubtype.CHORUS));
        addSpellEffect(new InitializeSourceIntensityEffect(3));
        addSpellEffect(PutCardsOntoBattlefieldEffect.chosenFromYourGraveyard(ChooseCardEffect.upTo(
                        Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)), Integer.MAX_VALUE,
                        "creature cards from your graveyard to put onto the battlefield")
                .withTotalManaValueAtMost(new SourceIntensity())));
        addSpellEffect(new IntensifyCardsOfSubtypeEffect(CardSubtype.CHORUS));
    }
}
