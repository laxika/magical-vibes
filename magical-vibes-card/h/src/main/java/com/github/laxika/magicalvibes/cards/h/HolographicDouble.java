package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "YNEO", collectorNumber = "7")
public class HolographicDouble extends Card {

    public HolographicDouble() {
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{U}",
                List.of(ChooseCardEffect.oneOf(Subjects.cardsInYourHand(new CardTypePredicate(CardType.CREATURE)),
                                "a creature card in your hand"),
                        ConjureCardsEffect.duplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE),
                                ConjureDestination.intoHand())),
                "{U}, Exile Holographic Double from your hand: Choose a creature card in your hand. "
                        + "Conjure a duplicate of it into your hand."
        ).withExilesSourceFromHand());
    }
}
