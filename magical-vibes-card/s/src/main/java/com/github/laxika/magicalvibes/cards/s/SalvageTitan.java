package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

import java.util.List;

@CardRegistration(set = "ALA", collectorNumber = "84")
@CardRegistration(set = "2XM", collectorNumber = "104")
public class SalvageTitan extends Card {

    public SalvageTitan() {
        // You may sacrifice three artifacts rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.of(3, new PermanentIsArtifactPredicate(), "artifacts"))));

        // Exile three artifact cards from your graveyard: Return this card from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                null,
                List.of(new ExileCardsFromGraveyardCost(3, CardType.ARTIFACT),
                        ReturnCardFromGraveyardEffect.builder()
                                .destination(GraveyardChoiceDestination.HAND)
                                .filter(new CardIsSelfPredicate())
                                .returnAll(true)
                                .build()),
                "Exile three artifact cards from your graveyard: Return Salvage Titan from your graveyard to your hand."));
    }
}
