package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RTR", collectorNumber = "97")
public class GuildFeud extends Card {

    public GuildFeud() {
        // At the beginning of your upkeep, target opponent reveals the top three cards of their
        // library, may put a creature card from among them onto the battlefield, then puts the rest
        // into their graveyard. You do the same with the top three cards of your library. If two
        // creatures are put onto the battlefield this way, those creatures fight each other.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                revealingThree(Subjects.targetPlayerDeclaredElsewhere()),
                ChoosePermanentsEffect.exactly(1, Subjects.returnedThisResolution(), "that creature").keptApart(),
                revealingThree(Subjects.you()),
                new FightEffect(Subjects.thisWay(StepKind.CHOOSE_APART),
                        Subjects.except(Subjects.returnedThisResolution(), Subjects.thisWay(StepKind.CHOOSE_APART)),
                        TargetSpec.NONE, false, true)));
    }

    /** What {@code player} does with the top three cards of their library. */
    private static SequenceEffect revealingThree(PlayerSubject player) {
        String prompt = "You may put a creature card from among them onto the battlefield. "
                + "Put the rest into your graveyard.";
        return SequenceEffect.of(
                RevealTopCardOfLibraryEffect.topCards(player, new Fixed(3)),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.REVEAL, new CardTypePredicate(CardType.CREATURE)),
                        1, "a creature card").by(player).pickingInWholeList(prompt, prompt),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(player),
                new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.REVEAL)));
    }
}
