package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAllCreatureTypesToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "KHM", collectorNumber = "240")
@CardRegistration(set = "KHM", collectorNumber = "369")
@CardRegistration(set = "SLD", collectorNumber = "1904")
@CardRegistration(set = "BLC", collectorNumber = "279")
@CardRegistration(set = "M3C", collectorNumber = "299")
@CardRegistration(set = "DRC", collectorNumber = "132")
public class MaskwoodNexus extends Card {

    public MaskwoodNexus() {
        addStaticEffect(GrantAllCreatureTypesToOwnCreaturesEffect.withCards(Subjects.creaturesYouControl(),
                Subjects.cardsOutsideTheBattlefield(Subjects.you(), Subjects.you(),
                        new CardTypePredicate(CardType.CREATURE))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(new CreateTokenEffect(
                        "Shapeshifter", 2, 2, CardColor.BLUE,
                        List.of(CardSubtype.SHAPESHIFTER), Set.of(Keyword.CHANGELING), Set.of())),
                "{3}, {T}: Create a 2/2 blue Shapeshifter creature token with changeling."
        ));
    }
}
