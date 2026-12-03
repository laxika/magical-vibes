package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LGN", collectorNumber = "95")
public class GoblinAssassin extends Card {

    public GoblinAssassin() {
        // Each player flips, then each tails player in APNAP order chooses a creature and they are sacrificed together
        // (CR 101.4); the flips have no winner or loser (its ruling).
        PlayerSubject tailsPlayers = Subjects.playersFlippedFor(false);
        addTrigger(List.of(
                        Triggers.enters(ObjectRelation.THIS),
                        Triggers.enters(new PermanentAllOfPredicate(List.of(
                                        Triggers.CREATURE,
                                        new PermanentHasSubtypePredicate(CardSubtype.GOBLIN))),
                                ObjectRelation.ANOTHER)),
                FlipUntilLoseEffect.eachFlips(Subjects.eachPlayer()),
                ChoosePermanentsEffect.eachChoosesOne(tailsPlayers,
                        Subjects.controlledBy(tailsPlayers, new PermanentIsCreaturePredicate()),
                        "a creature to sacrifice").toSacrifice(),
                new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), tailsPlayers));
    }
}
