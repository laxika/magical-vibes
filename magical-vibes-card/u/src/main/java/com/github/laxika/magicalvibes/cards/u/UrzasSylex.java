package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;
import com.github.laxika.magicalvibes.model.Zone;

@CardRegistration(set = "BRO", collectorNumber = "40")
public class UrzasSylex extends Card {

    public UrzasSylex() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{W}{W}",
                List.of(new ExileSelfCost(),
                        ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 6, Subjects.allLands(), "six lands"),
                        new DestroyTargetPermanentEffect(
                                Subjects.except(Subjects.allPermanents(), Subjects.thisWay(StepKind.CHOOSE)))),
                "{2}{W}{W}, {T}, Exile Urza's Sylex: Each player chooses six lands they control. "
                        + "Destroy all other permanents. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));

        addTrigger(Triggers.exiledFrom(Set.of(Zone.BATTLEFIELD), null, ObjectRelation.THIS), UnlessPaysEffect.youMayPay("{2}", new SearchLibraryEffect(new CardTypePredicate(CardType.PLANESWALKER)))
                .withPrompt("Pay {2} to search your library for a planeswalker card?"));
    }
}
