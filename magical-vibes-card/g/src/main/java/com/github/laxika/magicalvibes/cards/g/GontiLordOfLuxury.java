package com.github.laxika.magicalvibes.cards.g;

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

@CardRegistration(set = "KLD", collectorNumber = "84")
@CardRegistration(set = "SLD", collectorNumber = "938")
@CardRegistration(set = "SLD", collectorNumber = "939")
@CardRegistration(set = "SLD", collectorNumber = "1566")
@CardRegistration(set = "KLR", collectorNumber = "93")
@CardRegistration(set = "CMM", collectorNumber = "162")
@CardRegistration(set = "AFC", collectorNumber = "100")
@CardRegistration(set = "OTC", collectorNumber = "135")
@CardRegistration(set = "ZNC", collectorNumber = "44")
public class GontiLordOfLuxury extends Card {

    public GontiLordOfLuxury() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.targetPlayerDeclaredElsewhere()),
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Exile one card face down. "
                                + "Put the rest on the bottom of that library in a random order."),
                ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK),
                AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast()
                        .withAnyManaType(),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
    }
}
