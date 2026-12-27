package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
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

@CardRegistration(set = "MID", collectorNumber = "241")
@CardRegistration(set = "OTP", collectorNumber = "54")
@CardRegistration(set = "DBL", collectorNumber = "241")
@CardRegistration(set = "OTC", collectorNumber = "242")
public class SiphonInsight extends Card {

    public SiphonInsight() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Exile one card face down. "
                                + "Put the rest on the bottom of that library in a random order."))
                .addSpellEffect(ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK))
                .addSpellEffect(AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE))
                        .withManaAsThoughAnyColor())
                .addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
        addCastingOption(new FlashbackCast("{1}{U}{B}"));
    }
}
