package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "196")
public class WhiteTigerAvaAyala extends Card {

    public WhiteTigerAvaAyala() {
        CreateTokenEffect tigerGod =
                CreateTokenEffect.creature("The Tiger God", 4, 4, CardColor.GREEN, CardSubtype.CAT, CardSubtype.GOD)
                        .legendary().withAbilities(List.of(StaticAbility.of(BlockerCountRestrictionEffect.atMost(1))));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{G}",
                List.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        tigerGod
                ),
                "Power-up — {5}{G}: Put a +1/+1 counter on White Tiger and create The Tiger God, a legendary 4/4 green Cat God creature token with \"The Tiger God can't be blocked by more than one creature.\" Activate each power-up ability only once. Reduce the cost by her mana cost if she entered this turn."
        ).withPowerUp());
    }
}
