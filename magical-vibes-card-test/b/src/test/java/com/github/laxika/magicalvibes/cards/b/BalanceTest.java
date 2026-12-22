package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LivingLands;
import com.github.laxika.magicalvibes.cards.n.Nightmare;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Balance.class, Bloodbriar.class, Forest.class, GrizzlyBears.class, LivingLands.class, Nightmare.class,
        Plains.class, Swamp.class, TamiyoCollectorOfTales.class})
class BalanceTest extends BaseCardTest {

    @Test
    @DisplayName("Counts zero-toughness creatures until Balance finishes resolving")
    void doesNotCheckStateBasedActionsBetweenCategories() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addToBattlefield(player1, new Swamp());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player1, new Nightmare());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handlePermanentChosen(player1, plains.getId());

        // Nightmare still counts during resolution, even though it now has zero toughness.
        harness.assertOnBattlefield(player1, "Nightmare");
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, creatureIds(player2, 1).getFirst());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(creatureCount(player2)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Nightmare");
    }

    @Test
    @DisplayName("Sacrifices a land creature kept as a land when it isn't also kept as a creature")
    void sacrificesLandCreatureKeptOnlyAsLand() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addToBattlefield(player1, new LivingLands());
        Permanent keptLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handlePermanentChosen(player1, keptLand.getId());

        // The kept Forest is still a creature, so player1 has two creatures against player2's one.
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validPermanentIds()).containsExactlyInAnyOrder(keptLand.getId(), bears.getId());
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isZero();
        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(landCount(player2)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't count a land creature sacrificed as a land when creatures are counted")
    void doesNotCountLandCreatureSacrificedAsLand() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addToBattlefield(player1, new LivingLands());
        harness.addToBattlefield(player1, new Forest());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handlePermanentChosen(player1, plains.getId());

        // The Forest is gone before creatures are counted, so player1 has none and player2 loses their only one.
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Forest");
        harness.assertOnBattlefield(player1, "Plains");
        harness.assertOnBattlefield(player2, "Plains");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Leaves equal land, hand, and creature counts unchanged")
    void leavesEqualCountsUnchanged() {
        harness.setHand(player1, List.of(new Balance(), new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (Player player : List.of(player1, player2)) {
            harness.addToBattlefield(player, new Forest());
            harness.addToBattlefield(player, new GrizzlyBears());
        }

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        for (Player player : List.of(player1, player2)) {
            assertThat(landCount(player)).isEqualTo(1);
            assertThat(creatureCount(player)).isEqualTo(1);
            assertThat(gd.playerHands.get(player.getId())).hasSize(1);
        }
    }

    private List<UUID> landIds(Player player, int limit) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .limit(limit)
                .map(Permanent::getId)
                .toList();
    }

    private List<UUID> creatureIds(Player player, int limit) {
        return findPermanents(player, "Grizzly Bears").stream()
                .limit(limit)
                .map(Permanent::getId)
                .toList();
    }

    private long creatureCount(Player player) {
        return countPermanents(player, "Grizzly Bears");
    }

    private long landCount(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.LAND))
                .count();
    }

    @Test
    @DisplayName("Each player keeps lands down to the fewest any player controls, of their choice")
    void balancesLandsDownToFewest() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        harness.castAndResolveSorcery(player1, 0, 0);

        // fewest = 2, so player1 keeps 2 lands of their choice and sacrifices the other 3.
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        List<UUID> kept = landIds(player1, 2);

        harness.handleMultiplePermanentsChosen(player1, kept);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landIds(player1, 5)).containsExactlyElementsOf(kept);
        assertThat(landCount(player2)).isEqualTo(2);
    }

    @Test
    @DisplayName("When a player controls no lands, everyone sacrifices all their lands with no choice")
    void balancesLandsToZeroWithNoPrompt() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        // player2 controls no lands -> fewest = 0.

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(0);
    }

    @Test
    @DisplayName("Each player discards down to the smallest hand size, of their choice")
    void balancesHandsDownToFewest() {
        // After casting Balance the caster's hand holds three cards; player2 holds one.
        harness.setHand(player1, new ArrayList<>(List.of(
                new Balance(), new GrizzlyBears(), new Forest(), new Forest())));
        harness.setHand(player2, new ArrayList<>(List.of(new Forest())));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        // fewest hand = 1, so player1 discards 3 - 1 = 2 cards; player2 discards none.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).playerId())
                .isEqualTo(player1.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Each player keeps creatures down to the fewest any player controls, of their choice")
    void balancesCreaturesDownToFewest() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears());
        }
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);

        // fewest = 1, so player1 keeps 1 creature of their choice and sacrifices the other 2.
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        UUID kept = creatureIds(player1, 3).get(2);

        harness.handlePermanentChosen(player1, kept);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(creatureIds(player1, 3)).containsExactly(kept);
        assertThat(creatureCount(player2)).isEqualTo(1);
    }

    @Test
    @DisplayName("Runs lands, discard, then creatures in order for the caster")
    void runsAllThreeStepsInOrder() {
        // After casting Balance the caster holds two cards; player2 holds one -> discard 1.
        harness.setHand(player1, new ArrayList<>(List.of(new Balance(), new GrizzlyBears(), new Forest())));
        harness.setHand(player2, new ArrayList<>(List.of(new Forest())));
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Forest()); // player2 has 1 land -> sacrifice 2
        }
        harness.addToBattlefield(player2, new Forest());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears()); // player2 has 0 -> sacrifice all 3
        }

        harness.castAndResolveSorcery(player1, 0, 0);

        // 1) Lands: fewest 1 -> keep 1 (choice), sacrifice 2.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, landIds(player1, 1).getFirst());

        // 2) Discard one card (fewest hand 1, caster holds 2).
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        // 3) Creatures: fewest 0 -> sacrifice all three with no prompt.
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(creatureCount(player1)).isEqualTo(0);
    }

    @Test
    @DisplayName("Lets the nonactive player choose the lands and creatures to keep and the cards to discard")
    void letsNonactivePlayerChooseEachExcessCategory() {
        harness.setHand(player1, List.of(new Balance(), new Forest()));
        harness.setHand(player2, List.of(new Forest(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addToBattlefield(player1, new Forest());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new Forest());
        }
        harness.addToBattlefield(player1, new GrizzlyBears());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new GrizzlyBears());
        }

        harness.castAndResolveSorcery(player1, 0, 0);

        PendingInteraction.PermanentChoice landChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(landChoice).isNotNull();
        assertThat(landChoice.playerId()).isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, landIds(player2, 1).getFirst());

        PendingInteraction.DiscardChoice discardChoice =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(discardChoice).isNotNull();
        assertThat(discardChoice.playerId()).isEqualTo(player2.getId());
        assertThat(discardChoice.remainingCount()).isEqualTo(2);
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 1);

        PendingInteraction.PermanentChoice creatureChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(creatureChoice).isNotNull();
        assertThat(creatureChoice.playerId()).isEqualTo(player2.getId());
        harness.handlePermanentChosen(player2, creatureIds(player2, 1).getFirst());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(1);
        assertThat(landCount(player2)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers a sacrifice ability when a chosen permanent is sacrificed")
    void triggersSacrificeAbilityForChosenPermanent() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        Permanent bloodbriar = addCreatureReady(player1, new Bloodbriar());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());

        harness.handlePermanentChosen(player1, landIds(player1, 1).getFirst());
        harness.passBothPriorities();

        assertThat(bloodbriar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not force an opponent with Tamiyo to sacrifice permanents")
    void respectsOpponentEffectsCantCauseSacrifice() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        Permanent tamiyo = harness.addToBattlefieldAndReturn(player2, new TamiyoCollectorOfTales());
        tamiyo.setCounterCount(CounterType.LOYALTY, 5);
        harness.addToBattlefield(player2, new Forest());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player2, "Tamiyo, Collector of Tales");
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Does not force an opponent with Tamiyo to discard cards")
    void respectsOpponentEffectsCantCauseDiscard() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        Permanent tamiyo = harness.addToBattlefieldAndReturn(player2, new TamiyoCollectorOfTales());
        tamiyo.setCounterCount(CounterType.LOYALTY, 5);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertOnBattlefield(player2, "Tamiyo, Collector of Tales");
    }

    @Test
    @DisplayName("Triggers for another permanent sacrificed at the same time")
    void triggersForAnotherPermanentSacrificedSimultaneously() {
        harness.setHand(player1, List.of(new Balance()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        addCreatureReady(player1, new Bloodbriar());
        harness.addToBattlefield(player1, new GrizzlyBears());

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Bloodbriar");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gameLogContains("Bloodbriar's ability triggers.")).isTrue();
    }
}
