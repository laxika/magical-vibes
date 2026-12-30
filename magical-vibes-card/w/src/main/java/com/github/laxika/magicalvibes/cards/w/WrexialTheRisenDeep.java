package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WWK", collectorNumber = "120")
@CardRegistration(set = "SLD", collectorNumber = "584")
@CardRegistration(set = "CMD", collectorNumber = "239")
@CardRegistration(set = "CM2", collectorNumber = "171")
public class WrexialTheRisenDeep extends Card {

    public WrexialTheRisenDeep() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CastCardEffect.of(Subjects.targetCard(
                                CardPredicateUtils.instantOrSorcery(),
                                GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD))
                        .withoutPayingItsManaCost()
                        .exilingInsteadOfGraveyard());
    }
}
