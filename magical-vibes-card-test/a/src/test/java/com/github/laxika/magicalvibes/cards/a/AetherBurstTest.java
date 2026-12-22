package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MemoryPlunder;
import com.github.laxika.magicalvibes.cards.r.RabidElephant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherBurst.class, Island.class, MemoryPlunder.class, RabidElephant.class})
class AetherBurstTest extends BaseCardTest {

    @Test
    @DisplayName("Returns up to one plus the Aether Burst cards in all graveyards")
    void returnsUpToGraveyardCountAcrossAllGraveyards() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature2 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature3 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature4 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        harness.setGraveyard(player1, List.of(new AetherBurst(), new Island()));
        harness.setGraveyard(player2, List.of(new AetherBurst(), new AetherBurst()));
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0,
                List.of(creature1.getId(), creature2.getId(), creature3.getId(), creature4.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .filteredOn(c -> c.getName().equals("Rabid Elephant"))
                .hasSize(4);
    }

    @Test
    @DisplayName("Cannot choose more targets than the cast-time graveyard count allows")
    void rejectsTooManyTargets() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature2 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature3 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        harness.setGraveyard(player1, List.of(new AetherBurst(), new Island()));
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(creature1.getId(), creature2.getId(), creature3.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Allows choosing no creatures")
    void allowsChoosingNoCreatures() {
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, List.of());

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Aether Burst");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void rejectsNonCreatureTarget() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Returns one creature with no Aether Burst cards in graveyards")
    void returnsOneCreatureWithEmptyGraveyards() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RabidElephant());
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, List.of(creature.getId()));

        harness.assertNotOnBattlefield(player1, "Rabid Elephant");
        harness.assertInHand(player1, "Rabid Elephant");
        harness.assertInGraveyard(player1, "Aether Burst");
    }

    @Test
    @DisplayName("Allows fewer targets than the graveyard count permits")
    void allowsFewerThanMaximumTargets() {
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent unchosen = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        harness.setGraveyard(player1, List.of(new AetherBurst()));
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, List.of(chosen.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(unchosen);
        harness.assertInHand(player2, "Rabid Elephant");
    }

    @Test
    @DisplayName("Graveyard changes after casting do not reduce the chosen targets")
    void graveyardCountIsFixedAtCasting() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player1, new RabidElephant());
        Permanent creature2 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        harness.setGraveyard(player2, List.of(new AetherBurst()));
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, List.of(creature1.getId(), creature2.getId()));
        harness.setGraveyard(player2, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Rabid Elephant");
        harness.assertNotOnBattlefield(player2, "Rabid Elephant");
        harness.assertInHand(player1, "Rabid Elephant");
        harness.assertInHand(player2, "Rabid Elephant");
    }

    @Test
    @DisplayName("Still returns a legal target when another target leaves the battlefield")
    void resolvesRemainingLegalTarget() {
        Permanent departed = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent remaining = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        harness.setGraveyard(player1, List.of(new AetherBurst()));
        harness.setHand(player1, List.of(new AetherBurst()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of());
        harness.castInstant(player1, 0, List.of(departed.getId(), remaining.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(departed);
        harness.setGraveyard(player2, List.of(departed.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(remaining.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(departed.getCard());
    }

    @Test
    @CardUsed(MemoryPlunder.class)
    @DisplayName("Cast from a graveyard by another spell, it may target one creature plus one for each other Aether Burst")
    void castDuringResolutionCountsOtherAetherBursts() {
        Permanent creature1 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent creature2 = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        Permanent unchosen = harness.addToBattlefieldAndReturn(player2, new RabidElephant());
        AetherBurst cast = new AetherBurst();
        harness.setGraveyard(player2, List.of(cast, new AetherBurst()));
        harness.setHand(player2, List.of());
        castWithMemoryPlunder(cast);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(creature1.getId(), creature2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(unchosen);
        assertThat(gd.playerHands.get(player2.getId()))
                .containsExactlyInAnyOrder(creature1.getCard(), creature2.getCard());
    }

    @Test
    @CardUsed(MemoryPlunder.class)
    @DisplayName("Cast from a graveyard by another spell with X equal to one, it may be cast with no targets")
    void castDuringResolutionMayChooseNoTargets() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RabidElephant());
        AetherBurst cast = new AetherBurst();
        harness.setGraveyard(player2, List.of(cast));
        castWithMemoryPlunder(cast);

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(creature);
        harness.assertInGraveyard(player2, "Aether Burst");
        assertThat(gd.stack).isEmpty();
    }

    private void castWithMemoryPlunder(AetherBurst cast) {
        harness.setHand(player1, List.of(new MemoryPlunder()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player1, 0, cast.getId());
        harness.handleMayAbilityChosen(player1, true);
    }
}
