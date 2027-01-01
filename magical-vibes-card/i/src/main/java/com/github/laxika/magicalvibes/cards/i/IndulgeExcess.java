package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.e.Excess;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Indulge // Excess — front half (Indulge).
 * Sorcery — Whenever a creature you control attacks this turn, create a tapped and attacking
 * Citizen token.
 */
@CardRegistration(set = "NCC", collectorNumber = "46")
public class IndulgeExcess extends Card {

    public IndulgeExcess() {
        setBackFaceCard(new Excess());

        addSpellEffect(new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(
                Triggers.creatureYouControlAttacks(),
                new CreateTokensAttackingEffect(1,
                        CreateTokenEffect.creature("Citizen", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                                CardSubtype.CITIZEN)
                                .tappedAndAttacking()))));
    }

    @Override
    public String getBackFaceClassName() {
        return "Excess";
    }
}
