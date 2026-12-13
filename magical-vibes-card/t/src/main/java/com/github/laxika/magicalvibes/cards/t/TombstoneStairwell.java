package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.LinkCreatedTokensToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MIR", collectorNumber = "149")
public class TombstoneStairwell extends Card {

    public TombstoneStairwell() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new CumulativeUpkeepEffect("{1}{B}"));

        // "If this enchantment is on the battlefield" is an intervening "if" (CR 603.4): no Zombies if it has left by
        // resolution. The Tombspawn count is CONTROLLER-scoped so it is re-evaluated per creating player, reading each
        // player's own graveyard; every player's Zombies are created with this enchantment.
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceIsOnBattlefield()),
                SequenceEffect.of(
                        new CreateTokenEffect(
                                new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER),
                                "Tombspawn", 2, 2, CardColor.BLACK, List.of(CardSubtype.ZOMBIE),
                                Set.of(Keyword.HASTE), Set.of())
                                .forController(Subjects.eachPlayer()),
                        new LinkCreatedTokensToSourceEffect()));

        addTrigger(Triggers.endStep(ActivePlayer.ANY), DestroyTargetPermanentEffect.all(new PermanentCreatedBySourcePredicate(), true));
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), DestroyTargetPermanentEffect.all(new PermanentCreatedBySourcePredicate(), true));
    }
}
