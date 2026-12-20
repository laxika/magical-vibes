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
 * checked before any is paid, and every cost increase applies to it. A restriction on an ability's use ("Activate
 * only once each turn", "Activate only once") counts the activations of the object whose ability it is, in whatever
 * zone that object is (CR 602.5b), and a card that moves to another zone is a new object that may activate it again
 * (CR 400.7).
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

    /**
     * A card with "{0}: You gain 1 life." and "{0}: You gain 2 life. {@code limit}" that both work only from
     * {@code zones}; {@code limit} applies one of {@link ActivatedAbility}'s use restrictions.
     */
    private static Card limitedCard(AbilityZones zones, java.util.function.UnaryOperator<ActivatedAbility> limit,
                                    String limitText) {
        Card card = new Card();
        card.setName("Test Limited Relic");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.BLACK);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(zones, new ActivatedAbility(false, null,
                List.of(new GainLifeEffect(1)), "{0}: You gain 1 life."));
        card.addActivatedAbility(zones, limit.apply(new ActivatedAbility(false, null,
                List.of(new GainLifeEffect(2)), "{0}: You gain 2 life. " + limitText)));
        return card;
    }

    private static Card onceEachTurnCard(AbilityZones zones) {
        return limitedCard(zones, ability -> ability.withMaxActivationsPerTurn(1),
                "Activate only once each turn.");
    }

    private int life() {
        return gd.playerLifeTotals.get(player1.getId());
    }

    @Nested
    @DisplayName("Graveyard")
    class Graveyard {

        @Test
        @DisplayName("An ability activated only once each turn is refused the second time that turn")
        void onceEachTurnRefusedSecondTime() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("An ability activated only once each turn may be activated again the next turn")
        void onceEachTurnAllowedNextTurn() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            harness.beginTurnOf(player2);
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }

        @Test
        @DisplayName("Activating another ability of the card doesn't reset the once-each-turn count")
        void countSurvivesUnrelatedActivation() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();
            harness.activateGraveyardAbility(player1, 0, 0);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(23);
        }

        @Test
        @DisplayName("A card that left the graveyard and returned is a new object that may activate it again")
        void cardThatReturnedMayActivateAgain() {
            Card card = onceEachTurnCard(AbilityZones.GRAVEYARD);
            harness.setGraveyard(player1, List.of(card));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            gd.playerGraveyards.get(player1.getId()).remove(card);
            gd.markGraveyardExit(card.getId());
            gd.playerGraveyards.get(player1.getId()).add(card);
            gd.markGraveyardEntry(card);
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }

        @Test
        @DisplayName("An ability activated only once is refused on a later turn")
        void onceRefusedOnLaterTurn() {
            harness.setGraveyard(player1, List.of(limitedCard(AbilityZones.GRAVEYARD,
                    ability -> ability.withMaxActivationsPerGame(1), "Activate only once.")));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            harness.beginTurnOf(player2);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once");
            assertThat(life()).isEqualTo(22);
        }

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

    @Nested
    @DisplayName("Exile")
    class Exile {

        @Test
        @DisplayName("An ability of a card in exile activated only once each turn is refused the second time")
        void onceEachTurnRefusedSecondTime() {
            Card card = limitedCard(AbilityZones.EXILE, ability -> ability.withMaxActivationsPerTurn(1),
                    "Activate only once each turn.");
            gd.addToExile(player1.getId(), card);
            harness.ensurePriority(player1);
            gs.activateExiledAbility(gd, player1, card.getId(), 1, null, null);
            harness.passBothPriorities();

            harness.ensurePriority(player1);
            assertThatThrownBy(() -> gs.activateExiledAbility(gd, player1, card.getId(), 1, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }
    }

    @Nested
    @DisplayName("Hand")
    class Hand {

        private Card handCard() {
            Card card = new Card();
            card.setName("Test Revealed Relic");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}");
            card.setColor(CardColor.WHITE);
            card.setPower(1);
            card.setToughness(1);
            card.addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, null,
                    List.of(new GainLifeEffect(2)), "{0}: You gain 2 life. Activate only once each turn.", 1)
                    .withSourceStaysInHand());
            return card;
        }

        @Test
        @DisplayName("A hand ability activated only once each turn is refused the second time that turn")
        void onceEachTurnRefusedSecondTime() {
            harness.setHand(player1, List.of(handCard()));
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("A card that left the hand and returned is a new object that may activate it again")
        void cardThatReturnedMayActivateAgain() {
            Card card = handCard();
            harness.setHand(player1, List.of(card));
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            gd.playerHands.get(player1.getId()).remove(card);
            gd.addCardToHand(player1.getId(), card);
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }
    }
}
