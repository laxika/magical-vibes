package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMoreCreaturesThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EXO", collectorNumber = "115")
@CardRegistration(set = "TPR", collectorNumber = "184")
@CardRegistration(set = "VMA", collectorNumber = "223")
@CardRegistration(set = "MB2", collectorNumber = "212")
@CardRegistration(set = "C16", collectorNumber = "159")
public class OathOfDruids extends Card {

    public OathOfDruids() {
        CardPredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        target(new PlayerPredicateTargetFilter(
                new PlayerControlsMoreCreaturesThanControllerPredicate(),
                "Target player must be an opponent who controls more creatures than you"
        )).addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                DeclareTargetEffect.of(TargetPredicates.player()),
                new MayEffect(
                        SequenceEffect.of(
                                new RevealCardsFromTopUntilEffect(Subjects.activePlayer(), creatureCard),
                                new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard))
                                        .underControlOf(Subjects.activePlayer()),
                                new PutExiledCardsIntoOwnersGraveyardEffect(
                                        Subjects.restRevealedThisWay(creatureCard))),
                        "Reveal cards from the top of your library until you reveal a creature card?",
                        null,
                        MayChoicePlayer.ACTIVE_PLAYER));
    }
}
