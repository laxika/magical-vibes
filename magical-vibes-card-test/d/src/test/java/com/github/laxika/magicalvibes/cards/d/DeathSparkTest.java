package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AgentOfStromgald;
import com.github.laxika.magicalvibes.cards.a.ArcaneDenial;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.h.HymnToTourach;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DeathSpark.class, AgentOfStromgald.class, ArcaneDenial.class, CatharticReunion.class, DeliriumSkeins.class,
        HymnToTourach.class, MindRot.class})
class DeathSparkTest extends BaseCardTest {

    /**
     * Both players have a way to make mana, so every "you may pay" in this class is asked and the test answers it with
     * the mana it adds (or without it); a payer with no way at all to pay isn't asked (CR 118.3, 608.2d).
     */
    @BeforeEach
    void everyPayerHasAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Deals 1 damage to a player")
    void dealsOneDamageToPlayer() {
        harness.setHand(player1, List.of(new DeathSpark()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Deals 1 damage to a creature, killing a 1-toughness creature")
    void killsSmallCreature() {
        harness.setHand(player1, List.of(new DeathSpark()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addToBattlefield(player2, new AgentOfStromgald());
        UUID victim = harness.getPermanentId(player2, "Agent of Stromgald");

        harness.castInstant(player1, 0, victim);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Agent of Stromgald");
    }

    @Test
    @DisplayName("Upkeep trigger offers the {1} payment when a creature card is directly above it")
    void triggersWithCreatureDirectlyAbove() {
        harness.setGraveyard(player1, List.of(new DeathSpark(), new AgentOfStromgald()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{1}");
    }

    @Test
    @DisplayName("Paying {1} returns it from the graveyard to its owner's hand")
    void payingReturnsToHand() {
        DeathSpark spark = new DeathSpark();
        harness.setGraveyard(player1, List.of(spark, new AgentOfStromgald()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(spark.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(spark.getId()));
    }

    @Test
    @DisplayName("Declining keeps it in the graveyard")
    void decliningKeepsInGraveyard() {
        DeathSpark spark = new DeathSpark();
        harness.setGraveyard(player1, List.of(spark, new AgentOfStromgald()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(spark.getId()));
    }

    @Test
    @DisplayName("Does not trigger when the card directly above is not a creature")
    void doesNotTriggerWithNoncreatureDirectlyAbove() {
        harness.setGraveyard(player1, List.of(new DeathSpark(), new ArcaneDenial(), new AgentOfStromgald()));

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when it is the top card of the graveyard")
    void doesNotTriggerWhenOnTop() {
        harness.setGraveyard(player1, List.of(new AgentOfStromgald(), new DeathSpark()));

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Does not return it if the condition is false when the ability resolves")
    void doesNotReturnWhenConditionFailsBeforeResolution() {
        DeathSpark spark = new DeathSpark();
        harness.setGraveyard(player1, List.of(spark, new AgentOfStromgald()));

        advanceToUpkeep(player1);
        harness.setGraveyard(player1, List.of(spark));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Death Spark");
    }

    @Test
    @DisplayName("Does not trigger during an opponent's upkeep")
    void doesNotTriggerOnOpponentUpkeep() {
        harness.setGraveyard(player1, List.of(new DeathSpark(), new AgentOfStromgald()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Returns only the triggering copy and spends exactly one mana")
    void returnsOnlyTriggeringCopy() {
        DeathSpark buriedSpark = new DeathSpark();
        DeathSpark eligibleSpark = new DeathSpark();
        harness.setGraveyard(player1, List.of(buriedSpark, new ArcaneDenial(),
                eligibleSpark, new AgentOfStromgald(), new ArcaneDenial()));

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.UPKEEP, () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(gd.playerHands.get(player1.getId())).contains(eligibleSpark).doesNotContain(buriedSpark);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(buriedSpark).doesNotContain(eligibleSpark);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adding a creature above it after upkeep begins does not create a trigger")
    void becomingEligibleAfterUpkeepDoesNotTrigger() {
        DeathSpark spark = new DeathSpark();
        harness.setGraveyard(player1, List.of(spark));

        advanceToUpkeep(player1);
        harness.setGraveyard(player1, List.of(spark, new AgentOfStromgald()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Death Spark");
        harness.assertNotInHand(player1, "Death Spark");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Another creature becoming directly above it still satisfies the condition")
    void differentCreatureAboveStillAllowsReturn() {
        DeathSpark spark = new DeathSpark();
        AgentOfStromgald firstCreature = new AgentOfStromgald();
        AgentOfStromgald secondCreature = new AgentOfStromgald();
        harness.setGraveyard(player1, List.of(spark, firstCreature, secondCreature));

        advanceToUpkeep(player1);
        harness.setGraveyard(player1, List.of(spark, secondCreature));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Death Spark");
        harness.assertNotInGraveyard(player1, "Death Spark");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(secondCreature);
    }

    @Test
    @DisplayName("Its owner orders it and another card one effect made them discard together")
    void ownerOrdersItWithACardDiscardedByOneEffect() {
        DeathSpark spark = new DeathSpark();
        harness.setHand(player1, List.of(spark, new AgentOfStromgald()));
        harness.setHand(player2, List.of(new MindRot()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 1);
        harness.handleCardChosen(player1, 0);

        putDeathSparkFirst(spark);
    }

    @Test
    @DisplayName("Its owner orders it and another card discarded together at random")
    void ownerOrdersItWithACardDiscardedAtRandom() {
        DeathSpark spark = new DeathSpark();
        harness.setHand(player1, List.of(spark, new AgentOfStromgald()));
        harness.setHand(player2, List.of(new HymnToTourach()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, player1.getId());

        putDeathSparkFirst(spark);
    }

    @Test
    @DisplayName("Its owner orders it and another card discarded together as a cost")
    void ownerOrdersItWithACardDiscardedAsACost() {
        DeathSpark spark = new DeathSpark();
        harness.setLibrary(player1, List.of(new ArcaneDenial(), new ArcaneDenial(), new ArcaneDenial()));
        harness.setHand(player1, List.of(new CatharticReunion(), spark, new AgentOfStromgald()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorceryWithDiscards(player1, 0, 0, (UUID) null, List.of(1, 2));

        putDeathSparkFirst(spark);
    }

    @Test
    @DisplayName("Its owner orders it and the other cards each player discarded together")
    void ownerOrdersItAsEachPlayerDiscards() {
        DeathSpark spark = new DeathSpark();
        AgentOfStromgald agent = new AgentOfStromgald();
        ArcaneDenial denial = new ArcaneDenial();
        harness.setHand(player1, List.of(new DeliriumSkeins(), agent, spark, denial));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice discard) {
            harness.handleCardChosen(player1, discard.validIndices().iterator().next());
        }

        for (String name : List.of("Death Spark", "Agent of Stromgald")) {
            PendingInteraction.ColorChoice prompt =
                    gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(prompt).isNotNull();
            assertThat(prompt.context()).isInstanceOf(ChoiceContext.GraveyardArrangement.class);
            harness.handleListChoice(player1, prompt.options().stream()
                    .filter(option -> option.endsWith(name)).findFirst().orElseThrow());
        }
        assertThat(gd.playerGraveyards.get(player1.getId())).containsSubsequence(spark, agent, denial);
    }

    /** Answers the arrangement (CR 404.3) with Death Spark below the creature card, which is then directly above it. */
    private void putDeathSparkFirst(DeathSpark spark) {
        PendingInteraction.ColorChoice prompt =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(prompt).isNotNull();
        assertThat(prompt.playerId()).isEqualTo(player1.getId());
        assertThat(prompt.context()).isInstanceOf(ChoiceContext.GraveyardArrangement.class);
        harness.handleListChoice(player1, prompt.options().stream()
                .filter(option -> option.endsWith("Death Spark")).findFirst().orElseThrow());
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2).first().isEqualTo(spark);
    }
}
