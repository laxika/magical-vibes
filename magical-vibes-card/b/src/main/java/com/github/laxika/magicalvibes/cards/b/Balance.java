package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "4ED", collectorNumber = "6")
@CardRegistration(set = "SUM", collectorNumber = "3")
@CardRegistration(set = "3ED", collectorNumber = "3")
@CardRegistration(set = "2ED", collectorNumber = "3")
@CardRegistration(set = "V09", collectorNumber = "1")
@CardRegistration(set = "EMA", collectorNumber = "2")
@CardRegistration(set = "VMA", collectorNumber = "14")
@CardRegistration(set = "SLD", collectorNumber = "173")
@CardRegistration(set = "ME4", collectorNumber = "6")
@CardRegistration(set = "LEA", collectorNumber = "3")
@CardRegistration(set = "LEB", collectorNumber = "3")
public class Balance extends Card {

    public Balance() {
        // Each part counts as it begins (its ruling): each player keeps as many as the player with the fewest has, in
        // APNAP order, then all the rest go at once.
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                new LeastAmongPlayers(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER)),
                Subjects.allLands(), "lands"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
        addSpellEffect(DiscardEffect.eachEvaluatedFor(
                LeastAmongPlayers.aboveLeast(new CardsInHand(CountScope.CONTROLLER)), Subjects.eachPlayer()));
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                new LeastAmongPlayers(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)),
                Subjects.allCreatures(), "creatures"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
