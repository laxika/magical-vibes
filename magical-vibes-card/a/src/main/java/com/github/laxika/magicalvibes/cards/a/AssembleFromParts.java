package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;

import java.util.List;
import java.util.Map;
import java.util.Set;

@CardRegistration(set = "YMID", collectorNumber = "25")
public class AssembleFromParts extends Card {

    public AssembleFromParts() {
        target(new GraveyardCardPredicateTargetFilter(
                new CardTypePredicate(CardType.CREATURE),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        addSpellEffect(new PerpetuallyGrantAbilitiesEffect(
                Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                List.of(new ActivatedAbility(
                        false,
                        "{1}{B}{B}",
                        List.of(
                                new ExileSelfFromGraveyardCost(),
                                PutCardsIntoLibraryEffect.shuffledIn(Subjects.sourceCard())
                                        .alwaysShuffling(Subjects.you()),
                                new CreateTokenCopyOfTargetPermanentEffect(List.of(CardSubtype.ZOMBIE), Set.of(), 4, 4,
                                        Map.of(), CardColor.BLACK, Set.of()).ofSource()),
                        "{1}{B}{B}, Exile this card from your graveyard: Shuffle it into its owner's library. Create a token that's a copy of it, "
                                + "except it's a 4/4 black Zombie in addition to its other types. Activate only as a sorcery.",
                        ActivationTimingRestriction.SORCERY_SPEED).withZones(AbilityZones.GRAVEYARD))));
    }
}
