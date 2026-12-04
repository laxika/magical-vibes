package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.condition.SpellXAtLeast;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "WAR", collectorNumber = "127")
@CardRegistration(set = "OTC", collectorNumber = "166")
public class FinaleOfPromise extends Card {

    public FinaleOfPromise() {
        CardPredicate instant = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardMaxManaValueXPredicate()));
        CardPredicate sorcery = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.SORCERY),
                new CardMaxManaValueXPredicate()));

        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY);
        setAllowSharedTargets(true);
        addCastFromGraveyard(instant);
        addCastFromGraveyard(sorcery);
    }

    /**
     * Up to one target card matching {@code filter}, cast for free and exiled instead of going to the graveyard; at
     * X 10 or more each spell cast this way is copied twice once both are cast.
     */
    private void addCastFromGraveyard(CardPredicate filter) {
        CastCardEffect cast = CastCardEffect.of(Subjects.targetCard(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                .withoutPayingItsManaCost()
                .exilingInsteadOfGraveyard();
        CastCardEffect castAndCopy = cast.copyingEach(2);
        target(new GraveyardCardPredicateTargetFilter(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1)
                .addSpellEffect(new ConditionalReplacementEffect(new SpellXAtLeast(10), cast, castAndCopy));
    }
}
