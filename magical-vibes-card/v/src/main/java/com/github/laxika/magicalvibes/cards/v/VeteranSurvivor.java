package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.SourceIsTapped;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSK", collectorNumber = "40")
public class VeteranSurvivor extends Card {

    public VeteranSurvivor() {
        addTrigger(Triggers.secondMainPhase(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceIsTapped()),
                new ExileCardsEffect(
                        1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                        null, false, true, false, null, false, true));

        addStaticEffect(new ConditionalEffect(
                Conditions.cardsExiledWithSourceAtLeast(3),
                BoostEffect.self(3, 3)));
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsExiledWithSourceAtLeast(3),
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.source())));
    }
}
