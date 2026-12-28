package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "169")
public class ZimonesExperiment extends Card {

    public ZimonesExperiment() {
        CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
        CardPredicate land = new CardTypePredicate(CardType.LAND);
        addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(5, Subjects.you()));
        addSpellEffect(ChooseCardEffect.upTo(
                        Subjects.cardsThisWay(StepKind.LOOK, new CardAnyOfPredicate(List.of(creature, land))), 2,
                        "creature and/or land cards")
                .pickingInWholeList("You may reveal a creature or land card from among them.",
                        "You may reveal up to {max} creature and/or land cards from among them."));
        addSpellEffect(new RevealCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE, land))
                .enteringTapped());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE, creature)));
    }
}
