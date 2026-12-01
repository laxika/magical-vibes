package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FDN", collectorNumber = "51")
@CardRegistration(set = "FDN", collectorNumber = "314")
@CardRegistration(set = "FDN", collectorNumber = "380")
@CardRegistration(set = "FDN", collectorNumber = "457")
public class SphinxOfForgottenLore extends Card {

    public SphinxOfForgottenLore() {
        addTrigger(Triggers.attacks(), GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
