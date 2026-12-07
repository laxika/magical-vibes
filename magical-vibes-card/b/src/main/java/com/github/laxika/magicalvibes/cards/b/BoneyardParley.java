package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;

@CardRegistration(set = "XLN", collectorNumber = "94")
@CardRegistration(set = "C19", collectorNumber = "107")
public class BoneyardParley extends Card {

    public BoneyardParley() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        target(new GraveyardCardPredicateTargetFilter(creature, GraveyardSearchScope.ALL_GRAVEYARDS), 0, 5);
        addSpellEffect(ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(creature, GraveyardSearchScope.ALL_GRAVEYARDS, 5)));
        addSpellEffect(ChoosePlayerEffect.opponent());
        addSpellEffect(SeparateIntoPilesEffect.cards(Subjects.cardsThisWay(StepKind.EXILE), Subjects.you(),
                "creature cards").separatedBy(Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                .underControlOf(Subjects.you()));
        addSpellEffect(new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.except(
                Subjects.cardsThisWay(StepKind.EXILE), Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
