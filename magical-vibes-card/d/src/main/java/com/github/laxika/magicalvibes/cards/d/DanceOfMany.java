package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTokensCreatedWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Map;
import java.util.Set;

@CardRegistration(set = "5ED", collectorNumber = "78")
@CardRegistration(set = "CHR", collectorNumber = "17")
@CardRegistration(set = "DRK", collectorNumber = "22")
@CardRegistration(set = "ME3", collectorNumber = "34")
@CardRegistration(set = "SLD", collectorNumber = "442")
public class DanceOfMany extends Card {

    public DanceOfMany() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate())
                )),
                "Target must be a nontoken creature"
        ))
                // "When this enchantment enters, create a token that's a copy of target nontoken creature."
                // Every token created this way is tracked with this enchantment (see the leaves-battlefield
                // triggers below); with a token doubler, "the token" refers to all of them, and so does a token an
                // Esix or Mirrormind Crown creates instead.
                .addTrigger(Triggers.enters(ObjectRelation.THIS), new CreateTokenCopyOfTargetPermanentEffect(
                        List.of(), Set.of(), null, null, Map.of(), false, false, false, false, true, false, null,
                        Set.of(), false, List.of(), List.of(), false, false, new Fixed(1), false, Set.of(), false))
                // "When this enchantment leaves the battlefield, exile the token."
                .addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), new ExileTokensCreatedWithSourceEffect())
                // "At the beginning of your upkeep, sacrifice this enchantment unless you pay {U}{U}."
                .addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                        UnlessPaysEffect.unlessYouPay("{U}{U}", new SacrificeSelfEffect()));
        // "When the token leaves the battlefield, sacrifice this enchantment."
        addTrigger(Triggers.leavesBattlefield(new PermanentCreatedBySourcePredicate(), ObjectRelation.ANOTHER),
                new SacrificeSelfEffect());
    }
}
