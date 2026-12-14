package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ScheduleCreatedPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YEOE", collectorNumber = "14")
public class CosmicSovereign extends Card {

    public CosmicSovereign() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(BoostEffect.self(1, 0)),
                "{R}: Cosmic Sovereign gets +1/+0 until end of turn."));
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                ConjureCardsEffect.atRandomWithManaValue(
                        CardType.CREATURE, new SourcePower(), ConjureDestination.ontoBattlefield()),
                new GrantKeywordEffect(Keyword.HASTE, Subjects.createdThisResolution(), Duration.PERMANENT),
                new ScheduleCreatedPermanentsEffect(DelayedPermanentActionKind.EXILE_AT_END_STEP));
    }
}
