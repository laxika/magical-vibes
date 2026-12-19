package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.s.SalvationColossus;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Activating an ability follows the same steps whatever zone its source is in (CR 602.2, 602.2b): every cost is
 * checked before any is paid, and every cost increase applies to it.
 */
class ActivationAcrossZonesTest extends BaseCardTest {

    /** A creature card with "{1}, Pay {E}{E}: You gain 1 life." that works only from its owner's graveyard. */
    private static Card graveyardEnergyCard() {
        Card card = new Card();
        card.setName("Test Energy Revenant");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.BLACK);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, "{1}",
                List.of(new PayEnergyCost(2), new GainLifeEffect(1)),
                "{1}, Pay {E}{E}: You gain 1 life."));
        return card;
    }

    @Nested
    @DisplayName("Graveyard")
    class Graveyard {

        @Test
        @DisplayName("A refused graveyard activation keeps the mana it would have spent")
        void refusedActivationKeepsMana() {
            harness.setGraveyard(player1, List.of(graveyardEnergyCard()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("energy");

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Suppression Field's tax applies to a graveyard ability that has no mana cost")
        void activationTaxAppliesWithoutManaCost() {
            harness.addToBattlefield(player2, new SuppressionField());
            harness.setGraveyard(player1, List.of(new SalvationColossus()));
            gd.playerEnergyCounters.put(player1.getId(), 8);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(8);
            harness.assertInGraveyard(player1, "Salvation Colossus");
        }

        @Test
        @DisplayName("Paying Suppression Field's tax lets a graveyard ability without a mana cost be activated")
        void activationTaxIsPaidWithoutManaCost() {
            harness.addToBattlefield(player2, new SuppressionField());
            harness.setGraveyard(player1, List.of(new SalvationColossus()));
            gd.playerEnergyCounters.put(player1.getId(), 8);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.activateGraveyardAbility(player1, 0);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
            assertThat(gd.stack).hasSize(1);
        }
    }
}
