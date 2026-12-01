package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeSaddledUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SaddleCost;
import com.github.laxika.magicalvibes.model.condition.SourceIsSaddled;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "39")
public class ArchmagesNewt extends Card {

    public ArchmagesNewt() {
        CardSubject instantOrSorcery = Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new ConditionalReplacementEffect(
                new SourceIsSaddled(),
                GrantAbilityToGraveyardCardsEffect.flashback(instantOrSorcery),
                GrantAbilityToGraveyardCardsEffect.flashback(instantOrSorcery).castWithoutPayingManaCost()));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SaddleCost(3), new BecomeSaddledUntilEndOfTurnEffect(Subjects.source())),
                "Saddle 3",
                ActivationTimingRestriction.SORCERY_SPEED));
    }
}
