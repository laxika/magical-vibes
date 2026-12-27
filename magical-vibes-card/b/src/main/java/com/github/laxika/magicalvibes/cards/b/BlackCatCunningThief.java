package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SPM", collectorNumber = "52")
@CardRegistration(set = "SPM", collectorNumber = "222")
@CardRegistration(set = "OM1", collectorNumber = "74")
public class BlackCatCunningThief extends Card {

    public BlackCatCunningThief() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(9, Subjects.targetPlayerDeclaredElsewhere()),
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), 2, "two of those cards")
                        .pickingInSearchWindow(
                                "Exile two cards face down. Put the rest on the bottom of that library in a random order.",
                                "Exile another card face down. Put the rest on the bottom of that library in a random "
                                        + "order."),
                ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK),
                AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE)).withAnyManaType(),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
    }
}
