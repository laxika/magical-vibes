package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.effect.PutRandomCardExiledWithSourceIntoOwnersHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "111")
@CardRegistration(set = "MSC", collectorNumber = "445")
public class NegativeZonePortal extends Card {

    public NegativeZonePortal() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(ExileGraveyardCardWithConditionalBonusEffect.creatureCardDrawsAndTracksSource(
                        GraveyardSearchScope.OPPONENT_GRAVEYARD)),
                "{2}, {T}: Exile target card from an opponent's graveyard. If it's a creature card, draw a card."));

        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        AmountComparison.atLeast(new CardsExiledWithSource(new CardTypePredicate(CardType.CREATURE)),
                                4)),
                new FlipCoinWinEffect(null, SequenceEffect.of(new SacrificeSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.sacrificed(), new PutRandomCardExiledWithSourceIntoOwnersHandEffect()))));
    }
}
