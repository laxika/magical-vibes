package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "94")
@CardRegistration(set = "MOM", collectorNumber = "358")
@CardRegistration(set = "SLD", collectorNumber = "266")
@CardRegistration(set = "SLD", collectorNumber = "2128")
public class BreachTheMultiverse extends Card {

    public BreachTheMultiverse() {
        addSpellEffect(new MillEffect(10, Subjects.eachPlayer()));
        addSpellEffect(ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.eachPlayer(),
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardTypePredicate(CardType.PLANESWALKER)))),
                "a creature or planeswalker card").fromEachOwner());
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .underControlOf(Subjects.you()));
        addSpellEffect(new GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(CardSubtype.PHYREXIAN),
                Subjects.creaturesYouControl()));
    }
}
