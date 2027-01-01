package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ALA", collectorNumber = "101")
@CardRegistration(set = "MM3", collectorNumber = "95")
public class GoblinAssault extends Card {

    public GoblinAssault() {
        // At the beginning of your upkeep, create a 1/1 red Goblin creature token with haste.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                        .withKeywords(Keyword.HASTE));

        // Goblin creatures attack each combat if able (all Goblins, any controller).
        addStaticEffect(new MustAttackEffect(
                Subjects.allCreatures(), new PermanentHasSubtypePredicate(CardSubtype.GOBLIN)));
    }
}
