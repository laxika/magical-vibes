package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C16", collectorNumber = "19")
public class GoblinSpymaster extends Card {

    public GoblinSpymaster() {
        // At the beginning of each opponent's end step, that player creates a 1/1 red Goblin
        // creature token with "Creatures you control attack each combat if able."
        addTrigger(Triggers.endStep(ActivePlayer.OPPONENT),
                CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                        .withAbilities(List.of(StaticAbility.of(new MustAttackEffect(Subjects.creaturesYouControl()))))
                        .forController(Subjects.activePlayer()));
    }
}
