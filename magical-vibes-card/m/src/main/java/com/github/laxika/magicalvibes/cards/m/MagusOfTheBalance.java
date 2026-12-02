package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import java.util.List;

@CardRegistration(set = "C18", collectorNumber = "5")
public class MagusOfTheBalance extends Card {

    public MagusOfTheBalance() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}{W}",
                List.of(
                        new SacrificeSelfCost(),
                        ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                                new LeastAmongPlayers(new PermanentCount(new PermanentIsLandPredicate(),
                                        CountScope.CONTROLLER)),
                                Subjects.allLands(), "lands"),
                        new SacrificeSelfEffect(Subjects.except(Subjects.allLands(),
                                Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()),
                        DiscardEffect.eachEvaluatedFor(
                                LeastAmongPlayers.aboveLeast(new CardsInHand(CountScope.CONTROLLER)),
                                Subjects.eachPlayer()),
                        ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                                new LeastAmongPlayers(new PermanentCount(new PermanentIsCreaturePredicate(),
                                        CountScope.CONTROLLER)),
                                Subjects.allCreatures(), "creatures"),
                        new SacrificeSelfEffect(Subjects.except(Subjects.allCreatures(),
                                Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer())
                ),
                "{4}{W}, {T}, Sacrifice this creature: Each player chooses a number of lands they control "
                        + "equal to the number of lands controlled by the player who controls the fewest, "
                        + "then sacrifices the rest. Players discard cards and sacrifice creatures the same way."
        ));
    }
}
