package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ISD", collectorNumber = "78")
@CardRegistration(set = "INR", collectorNumber = "478")
@CardRegistration(set = "UMA", collectorNumber = "71")
@CardRegistration(set = "MM3", collectorNumber = "50")
@CardRegistration(set = "SLD", collectorNumber = "808")
@CardRegistration(set = "SIS", collectorNumber = "23")
@CardRegistration(set = "FIC", collectorNumber = "469")
public class SnapcasterMage extends Card {

    public SnapcasterMage() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
    }
}
