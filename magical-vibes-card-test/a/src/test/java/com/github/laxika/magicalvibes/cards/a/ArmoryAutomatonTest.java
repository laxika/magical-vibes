package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Embercleave;
import com.github.laxika.magicalvibes.cards.r.RoguesGloves;
import com.github.laxika.magicalvibes.cards.s.SwordOfFireAndIce;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmoryAutomaton.class, AccordersShield.class, Embercleave.class, RoguesGloves.class,
        SwordOfFireAndIce.class})
class ArmoryAutomatonTest extends BaseCardTest {

    @Test
    @DisplayName("Entering attaches targeted Equipment of either player without changing who controls it")
    void entersAndAttachesAnyTargetedEquipmentWithoutChangingControl() {
        Permanent ownEquipment = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        Permanent opposingEquipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());

        harness.setHand(player1, List.of(new ArmoryAutomaton()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(ownEquipment.getId(), opposingEquipment.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(ownEquipment.getId(), opposingEquipment.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        Permanent automaton = findPermanent(player1, "Armory Automaton");
        assertThat(ownEquipment.getAttachedTo()).isEqualTo(automaton.getId());
        assertThat(opposingEquipment.getAttachedTo()).isEqualTo(automaton.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingEquipment);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownEquipment);
    }

    @Test
    @DisplayName("Attacking attaches targeted Equipment of either player")
    void attackAttachesAnyTargetedEquipment() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent ownEquipment = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        Permanent opposingEquipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(ownEquipment.getId(), opposingEquipment.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(ownEquipment.getId(), opposingEquipment.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(ownEquipment.getAttachedTo()).isEqualTo(automaton.getId());
        assertThat(opposingEquipment.getAttachedTo()).isEqualTo(automaton.getId());
    }

    @Test
    @DisplayName("Can decline to attach the targeted Equipment as the enters ability resolves")
    void canDeclineAttachmentAtResolutionAfterChoosingEtbTargets() {
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        harness.setHand(player1, List.of(new ArmoryAutomaton()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can decline to attach the targeted Equipment as the attack ability resolves")
    void canDeclineAttachmentAtResolutionAfterChoosingAttackTargets() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can target no Equipment when attacking")
    void canChooseZeroEquipmentOnAttack() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Equipment stays on its previous creature when the Automaton leaves before resolution")
    void equipmentStaysOnItsPreviousCreatureWhenAutomatonLeavesBeforeResolution() {
        Permanent previousHost = harness.addToBattlefieldAndReturn(player2, new ArmoryAutomaton());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        equipment.setAttachedTo(previousHost.getId());
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(automaton);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(equipment.getAttachedTo()).isEqualTo(previousHost.getId());
    }

    @Test
    @DisplayName("Can target no Equipment when entering")
    void canChooseZeroEquipmentOnEntering() {
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        harness.setHand(player1, List.of(new ArmoryAutomaton()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Still moves the remaining targeted Equipment when another target has left")
    void remainingLegalEquipmentMovesFromItsPreviousCreatureWhenAnotherTargetLeaves() {
        Permanent previousHost = harness.addToBattlefieldAndReturn(player2, new ArmoryAutomaton());
        Permanent survivingEquipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        survivingEquipment.setAttachedTo(previousHost.getId());
        Permanent removedEquipment = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of(survivingEquipment.getId(), removedEquipment.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(removedEquipment);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(survivingEquipment.getAttachedTo()).isEqualTo(automaton.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(survivingEquipment);
    }

    @Test
    @DisplayName("Can target and attach more than ninety-nine Equipment")
    void canTargetMoreThanNinetyNineEquipment() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        // An Equipment without a static ability keeps the 100 attachments from recomputing 100 layered effects.
        List<Permanent> equipment = java.util.stream.IntStream.range(0, 100)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player2, new RoguesGloves()))
                .toList();
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.maxCount()).isEqualTo(100);
        harness.handleMultiplePermanentsChosen(player1, equipment.stream().map(Permanent::getId).toList());
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.withAutoStop(gd.currentStep, () -> {
                harness.clearPriorityPassed();
                harness.handleMayAbilityChosen(player1, true);
            });
        }

        assertThat(equipment).allSatisfy(item -> assertThat(item.getAttachedTo()).isEqualTo(automaton.getId()));
    }

    @Test
    @DisplayName("An Equipment already attached to it doesn't move and keeps its timestamp")
    void alreadyAttachedEquipmentDoesNotMove() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        equipment.setAttachedTo(automaton.getId());
        long timestamp = equipment.getTimestamp();

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(equipment.getAttachedTo()).isEqualTo(automaton.getId());
        assertThat(equipment.getTimestamp()).isEqualTo(timestamp);
    }

    @Test
    @DisplayName("Attaches all targeted Equipment at once, so protection granted by one doesn't keep another on its previous creature")
    void attachesAllTargetedEquipmentSimultaneously() {
        Permanent automaton = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent previousHost = addCreatureReady(player1, new ArmoryAutomaton());
        Permanent sword = harness.addToBattlefieldAndReturn(player1, new SwordOfFireAndIce());
        Permanent embercleave = harness.addToBattlefieldAndReturn(player1, new Embercleave());
        embercleave.setAttachedTo(previousHost.getId());

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(automaton)));
        harness.handleMultiplePermanentsChosen(player1, List.of(sword.getId(), embercleave.getId()));
        harness.passBothPriorities();
        harness.withAutoStop(gd.currentStep, () -> {
            harness.clearPriorityPassed();
            harness.handleMayAbilityChosen(player1, true);
        });

        assertThat(sword.getAttachedTo()).isEqualTo(automaton.getId());
        // Both moved to the Automaton; its protection from red then unattached the red Embercleave (CR 704.5n).
        assertThat(embercleave.getAttachedTo()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(embercleave);
    }

}
