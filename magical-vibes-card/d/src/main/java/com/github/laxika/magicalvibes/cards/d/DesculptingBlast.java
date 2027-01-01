package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "54")
public class DesculptingBlast extends Card {

    private static final CreateTokenEffect DRONE = CreateTokenEffect.colorlessCreature("Drone", 1, 1, CardSubtype.DRONE)
            .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)
            .withAbilities(List.of(
                    StaticAbility.of(new CanBlockOnlyIfAttackerMatchesPredicateEffect(
                    new PermanentHasKeywordPredicate(Keyword.FLYING),
                    "creatures with flying"))));

    public DesculptingBlast() {
        target(TargetFilters.nonlandPermanent())
                .addSpellEffect(ReturnToHandEffect.target())
                        .addSpellEffect(new ConditionalEffect(new TargetPermanentMatches(new PermanentIsAttackingPredicate()), DRONE));
    }
}
