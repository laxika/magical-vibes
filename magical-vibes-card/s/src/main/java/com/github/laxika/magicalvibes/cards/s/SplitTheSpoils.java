package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;

@CardRegistration(set = "HBG", collectorNumber = "223")
public class SplitTheSpoils extends Card {

    public SplitTheSpoils() {
        CardIsPermanentPredicate permanentCard = new CardIsPermanentPredicate();
        target(new GraveyardCardPredicateTargetFilter(permanentCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                0, 5);
        addSpellEffect(ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(permanentCard, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 5)));
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE),
                Subjects.playersThisWay(StepKind.CHOOSE), "permanent cards"));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.except(
                Subjects.cardsThisWay(StepKind.EXILE), Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
