package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.DralnuDamageReplacementEffect;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "237")
@CardRegistration(set = "TSR", collectorNumber = "251")
public class DralnuLichLord extends Card {

    public DralnuLichLord() {
        addStaticEffect(new DralnuDamageReplacementEffect());
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(GrantAbilityToGraveyardCardsEffect.flashback(Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{T}: Target instant or sorcery card in your graveyard gains flashback until end of turn."
        ));
    }
}
