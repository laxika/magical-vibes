package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "230")
public class StationMonitor extends Card {

    private static final CreateTokenEffect DRONE = CreateTokenEffect.colorlessCreature("Drone", 1, 1, CardSubtype.DRONE)
            .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)
            .withAbilities(List.of(
                    StaticAbility.of(new CanBlockOnlyIfAttackerMatchesPredicateEffect(
                    new PermanentHasKeywordPredicate(Keyword.FLYING),
                    "creatures with flying"))));

    public StationMonitor() {
        addTrigger(Triggers.youCastSpell().nthThisTurn(2), DRONE);
    }
}
