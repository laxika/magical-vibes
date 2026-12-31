package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Embercleave;
import com.github.laxika.magicalvibes.cards.s.SwordOfFireAndIce;
import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.d.DuskLegionDreadnought;
import com.github.laxika.magicalvibes.cards.f.FearlessLiberator;
import com.github.laxika.magicalvibes.cards.k.KondasBanner;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.m.MycosynthWellspring;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArmedAndArmored.class, BludgeonBrawl.class, DuskLegionDreadnought.class, FearlessLiberator.class,
        KondasBanner.class, LeoninScimitar.class, MaskwoodNexus.class, MycosynthWellspring.class})
class ArmedAndArmoredTest extends BaseCardTest {

    @Test
    @DisplayName("Animates own Vehicles and chooses a controlled Dwarf before attaching Equipment")
    void animatesVehiclesChoosesDwarfAndAttachesEquipment() {
        Permanent ownVehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());
        Permanent opponentVehicle = harness.addToBattlefieldAndReturn(player2, new DuskLegionDreadnought());
        Permanent ownDwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent opponentDwarf = addCreatureReady(player2, new FearlessLiberator());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent illegalEquipment = harness.addToBattlefieldAndReturn(player1, new KondasBanner());

        cast();

        assertThat(gqs.isCreature(gd, ownVehicle)).isTrue();
        assertThat(ownVehicle.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(gqs.isCreature(gd, opponentVehicle)).isFalse();

        // The only Dwarf its controller has is the one chosen, unasked
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();

        PendingInteraction.MultiPermanentChoice equipmentChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(equipmentChoice.validIds()).containsExactly(equipment.getId())
                .doesNotContain(illegalEquipment.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));

        assertThat(equipment.getAttachedTo()).isEqualTo(ownDwarf.getId()).isNotEqualTo(opponentDwarf.getId());
        assertThat(illegalEquipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Vehicle animation and attachments expire or remain unchanged correctly")
    void vehicleAnimationExpiresAtEndOfTurn() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, vehicle)).isFalse();
        assertThat(equipment.getAttachedTo()).isEqualTo(dwarf.getId());
    }

    @Test
    @DisplayName("Animates Vehicles even when no controlled Dwarf can be chosen")
    void animatesWithoutControlledDwarf() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());
        addCreatureReady(player2, new FearlessLiberator());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        cast();

        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Choosing zero Equipment preserves existing attachments")
    void canChooseZeroEquipment() {
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent otherDwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(otherDwarf.getId());

        cast();
        harness.handlePermanentChosen(player1, dwarf.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(equipment.getAttachedTo()).isEqualTo(otherDwarf.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Moves multiple controlled Equipment and excludes opposing Equipment")
    void attachesMultipleEquipment() {
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent otherDwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
        first.setAttachedTo(otherDwarf.getId());

        cast();
        harness.handlePermanentChosen(player1, dwarf.getId());
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId())
                .doesNotContain(opposing.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

        assertThat(first.getAttachedTo()).isEqualTo(dwarf.getId());
        assertThat(second.getAttachedTo()).isEqualTo(dwarf.getId());
        assertThat(opposing.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Does not animate Vehicles entering after resolution")
    void doesNotAnimateLaterVehicles() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());

        cast();
        Permanent later = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());

        assertThat(gqs.isCreature(gd, original)).isTrue();
        assertThat(gqs.isCreature(gd, later)).isFalse();
    }

    @Test
    @DisplayName("Can choose an animated Vehicle made a Dwarf by Maskwood Nexus")
    void choosesDwarfGrantedByContinuousEffect() {
        harness.addToBattlefield(player1, new MaskwoodNexus());
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        cast();

        // The animated Vehicle is the only Dwarf, so it is the one chosen, unasked
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));

        assertThat(equipment.getAttachedTo()).isEqualTo(vehicle.getId());
    }

    @Test
    @DisplayName("Can attach an artifact that Bludgeon Brawl made an Equipment")
    void attachesArtifactMadeEquipmentByContinuousEffect() {
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent wellspring = harness.addToBattlefieldAndReturn(player1, new MycosynthWellspring());

        cast();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(wellspring.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(wellspring.getId()));

        assertThat(wellspring.getAttachedTo()).isEqualTo(dwarf.getId());
    }

    private void cast() {
        harness.setHand(player1, List.of(new ArmedAndArmored()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);
    }

    @Test
    @CardUsed({ArmedAndArmored.class, FearlessLiberator.class, SwordOfFireAndIce.class, Embercleave.class})
    @DisplayName("Attaches the chosen Equipment at once, so protection one grants doesn't keep another on its previous creature")
    void attachesChosenEquipmentSimultaneously() {
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent otherDwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent sword = harness.addToBattlefieldAndReturn(player1, new SwordOfFireAndIce());
        Permanent embercleave = harness.addToBattlefieldAndReturn(player1, new Embercleave());
        embercleave.setAttachedTo(otherDwarf.getId());

        cast();
        harness.handlePermanentChosen(player1, dwarf.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(sword.getId(), embercleave.getId()));

        assertThat(sword.getAttachedTo()).isEqualTo(dwarf.getId());
        // The Dwarf's protection from red then unattached the red Embercleave (CR 704.5n).
        assertThat(embercleave.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equipment already attached to the chosen Dwarf isn't offered")
    void doesNotOfferEquipmentAlreadyOnTheDwarf() {
        Permanent dwarf = addCreatureReady(player1, new FearlessLiberator());
        Permanent attached = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        attached.setAttachedTo(dwarf.getId());
        Permanent loose = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        cast();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactly(loose.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(loose.getId()));
        assertThat(attached.getAttachedTo()).isEqualTo(dwarf.getId());
        assertThat(loose.getAttachedTo()).isEqualTo(dwarf.getId());
    }
}
