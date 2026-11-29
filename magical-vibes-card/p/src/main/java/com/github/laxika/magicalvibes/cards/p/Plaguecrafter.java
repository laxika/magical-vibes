package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "82")
@CardRegistration(set = "SLD", collectorNumber = "1116")
@CardRegistration(set = "RVR", collectorNumber = "89")
@CardRegistration(set = "AFC", collectorNumber = "107")
@CardRegistration(set = "BLC", collectorNumber = "187")
@CardRegistration(set = "C19", collectorNumber = "126")
public class Plaguecrafter extends Card {

    public Plaguecrafter() {
        // The chosen permanents are sacrificed together; then each player who couldn't sacrifice chooses a card in
        // APNAP order and the chosen cards are discarded together (its ruling).
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SacrificePermanentsEffect(1, new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentIsPlaneswalkerPredicate())),
                        Subjects.eachPlayer()),
                new DiscardEffect(1, Subjects.except(Subjects.eachPlayer(),
                        Subjects.playersThisWay(StepKind.SACRIFICE))));
    }
}
