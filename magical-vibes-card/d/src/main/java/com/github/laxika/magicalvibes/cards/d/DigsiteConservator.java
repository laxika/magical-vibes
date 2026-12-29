package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "252")
public class DigsiteConservator extends Card {

    public DigsiteConservator() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                                GraveyardSearchScope.ALL_GRAVEYARDS, 4).fromASingleGraveyard())
                ),
                "Sacrifice this creature: Exile up to four target cards from a single graveyard. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addTrigger(Triggers.dies(ObjectRelation.THIS), UnlessPaysEffect.youMayPay("{4}", new DiscoverEffect(4))
                .withPrompt("Pay {4} to discover 4?"));
    }
}
