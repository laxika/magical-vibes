package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "271")
public class TouchOfVitae extends Card {

    public TouchOfVitae() {
        // "{0}: Untap this creature. Activate only once." — granted until end of turn.
        ActivatedAbility grantedAbility = new ActivatedAbility(false, "{0}",
                List.of(new UntapPermanentsEffect(Subjects.source())),
                "{0}: Untap this creature. Activate only once.")
                .withMaxActivationsPerGame(1);

        target(TargetFilters.creature())
                .addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.target()))
                .addSpellEffect(new GrantActivatedAbilityEffect(
                        grantedAbility, Subjects.target(), null, Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
