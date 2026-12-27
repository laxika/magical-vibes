package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardsFromTargetHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.HandChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "92")
public class DreamsOfSteelAndOil extends Card {

    public DreamsOfSteelAndOil() {
        var artifactOrCreature = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.ARTIFACT),
                new CardTypePredicate(CardType.CREATURE)));

        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent."))
                .addSpellEffect(new ChooseCardsFromTargetHandEffect(
                        1, List.of(), artifactOrCreature, HandChoiceDestination.KEEP_IN_HAND));
        addSpellEffect(ChooseCardEffect.announced(
                Subjects.cardsInGraveyards(Subjects.targetPlayerDeclaredElsewhere(), artifactOrCreature),
                "an artifact or creature card from their graveyard to exile").joiningEarlierChoice());
        addSpellEffect(ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
