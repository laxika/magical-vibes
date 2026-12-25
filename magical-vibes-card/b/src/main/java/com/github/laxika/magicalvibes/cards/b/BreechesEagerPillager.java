package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "137")
@CardRegistration(set = "LCI", collectorNumber = "294")
@CardRegistration(set = "SLD", collectorNumber = "1551")
public class BreechesEagerPillager extends Card {

    public BreechesEagerPillager() {
        addTrigger(Triggers.creatureYouControlAttacks()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.PIRATE)),
                ChooseOneEffect.notYetChosenThisTurn(List.of(
                        new ChooseOneEffect.ChooseOneOption(
                                "Create a Treasure token", CreateTokenEffect.ofTreasureToken(1)),
                        new ChooseOneEffect.ChooseOneOption(
                                "Target creature can't block this turn",
                                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()),
                                TargetFilters.creature()),
                        new ChooseOneEffect.ChooseOneOption(
                                "Exile the top card of your library. You may play it this turn.",
                                new ExileTopCardMayPlayThisTurnEffect(false)))));
    }
}
