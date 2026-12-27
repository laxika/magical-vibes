package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.cards.b.BlanchwoodArmor;
import com.github.laxika.magicalvibes.cards.c.CoralMerfolk;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.p.PhyrexianProcessor;
import com.github.laxika.magicalvibes.cards.w.WornPowerstone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ShowAndTell.class, CoralMerfolk.class, Forest.class, WornPowerstone.class,
        GloriousAnthem.class, BlanchwoodArmor.class, Disenchant.class, PhyrexianProcessor.class})
class ShowAndTellTest extends BaseCardTest {

    @Test
    @DisplayName("Each player chooses before cards enter together")
    void eachPlayerChoosesBeforeCardsEnterTogether() {
        CoralMerfolk creature = new CoralMerfolk();
        Forest land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), creature));
        harness.setHand(player2, List.of(land));
        castShowAndTell();

        PendingInteraction.HandCardPick firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());

        harness.handleHandCardChosen(player1, creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        PendingInteraction.HandCardPick secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());

        harness.handleHandCardChosen(player2, land);

        assertThat(countPermanents(player1, "Coral Merfolk")).isEqualTo(1);
        assertThat(countPermanents(player2, "Forest")).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining leaves the chosen card in hand and still places other choice")
    void decliningLeavesTheChosenCardInHandAndStillPlacesOtherChoice() {
        CoralMerfolk creature = new CoralMerfolk();
        Forest land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), creature));
        harness.setHand(player2, List.of(land));
        castShowAndTell();

        harness.handleHandCardChosen(player1, creature);
        harness.handleCardChosen(player2, -1);

        assertThat(countPermanents(player1, "Coral Merfolk")).isEqualTo(1);
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void nonPermanentCardsAreNotEligible() {
        harness.setHand(player1, List.of(new ShowAndTell(), new Disenchant()));
        harness.setHand(player2, List.of());
        castShowAndTell();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Disenchant");
        harness.assertInGraveyard(player1, "Show and Tell");
    }

    @Test
    @DisplayName("Offers artifact creature enchantment and land cards")
    void offersArtifactCreatureEnchantmentAndLandCards() {
        WornPowerstone artifact = new WornPowerstone();
        CoralMerfolk creature = new CoralMerfolk();
        GloriousAnthem enchantment = new GloriousAnthem();
        Forest land = new Forest();
        Disenchant instant = new Disenchant();
        harness.setHand(player1, List.of(new ShowAndTell(), artifact, creature, enchantment, land, instant));
        harness.setHand(player2, List.of());
        castShowAndTell();

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(harness.offeredHandCardIds()).containsExactly(
                artifact.getId(), creature.getId(), enchantment.getId(), land.getId());

        harness.handleHandCardChosen(player1, enchantment);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Glorious Anthem");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Worn Powerstone", "Coral Merfolk", "Forest", "Disenchant");
    }

    @Test
    @DisplayName("Puts an aura onto the battlefield attached to a chosen creature")
    void putsAnAuraOntoTheBattlefieldAttachedToAChosenCreature() {
        CoralMerfolk creature = new CoralMerfolk();
        BlanchwoodArmor aura = new BlanchwoodArmor();
        harness.addToBattlefield(player1, creature);
        harness.setHand(player1, List.of(new ShowAndTell(), aura));
        harness.setHand(player2, List.of());
        castShowAndTell();

        harness.handleHandCardChosen(player1, aura);

        assertThat(findPermanent(player1, "Blanchwood Armor").getAttachedTo()).isEqualTo(findPermanent(player1, "Coral Merfolk").getId());
    }

    private void castShowAndTell() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Chooses aura attachment before either players card enters")
    void choosesAuraAttachmentBeforeEitherPlayersCardEnters() {
        var first = harness.addToBattlefieldAndReturn(player1, new CoralMerfolk());
        var second = harness.addToBattlefieldAndReturn(player2, new CoralMerfolk());
        Card aura = new BlanchwoodArmor();
        Card land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), aura));
        harness.setHand(player2, List.of(land));
        castShowAndTell();
        harness.handleHandCardChosen(player1, aura);
        harness.handleHandCardChosen(player2, land);

        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
        harness.assertNotOnBattlefield(player2, "Forest");
        harness.handlePermanentChosen(player1, second.getId());

        assertThat(findPermanent(player1, "Blanchwood Armor").getAttachedTo()).isEqualTo(second.getId());
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Aura cannot attach to creature entering in the same batch")
    void auraCannotAttachToCreatureEnteringInTheSameBatch() {
        Card aura = new BlanchwoodArmor();
        Card creature = new CoralMerfolk();
        harness.setHand(player1, List.of(new ShowAndTell(), aura));
        harness.setHand(player2, List.of(creature));
        castShowAndTell();
        harness.handleHandCardChosen(player1, aura);
        harness.handleHandCardChosen(player2, creature);

        harness.assertOnBattlefield(player2, "Coral Merfolk");
        harness.assertNotOnBattlefield(player1, "Blanchwood Armor");
        assertThat(gd.playerHands.get(player1.getId())).contains(aura);
    }

    @Test
    @DisplayName("Both players may decline without moving their cards")
    void bothPlayersMayDeclineWithoutMovingTheirCards() {
        Card creature = new CoralMerfolk();
        Card land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), creature));
        harness.setHand(player2, List.of(land));
        castShowAndTell();

        harness.handleCardChosen(player1, -1);
        harness.handleCardChosen(player2, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(land);
        harness.assertNotOnBattlefield(player1, "Coral Merfolk");
        harness.assertNotOnBattlefield(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Show and Tell");
    }

    @Test
    @DisplayName("Artifact keeps its enters tapped ability without paying its mana cost")
    void artifactKeepsItsEntersTappedAbilityWithoutPayingItsManaCost() {
        Card artifact = new WornPowerstone();
        harness.setHand(player1, List.of(new ShowAndTell()));
        harness.setHand(player2, List.of(artifact));
        castShowAndTell();

        harness.handleHandCardChosen(player2, artifact);

        harness.assertOnBattlefield(player2, "Worn Powerstone");
        assertThat(findPermanent(player2, "Worn Powerstone").isTapped()).isTrue();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Processor offers its as enters life payment")
    void processorOffersItsAsEntersLifePayment() {
        Card processor = new PhyrexianProcessor();
        Card land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), processor));
        harness.setHand(player2, List.of(land));
        harness.setLife(player1, 20);
        castShowAndTell();
        harness.handleHandCardChosen(player1, processor);
        harness.handleHandCardChosen(player2, land);

        var payment = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(payment).isNotNull();
        assertThat(payment.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, "5");

        harness.assertLife(player1, 15);
        assertThat(findPermanent(player1, "Phyrexian Processor").getChosenNumber()).isEqualTo(5);
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The cards a player could put in, and the one chosen, stay hidden while the other player chooses")
    void choicesStayHiddenUntilTheCardsEnter() {
        CoralMerfolk creature = new CoralMerfolk();
        WornPowerstone artifact = new WornPowerstone();
        Forest land = new Forest();
        harness.setHand(player1, List.of(new ShowAndTell(), creature, artifact));
        harness.setHand(player2, List.of(land));
        castShowAndTell();

        assertHiddenFrom(player2, creature, artifact);
        harness.handleHandCardChosen(player1, creature);
        assertHiddenFrom(player2, creature, artifact);
        assertHiddenFrom(player1, land);

        harness.handleHandCardChosen(player2, land);
        harness.assertOnBattlefield(player1, "Coral Merfolk");
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Three players choose in turn order, no choice is named, and the cards enter at once")
    void threePlayersChooseInTurnOrderAndTheCardsEnterAtOnce() {
        Player player3 = harness.addOpponent("Charlie");
        CoralMerfolk creature = new CoralMerfolk();
        Forest land = new Forest();
        WornPowerstone artifact = new WornPowerstone();
        harness.setHand(player1, List.of(new ShowAndTell(), creature));
        harness.setHand(player2, List.of(land));
        harness.setHand(player3, List.of(artifact));
        castShowAndTell();

        for (var turn : List.of(java.util.Map.entry(player1, creature), java.util.Map.entry(player2, land),
                java.util.Map.entry(player3, artifact))) {
            assertThat(gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class).playerId())
                    .isEqualTo(turn.getKey().getId());
            for (Player player : List.of(player1, player2, player3)) {
                assertThat(gd.playerBattlefields.get(player.getId())).isEmpty();
            }
            assertThat(gameLogContains("Coral Merfolk")).isFalse();
            assertThat(gameLogContains("Forest")).isFalse();
            harness.handleHandCardChosen(turn.getKey(), turn.getValue());
        }

        harness.assertOnBattlefield(player1, "Coral Merfolk");
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player3, "Worn Powerstone");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
