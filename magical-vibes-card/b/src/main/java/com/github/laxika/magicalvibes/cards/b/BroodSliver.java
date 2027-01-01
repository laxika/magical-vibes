package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LGN", collectorNumber = "120")
@CardRegistration(set = "H09", collectorNumber = "22")
@CardRegistration(set = "SLD", collectorNumber = "647")
public class BroodSliver extends Card {

    public BroodSliver() {
        MayEffect createToken = new MayEffect(
                CreateTokenEffect.colorlessCreature("Sliver", 1, 1, CardSubtype.SLIVER)
                        .forController(Subjects.controllerOf(Subjects.triggering())),
                "Create a 1/1 colorless Sliver creature token?",
                null,
                MayChoicePlayer.TRIGGERING_PERMANENT_CONTROLLER);
        addTrigger(Triggers.creatureDealsCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.SLIVER)),
                createToken);
    }
}
