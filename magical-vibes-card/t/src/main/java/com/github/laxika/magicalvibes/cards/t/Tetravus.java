package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.CantBeEnchantedByOtherAurasEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.LinkCreatedTokensToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveUpToCountersFromAllPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "4ED", collectorNumber = "350")
@CardRegistration(set = "ATQ", collectorNumber = "71")
@CardRegistration(set = "ME4", collectorNumber = "233")
public class Tetravus extends Card {

    public Tetravus() {
        // Flying — loaded from Scryfall.

        // "This creature enters with three +1/+1 counters on it."
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(3)));

        // 1/1 colorless Tetravite artifact creature token with flying and "This token can't be enchanted."
        CreateTokenEffect tetravite = new CreateTokenEffect(1, "Tetravite", 1, 1, null,
                List.of(CardSubtype.TETRAVITE), Set.of(Keyword.FLYING), Set.of(CardType.ARTIFACT),
                List.of(StaticAbility.of(new CantBeEnchantedByOtherAurasEffect())));

        // "At the beginning of your upkeep, you may remove any number of +1/+1 counters from this
        //  creature. If you do, create that many 1/1 colorless Tetravite artifact creature tokens.
        //  They each have flying and 'This token can't be enchanted.'"
        // The tokens are created with this creature, for the next ability (CR 607.2c).
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                RemoveUpToCountersFromAllPermanentsEffect.anyNumber(CounterType.PLUS_ONE_PLUS_ONE, Subjects.source()),
                new ConditionalEffect(HappenedThisWay.removedCounters(),
                        tetravite.withAmount(new AmountThisWay(StepKind.REMOVE_COUNTERS))),
                new LinkCreatedTokensToSourceEffect()));

        // "At the beginning of your upkeep, you may exile any number of tokens created with this
        //  creature. If you do, put that many +1/+1 counters on this creature."
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                ChoosePermanentsEffect.anyNumber(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentCreatedBySourcePredicate()),
                        "any number of tokens created with Tetravus to exile").toExile(),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new AmountThisWay(StepKind.EXILE))));
    }
}
