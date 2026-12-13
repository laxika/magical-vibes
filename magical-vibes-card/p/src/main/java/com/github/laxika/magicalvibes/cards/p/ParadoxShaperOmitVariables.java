package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.v.OmitVariables;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceIsPrepared;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Paradox Shaper // Omit Variables (FRA 143). */
@CardRegistration(set = "FRA", collectorNumber = "143")
public class ParadoxShaperOmitVariables extends Card {

    public ParadoxShaperOmitVariables() {
        setBackFaceCard(new OmitVariables());

        // At the beginning of your upkeep, if this creature isn't prepared, it becomes prepared.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new SourceIsPrepared())),
                new BecomePreparedEffect());

        // {2}: Put target card from your graveyard on the bottom of your library.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BOTTOM_OF_OWNERS_LIBRARY)
                        .source(GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                        .targetGraveyard(true)
                        .build()),
                "{2}: Put target card from your graveyard on the bottom of your library."
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "OmitVariables";
    }
}
