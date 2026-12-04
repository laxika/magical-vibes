package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "STX", collectorNumber = "98")
public class EfreetFlamepainter extends Card {

    public EfreetFlamepainter() {
        // Whenever this creature deals combat damage to a player, you may cast target instant or
        // sorcery card from your graveyard without paying its mana cost. If that spell would be
        // put into your graveyard, exile it instead.
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CastCardEffect.of(Subjects.targetCard(
                                CardPredicateUtils.instantOrSorcery(),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .withoutPayingItsManaCost()
                        .exilingInsteadOfGraveyard());
    }
}
