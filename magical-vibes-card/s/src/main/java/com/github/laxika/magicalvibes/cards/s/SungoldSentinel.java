package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ClearChosenColorEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantControllerAndPermanentsHexproofFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "37")
@CardRegistration(set = "DBL", collectorNumber = "37")
public class SungoldSentinel extends Card {

    public SungoldSentinel() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1)));
        addTrigger(Triggers.attacks(), ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{W}",
                List.of(
                        new ChooseColorAtResolutionEffect(),
                        GrantControllerAndPermanentsHexproofFromColorsEffect.chosenColor(Subjects.source()),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                                new PermanentNotPredicate(new PermanentHasChosenSpellColorPredicate()),
                                "creatures that aren't the chosen color"), Subjects.source()),
                        new ClearChosenColorEffect()),
                "Coven — {1}{W}: Choose a color. This creature gains hexproof from that color until end of turn "
                        + "and can't be blocked by creatures of that color this turn. Activate only if you control "
                        + "three or more creatures with different powers.",
                ActivationTimingRestriction.COVEN));
    }
}
