package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AegisOfTheGods.class, AssassinGauntlet.class, Forest.class, GrizzlyBears.class})
class AssassinGauntletTest extends BaseCardTest {

    @Test
    void entersAttachedAndTapsTargetOpponentsCreatures() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent opponentCreature2 = addCreatureReady(player2, new GrizzlyBears());
        castGauntlet(creature.getId(), player2.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent gauntlet = findPermanent(player1, "Assassin Gauntlet");
        assertThat(gauntlet.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(opponentCreature2.isTapped()).isTrue();
        assertThat(creature.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    void canEnterWithoutAnAttachedCreature() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        castGauntlet(null, player2.getId());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        Permanent gauntlet = findPermanent(player1, "Assassin Gauntlet");
        assertThat(gauntlet.getAttachedTo()).isNull();
        assertThat(opponentCreature.isTapped()).isTrue();
    }

    @Test
    void equipsAndGrantsLootAbilityToEquippedCreature() {
        Permanent gauntlet = addCreatureReady(player1, new AssassinGauntlet());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int gauntletIndex = gd.playerBattlefields.get(player1.getId()).indexOf(gauntlet);
        harness.activateAbility(player1, gauntletIndex, null, creature.getId());
        harness.passBothPriorities();

        assertThat(gauntlet.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    void equippedCreatureDrawsThenDiscardsWhenItDealsCombatDamage() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent gauntlet = addCreatureReady(player1, new AssassinGauntlet());
        gauntlet.setAttachedTo(creature.getId());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new GrizzlyBears()));

        creature.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
    }

    private void castGauntlet(java.util.UUID creatureTarget, java.util.UUID opponentTarget) {
        harness.setHand(player1, List.of(new AssassinGauntlet()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        List<java.util.UUID> targetIds = creatureTarget == null
                ? List.of()
                : List.of(creatureTarget, opponentTarget);
        harness.castCreatureForX(player1, 0, 0, targetIds);
    }

    @Test
    void attachesBeforeTappingOpponentsCreatures() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        castGauntlet(creature.getId(), player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<String> instructions = gd.gameLog.stream()
                .map(entry -> entry.plainText())
                .filter(text -> text.startsWith("Assassin Gauntlet is now attached to ")
                        || text.equals("Assassin Gauntlet taps 1 permanent(s)."))
                .toList();
        assertThat(instructions).containsExactly(
                "Assassin Gauntlet is now attached to Grizzly Bears.",
                "Assassin Gauntlet taps 1 permanent(s).");
    }

    @Test
    void stillTapsWhenCreatureTargetLeavesBeforeTriggerResolves() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        castGauntlet(creature.getId(), player2.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(creature);
        gd.playerGraveyards.get(player1.getId()).add(creature.getCard());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Assassin Gauntlet").getAttachedTo()).isNull();
        assertThat(opponentCreature.isTapped()).isTrue();
    }

    @Test
    void lootWithEmptyHandDiscardsTheDrawnCard() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent gauntlet = addCreatureReady(player1, new AssassinGauntlet());
        gauntlet.setAttachedTo(creature.getId());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of());

        creature.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("Can choose no creature to attach to even when you control one, and still taps the opponent's creatures")
    void canDeclineToAttachToAnAvailableCreature() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        castGauntletWithoutDeclaredTargets();

        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Assassin Gauntlet").getAttachedTo()).isNull();
        assertThat(creature.isTapped()).isFalse();
        assertThat(opponentCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The enters ability is removed when the only opponent has hexproof, so the Equipment stays unattached")
    void entersAbilityIsRemovedWhenNoOpponentCanBeTargeted() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = addCreatureReady(player2, new AegisOfTheGods());
        castGauntletWithoutDeclaredTargets();

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(findPermanent(player1, "Assassin Gauntlet").getAttachedTo()).isNull();
        assertThat(aegis.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Still attaches but taps nothing when the targeted opponent gains hexproof before the ability resolves")
    void stillAttachesWhenOpponentBecomesAnIllegalTarget() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        castGauntlet(creature.getId(), player2.getId());
        harness.passBothPriorities();
        Permanent aegis = addCreatureReady(player2, new AegisOfTheGods());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Assassin Gauntlet").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(opponentCreature.isTapped()).isFalse();
        assertThat(aegis.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The equipped creature's controller draws and discards, not the Equipment's controller")
    void equippedCreaturesControllerLoots() {
        Permanent gauntlet = harness.addToBattlefieldAndReturn(player1, new AssassinGauntlet());
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        gauntlet.setAttachedTo(creature.getId());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player2, List.of(new GrizzlyBears()));

        creature.setAttacking(true);
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player2, 0);
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName).containsExactly("Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void castGauntletWithoutDeclaredTargets() {
        harness.setHand(player1, List.of(new AssassinGauntlet()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
    }
}
