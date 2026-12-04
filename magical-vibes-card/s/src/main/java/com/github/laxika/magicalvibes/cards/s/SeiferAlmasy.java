package com.github.laxika.magicalvibes.cards.s;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "156")
@CardRegistration(set = "FIN", collectorNumber = "389")
@CardRegistration(set = "FIN", collectorNumber = "534")
public class SeiferAlmasy extends Card {

    public SeiferAlmasy() {
        addTrigger(Triggers.creatureYouControlAttacks(),
                TriggerOptions.DEFAULT.withEventCondition(new AttacksAlone()),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.target()));

        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                CastCardEffect.of(Subjects.targetCard(
                                new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(),
                                        new CardMaxManaValuePredicate(3))),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .withoutPayingItsManaCost()
                        .exilingInsteadOfGraveyard());
    }
}
