package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "109")
public class ThoughtpickerWitch extends Card {

    public ThoughtpickerWitch() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(
                        SacrificePermanentCost.creature(),
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.targetPlayerDeclaredElsewhere()),
                        ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                                .pickingInSearchWindow("Exile one of these cards. "
                                        + "The rest will be put on top of the library."),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK)).arrangedBy(Subjects.you())),
                "{1}, Sacrifice a creature: Look at the top two cards of target opponent's library, then exile one of them.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent")));
    }
}
