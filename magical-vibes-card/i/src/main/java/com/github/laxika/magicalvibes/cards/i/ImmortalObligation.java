package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUnlessPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.GoadEquippedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectsToCounterBearersEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantBlockMatchingCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

import java.util.List;

@CardRegistration(set = "MKC", collectorNumber = "10")
@CardRegistration(set = "MKC", collectorNumber = "321")
public class ImmortalObligation extends Card {

    public ImmortalObligation() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.targetCard(
                new CardTypePredicate(CardType.CREATURE),
                GraveyardSearchScope.OPPONENT_GRAVEYARD))
                .withCounters(CounterType.DUTY, 1));

        addSpellEffect(new GrantEffectsToCounterBearersEffect(CounterType.DUTY, List.of(
                GoadEquippedCreatureEffect.matching(new PermanentHasCountersPredicate(CounterType.DUTY)),
                new CreaturesCantAttackControllerUnlessPredicateEffect(
                        new PermanentNotPredicate(new PermanentTruePredicate()), false, null, true),
                new MatchingCreaturesCantBlockMatchingCreaturesEffect(
                        new PermanentHasCountersPredicate(CounterType.DUTY),
                        new PermanentControlledBySourceControllerPredicate(),
                        "Creatures with duty counters can't block creatures you control")),
                true));
    }
}
