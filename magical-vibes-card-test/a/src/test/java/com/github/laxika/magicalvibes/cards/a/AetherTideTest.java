package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.cards.t.TheInfamousCruelclaw;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherTide.class, RagingGoblin.class, Spellbook.class, TheInfamousCruelclaw.class})
class AetherTideTest extends BaseCardTest {

    @Test
    @DisplayName("X=2 discards two creature cards and returns two target creatures")
    void returnsXCreaturesForTwoDiscardedCreatures() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        List<UUID> targetIds = gd.playerBattlefields.get(player2.getId()).stream()
                .map(permanent -> permanent.getId()).toList();

        harness.castSorceryWithDiscards(player1, 0, 2, targetIds, List.of(1, 2));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aether Tide");
        harness.assertInHand(player2, "Raging Goblin");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card.getName().equals("Raging Goblin")).hasSize(2);
    }

    @Test
    @DisplayName("X=0 discards nothing and returns no creatures")
    void xZeroDoesNothing() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castSorceryWithDiscards(player1, 0, 0, List.of(), List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Raging Goblin");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Cannot discard a noncreature card to pay the additional cost")
    void cannotDiscardNoncreatureCard() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new Spellbook()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player2, "Raging Goblin");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, List.of(targetId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a creature card");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        harness.addToBattlefield(player2, new Spellbook());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        UUID targetId = harness.getPermanentId(player2, "Spellbook");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, List.of(targetId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creatures");
    }

    @Test
    @DisplayName("Cannot target more creatures than X")
    void cannotTargetMoreThanX() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        List<UUID> targetIds = gd.playerBattlefields.get(player2.getId()).stream()
                .map(permanent -> permanent.getId()).toList();

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, targetIds, List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must target between");
    }

    @Test
    @DisplayName("Cannot target fewer creatures than X")
    void cannotTargetFewerThanX() {
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        UUID targetId = harness.getPermanentId(player2, "Raging Goblin");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 2, List.of(targetId), List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must target between");
    }

    @Test
    @DisplayName("Discards are paid as the spell is cast, and the targets can have different controllers")
    void discardsArePaidBeforeResolutionAndTargetsCanHaveDifferentControllers() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new RagingGoblin(), new AetherTide(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        List<UUID> targets = List.of(harness.getPermanentId(player1, "Raging Goblin"),
                harness.getPermanentId(player2, "Raging Goblin"));
        harness.castSorceryWithDiscards(player1, 1, 2, targets, List.of(0, 2));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        harness.assertOnBattlefield(player1, "Raging Goblin");
        harness.assertOnBattlefield(player2, "Raging Goblin");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Raging Goblin");
        harness.assertNotOnBattlefield(player2, "Raging Goblin");
        harness.assertInHand(player1, "Raging Goblin");
        harness.assertInHand(player2, "Raging Goblin");
        harness.assertInGraveyard(player1, "Aether Tide");
    }

    @Test
    @DisplayName("Cannot be cast by discarding fewer creature cards than X")
    void cannotPayWithFewerDiscardsThanX() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        List<UUID> targets = List.of(harness.getPermanentId(player1, "Raging Goblin"),
                harness.getPermanentId(player2, "Raging Goblin"));
        assertThatThrownBy(() -> harness.castSorceryWithDiscards(player1, 0, 2, targets, List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard 2");
    }

    @Test
    @DisplayName("Cannot discard the same creature card twice to pay the additional cost")
    void cannotDiscardTheSameCreatureCardTwice() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        List<UUID> targets = List.of(harness.getPermanentId(player1, "Raging Goblin"),
                harness.getPermanentId(player2, "Raging Goblin"));
        assertThatThrownBy(() -> harness.castSorceryWithDiscards(player1, 0, 2, targets, List.of(1, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate cards chosen to discard");
    }

    @Test
    @DisplayName("Cannot target the same creature twice")
    void cannotTargetTheSameCreatureTwice() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(player1, 0, 2,
                List.of(creature.getId(), creature.getId()), List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Still returns the remaining target when another target has left the battlefield")
    void returnsRemainingLegalTarget() {
        Permanent departed = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent remaining = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin(), new RagingGoblin()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorceryWithDiscards(player1, 0, 2,
                List.of(departed.getId(), remaining.getId()), List.of(1, 2));
        gd.playerBattlefields.get(player2.getId()).remove(departed);
        harness.setGraveyard(player2, List.of(departed.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(remaining.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(departed.getCard());
    }

    @Test
    @DisplayName("Returns a creature to its owner's hand, not its controller's")
    void returnsStolenCreatureToItsOwner() {
        Permanent stolen = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        setOwnerAndController(stolen, player1, player2);
        harness.setHand(player1, List.of(new AetherTide(), new RagingGoblin()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castSorceryWithDiscards(player1, 0, 1, List.of(stolen.getId()), List.of(1));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(stolen.getCard());
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({AetherTide.class, RagingGoblin.class, TheInfamousCruelclaw.class})
    @DisplayName("Exiled by The Infamous Cruelclaw, it may be cast with X equal to 0 and no targets")
    void cruelclawOffersCastWithXZero() {
        AetherTide tide = new AetherTide();
        harness.setLibrary(player1, List.of(tide));
        harness.setHand(player1, List.of(new RagingGoblin()));
        Permanent cruelclaw = addCreatureReady(player1, new TheInfamousCruelclaw());
        cruelclaw.setAttacking(true);

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(tide);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
    }

    @Test
    @CardUsed({AetherTide.class, RagingGoblin.class, TheInfamousCruelclaw.class})
    @DisplayName("Cast with The Infamous Cruelclaw, its X is 0, so it asks for no target even though creatures could be targeted")
    void cruelclawCastsWithXZeroAndNoTargets() {
        AetherTide tide = new AetherTide();
        harness.setLibrary(player1, List.of(tide));
        harness.setHand(player1, List.of(new RagingGoblin()));
        Permanent goblin = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        Permanent cruelclaw = addCreatureReady(player1, new TheInfamousCruelclaw());
        cruelclaw.setAttacking(true);

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getId()).isEqualTo(tide.getId());
            assertThat(entry.getTargetIds()).isEmpty();
        });
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(goblin);
        harness.assertInGraveyard(player1, "Aether Tide");
    }

    @Test
    @DisplayName("X above one hundred still returns exactly X creatures")
    void xAboveOneHundredStillReturnsExactlyXCreatures() {
        harness.setHand(player2, List.of());
        List<Card> hand = new ArrayList<>();
        hand.add(new AetherTide());
        List<Integer> discards = new ArrayList<>();
        for (int i = 1; i <= 101; i++) {
            hand.add(new RagingGoblin());
            discards.add(i);
            harness.addToBattlefield(player2, new RagingGoblin());
        }
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 101);
        List<UUID> targets = gd.playerBattlefields.get(player2.getId()).stream()
                .map(permanent -> permanent.getId()).toList();

        harness.castSorceryWithDiscards(player1, 0, 101, targets, discards);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(101);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card.getName().equals("Raging Goblin")).hasSize(101);
    }
}
