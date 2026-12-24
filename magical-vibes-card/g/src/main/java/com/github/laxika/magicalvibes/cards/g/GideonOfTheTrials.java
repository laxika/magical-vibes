package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CantLoseGameEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "AKH", collectorNumber = "14")
@CardRegistration(set = "AKR", collectorNumber = "19")
public class GideonOfTheTrials extends Card {

    public GideonOfTheTrials() {
        // +1: Until your next turn, prevent all damage target permanent would deal.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(PreventDamageEffect.allByTargetCreatures()
                        .targeting(TargetPredicates.permanent()).lasting(Duration.UNTIL_YOUR_NEXT_TURN)),
                "+1: Until your next turn, prevent all damage target permanent would deal.",
                TargetFilters.permanent()
        ));

        // 0: Until end of turn, Gideon of the Trials becomes a 4/4 Human Soldier creature with
        // indestructible that's still a planeswalker. Prevent all damage that would be dealt to him this turn.
        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(
                        new AnimatePermanentsEffect(4, 4, List.of(CardSubtype.HUMAN, CardSubtype.SOLDIER),
                                Set.of(Keyword.INDESTRUCTIBLE)),
                        PreventDamageEffect.to(Subjects.source())
                ),
                "0: Until end of turn, Gideon of the Trials becomes a 4/4 Human Soldier creature with indestructible that's still a planeswalker. Prevent all damage that would be dealt to him this turn."
        ));

        // 0: You get an emblem with "As long as you control a Gideon planeswalker, you can't lose the
        // game and your opponents can't win the game."
        addActivatedAbility(new ActivatedAbility(
                0,
                List.of(new CreateEmblemEffect(
                        List.of(new ConditionalEffect(
                                new ControlsPermanent(new PermanentAllOfPredicate(List.of(
                                        new PermanentHasSubtypePredicate(CardSubtype.GIDEON),
                                        new PermanentIsPlaneswalkerPredicate()))),
                                new CantLoseGameEffect())),
                        "As long as you control a Gideon planeswalker, you can't lose the game and "
                                + "your opponents can't win the game.")),
                "0: You get an emblem with \"As long as you control a Gideon planeswalker, you can't lose the game and your opponents can't win the game.\""
        ));
    }
}
