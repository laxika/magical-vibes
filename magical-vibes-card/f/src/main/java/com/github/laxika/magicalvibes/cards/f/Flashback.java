package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;


@CardRegistration(set = "SOS", collectorNumber = "115")
@CardRegistration(set = "SOS", collectorNumber = "333")
public class Flashback extends Card {

    public Flashback() {
        addSpellEffect(GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
