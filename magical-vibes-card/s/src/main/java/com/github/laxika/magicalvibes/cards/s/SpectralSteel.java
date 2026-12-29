package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "30")
@CardRegistration(set = "WOC", collectorNumber = "75")
public class SpectralSteel extends Card {

    public SpectralSteel() {
        // Enchant creature
        target(TargetFilters.creature()).addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));

        // {1}{W}, Exile this card from your graveyard: Return another target Aura or Equipment card
        // from your graveyard to your hand.
        CardPredicate anotherAuraOrEquipment = new CardAllOfPredicate(List.of(
                new CardAnyOfPredicate(List.of(
                        new CardSubtypePredicate(CardSubtype.AURA),
                        new CardSubtypePredicate(CardSubtype.EQUIPMENT))),
                new CardNotPredicate(new CardIsSelfPredicate())));
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}{W}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                anotherAuraOrEquipment,
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())
                ),
                "{1}{W}, Exile this card from your graveyard: Return another target Aura or Equipment "
                        + "card from your graveyard to your hand."
        ));
    }
}
