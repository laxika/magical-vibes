package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LGN", collectorNumber = "112")
@CardRegistration(set = "DD1", collectorNumber = "49")
@CardRegistration(set = "VMA", collectorNumber = "185")
@CardRegistration(set = "EVG", collectorNumber = "49")
public class SkirkDrillSergeant extends Card {

    private static final CardPredicate GOBLIN_PERMANENT_CARD = new CardAllOfPredicate(List.of(
            new CardIsPermanentPredicate(),
            new CardSubtypePredicate(CardSubtype.GOBLIN)));

    private static final UnlessPaysEffect DRILL_SERGEANT_ABILITY = UnlessPaysEffect.youMayPay("{2}{R}",
            SequenceEffect.of(new RevealTopCardOfLibraryEffect(Subjects.you()),
                    new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(GOBLIN_PERMANENT_CARD))
                            .underControlOf(Subjects.you()),
                    new PutExiledCardsIntoOwnersGraveyardEffect(
                            Subjects.revealedThisWay(new CardNotPredicate(GOBLIN_PERMANENT_CARD)))));

    public SkirkDrillSergeant() {
        // Whenever this creature or another Goblin dies, you may pay {2}{R}. If you do, reveal the
        // top card of your library. If it's a Goblin permanent card, put it onto the battlefield.
        // Otherwise, put it into your graveyard.
        addTrigger(Triggers.creatureDies(
                        new PermanentHasSubtypePredicate(CardSubtype.GOBLIN),
                        ObjectRelation.THIS_OR_ANOTHER),
                DRILL_SERGEANT_ABILITY);
        // A noncreature Goblin permanent that dies is not a creature, so it reaches this card through the
        // ally and opponent permanent slots instead (CR 700.4: "dies" means put into a graveyard from the battlefield).
        CardEffect noncreatureGoblinDies = DRILL_SERGEANT_ABILITY;
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.GOBLIN),
                                new PermanentNotPredicate(new PermanentIsCreaturePredicate()))),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                noncreatureGoblinDies);
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.GOBLIN),
                                new PermanentNotPredicate(new PermanentIsCreaturePredicate()))),
                        ObjectRelation.OPPONENT_CONTROLS),
                noncreatureGoblinDies);
    }
}
