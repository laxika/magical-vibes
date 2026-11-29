package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NCC", collectorNumber = "33")
@CardRegistration(set = "NCC", collectorNumber = "134")
public class BellowingMauler extends Card {

    public BellowingMauler() {
        // Every player answers in APNAP order; the chosen creatures are sacrificed together, then each player who
        // didn't sacrifice loses 4 life (CR 101.4).
        addTrigger(Triggers.endStep(ActivePlayer.YOU), UnlessPaysEffect.eachUnless(Subjects.eachPlayer(),
                new SacrificePermanentCost(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()))), "nontoken creature", false),
                players -> new LoseLifeEffect(4, players)).payingTogether());
    }
}
