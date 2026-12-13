package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "47")
@CardRegistration(set = "WTH", collectorNumber = "28")
public class Tariff extends Card {

    public Tariff() {
        PermanentIsCreaturePredicate creature = new PermanentIsCreaturePredicate();
        // Each player in turn order identifies their creature with the greatest mana value (choosing among ties),
        // then each chooses to pay its mana cost or not; the unpaid ones are sacrificed together (its rulings).
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(creature,
                        new PermanentHasGreatestManaValueAmongControllerPermanentsPredicate(creature)))),
                "the creature with the greatest mana value").breakingTies());
        PermanentSubject chosen = Subjects.thisWay(StepKind.CHOOSE);
        addSpellEffect(UnlessPaysEffect.forEach(chosen, Subjects.controllerOf(chosen),
                PayManaCost.ofObjectAskedAbout(),
                unpaid -> new SacrificeSelfEffect(unpaid, Subjects.controllerOf(unpaid))));
    }
}
