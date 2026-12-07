package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAllCreatureTypesToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "61")
@CardRegistration(set = "ECL", collectorNumber = "287")
public class OkoLorwynLiege extends Card {

    public OkoLorwynLiege() {
        setBackFaceCard(new OkoShadowmoorScion());

        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                UnlessPaysEffect.youMayPay("{G}", new TransformSelfEffect()).withPrompt("Pay {G} to transform Oko?"));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new GrantAllCreatureTypesToOwnCreaturesEffect(Subjects.target()).permanently()),
                "+2: Up to one target creature gains all creature types. (This effect doesn't end.)",
                TargetFilters.creature(),
                +2,
                null,
                null,
                List.of(),
                0,
                1));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(BoostEffect.target(-2, 0, Duration.UNTIL_YOUR_NEXT_TURN)),
                "+1: Target creature gets -2/-0 until your next turn.",
                TargetFilters.creature()));
    }

    @java.lang.Override
    public String getBackFaceClassName() {
        return "OkoShadowmoorScion";
    }
}
