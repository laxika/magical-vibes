package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "KLD", collectorNumber = "152")
public class DubiousChallenge extends Card {

    public DubiousChallenge() {
        // Look at the top ten cards of your library, exile up to two creature cards from among them, then shuffle.
        // Target opponent may choose one of the exiled cards and put it onto the battlefield under their control.
        // Put the rest onto the battlefield under your control.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        )).addSpellEffect(new DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.player())))
                .addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(10, Subjects.you()))
                .addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK,
                        new CardTypePredicate(CardType.CREATURE)), 2, "creature cards to exile"))
                .addSpellEffect(ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(new ShuffleLibraryEffect(Subjects.you()))
                .addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.EXILE), 1,
                                "an exiled card to put onto the battlefield under your control")
                        .by(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .underControlOf(Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.except(
                        Subjects.cardsThisWay(StepKind.EXILE), Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
