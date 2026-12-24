package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayAdditionalLandsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BNG", collectorNumber = "149")
@CardRegistration(set = "DDO", collectorNumber = "34")
@CardRegistration(set = "PIO", collectorNumber = "354")
public class KioraTheCrashingWave extends Card {

    private static final String EMBLEM_TEXT =
            "At the beginning of your end step, create a 9/9 blue Kraken creature token.";

    public KioraTheCrashingWave() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(PreventDamageEffect.allToTargetCreatures()
                                .targeting(TargetPredicates.permanent()).lasting(Duration.UNTIL_YOUR_NEXT_TURN),
                        PreventDamageEffect.allByTargetCreatures()
                                .targeting(TargetPredicates.permanent()).lasting(Duration.UNTIL_YOUR_NEXT_TURN)),
                "+1: Until your next turn, prevent all damage that would be dealt to and dealt by target permanent an opponent controls.",
                new PermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()),
                        "Target must be a permanent an opponent controls"
                )
        ));

        addActivatedAbility(new ActivatedAbility(
                -1,
                List.of(new DrawCardEffect(1), new PlayAdditionalLandsEffect(1)),
                "−1: Draw a card. You may play an additional land this turn."
        ));

        addActivatedAbility(new ActivatedAbility(
                -5,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU),
                                new CreateTokenEffect(
                                        "Kraken", 9, 9, CardColor.BLUE,
                                        List.of(CardSubtype.KRAKEN), Set.of(), Set.of())),
                        EMBLEM_TEXT)),
                "−5: You get an emblem with \"" + EMBLEM_TEXT + "\"."
        ));
    }
}
