package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DMU", collectorNumber = "40")
public class AcademyLoremaster extends Card {

    public AcademyLoremaster() {
        // At the beginning of each player's draw step, that player may draw an additional card.
        // If they do, spells they cast this turn cost {2} more to cast.
        addTrigger(Triggers.drawStep(ActivePlayer.ANY), new MayEffect(
                SequenceEffect.of(
                        new DrawCardEffect(1, Subjects.triggeringPlayer()),
                        new GrantStaticEffectToPlayerEffect(
                                new IncreaseSpellCostEffect(new CardTruePredicate(), 2, CostModificationScope.SELF),
                                Subjects.triggeringPlayer(),
                                Duration.UNTIL_END_OF_TURN)),
                "Draw an additional card?",
                null,
                MayChoicePlayer.TARGET_PLAYER));
    }
}
