package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.c.CurseOfThePiercedHeart;
import com.github.laxika.magicalvibes.cards.c.Confiscate;
import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.PaladinEnVec;
import com.github.laxika.magicalvibes.cards.p.Persuasion;
import com.github.laxika.magicalvibes.cards.s.SetessanTraining;
import com.github.laxika.magicalvibes.cards.u.UnholyStrength;
import com.github.laxika.magicalvibes.cards.t.TrollAscetic;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({
        AuraGraft.class,
        Confiscate.class,
        CurseOfThePiercedHeart.class,
        EvilPresence.class,
        GloriousAnthem.class,
        GrizzlyBears.class,
        HolyStrength.class,
        Island.class,
        Pacifism.class,
        PaladinEnVec.class,
        Persuasion.class,
        SetessanTraining.class,
        UnholyStrength.class,
        TrollAscetic.class
})
class AuraGraftTest extends BaseCardTest {


    @Test
    @DisplayName("Casting Aura Graft targeting an aura puts it on the stack")
    void castingPutsOnStack() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), creature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, aura.getId());

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(entry.getTargetId()).isEqualTo(aura.getId());
    }


    @Test
    @DisplayName("Cannot target a creature with Aura Graft")
    void cannotTargetCreature() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        // A legal target (an aura attached to a permanent) must exist so the spell is castable
        // (CR 601.2c); targeting the creature is then rejected by the aura target filter.
        addAuraAttachedTo(player2, new HolyStrength(), creature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Aura attached to a permanent");
    }

    @Test
    @DisplayName("Cannot target a non-aura enchantment")
    void cannotTargetNonAuraEnchantment() {
        // Glorious Anthem is a non-aura enchantment — add it directly
        Permanent anthemPerm = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
        // A legal target (an aura attached to a permanent) must exist so the spell is castable
        // (CR 601.2c); targeting the non-aura enchantment is then rejected by the aura target filter.
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        addAuraAttachedTo(player2, new HolyStrength(), creature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, anthemPerm.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Aura attached to a permanent");
    }

    @Test
    @DisplayName("Cannot target an aura attached to a player")
    void cannotTargetAuraAttachedToPlayer() {
        Permanent curse = harness.addToBattlefieldAndReturn(player2, new CurseOfThePiercedHeart());
        curse.setAttachedTo(player2.getId());
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        addAuraAttachedTo(player2, new HolyStrength(), creature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, curse.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Aura attached to a permanent");
    }

    @Test
    @DisplayName("Cannot target an aura that is not attached to anything")
    void cannotTargetUnattachedAura() {
        // Create an aura on the battlefield that isn't attached (orphan state)
        Permanent aura = new Permanent(new HolyStrength());
        gd.playerBattlefields.get(player2.getId()).add(aura);
        // A legal target (an aura attached to a permanent) must exist so the spell is castable
        // (CR 601.2c); targeting the unattached aura is then rejected by the aura target filter.
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        addAuraAttachedTo(player2, new HolyStrength(), creature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, aura.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Aura attached to a permanent");
    }


    @Test
    @DisplayName("Resolving gains control of opponent's aura and prompts reattachment")
    void resolvingGainsControlAndPromptsReattachment() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // Aura should now be on player1's battlefield (gained control)
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aura);

        // Should prompt for permanent choice to reattach
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Choosing a creature reattaches the aura")
    void choosingCreatureReattachesAura() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.pendingEffectResolutionEntry).isNotNull();
        harness.clearMessages();

        // Choose my creature to attach to
        harness.handlePermanentChosen(player1, myCreature.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(myCreature.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(harness.getConn1().getMessagesContaining("\"type\":\"GAME_STATE\"")).hasSize(1);
        assertThat(harness.getConn2().getMessagesContaining("\"type\":\"GAME_STATE\"")).hasSize(1);
    }

    @Test
    @DisplayName("Can reattach aura to opponent's creature")
    void canReattachToOpponentCreature() {
        Permanent opponentCreature1 = addCreatureReady(player2, new GrizzlyBears());
        Permanent opponentCreature2 = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new Pacifism(), opponentCreature1);
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // Reattach to the other opponent creature
        harness.handlePermanentChosen(player1, opponentCreature2.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(opponentCreature2.getId());
    }

    @Test
    @DisplayName("Reattaching a control Aura transfers control of the new creature")
    void reattachingControlAuraTransfersControl() {
        Permanent originalCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent destinationCreature = addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Persuasion()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castEnchantment(player2, 0, originalCreature.getId());
        harness.passBothPriorities();

        Permanent aura = findPermanent(player2, "Persuasion");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getId().equals(originalCreature.getId()));

        harness.passPriority(player2);
        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(aura.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(originalCreature.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(destinationCreature.getId());

        harness.handlePermanentChosen(player1, destinationCreature.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(destinationCreature.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(destinationCreature.getId()));
    }

    @Test
    @DisplayName("Valid choices exclude the creature the aura is currently attached to")
    void validChoicesExcludeCurrentTarget() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // The currently enchanted creature should NOT be a valid choice
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(opponentCreature.getId());
        // My creature should be valid
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(myCreature.getId());
    }

    @Test
    @DisplayName("Static effects transfer to new creature after reattachment")
    void staticEffectsTransferAfterReattachment() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears()); // GrizzlyBears 2/2

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // The only other creature is the new host, chosen unasked. Holy Strength gives +1/+2, Grizzly Bears is 2/2 → should be 3/4
        assertThat(harness.getGameQueryService().getEffectivePower(gd, myCreature)).isEqualTo(3);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, myCreature)).isEqualTo(4);

        // Opponent creature should no longer get the bonus
        assertThat(harness.getGameQueryService().getEffectivePower(gd, opponentCreature)).isEqualTo(2);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, opponentCreature)).isEqualTo(2);
    }


    @Test
    @DisplayName("Land-enchanting aura can only be reattached to a land")
    void landAuraOnlyReattachesToLand() {
        Permanent sourceLand = harness.addToBattlefieldAndReturn(player2, new Island());
        Permanent aura = addAuraAttachedTo(player2, new EvilPresence(), sourceLand);
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.addToBattlefield(player1, new Island());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        // Only the other land should be a valid reattach target — not the creature
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(otherLand.getId())
                .doesNotContain(creature.getId(), sourceLand.getId());
    }

    @Test
    @DisplayName("Does not offer a permanent protected from the aura as a reattachment target")
    void protectedPermanentIsNotAValidReattachmentTarget() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new UnholyStrength(), opponentCreature);
        Permanent protectedCreature = addCreatureReady(player1, new PaladinEnVec());
        Permanent legalCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(legalCreature.getId())
                .doesNotContain(protectedCreature.getId());
    }


    @Test
    @DisplayName("Can target own aura and reattach to different creature")
    void canTargetOwnAura() {
        Permanent myCreature1 = addCreatureReady(player1, new GrizzlyBears());
        Permanent myCreature2 = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player1, new HolyStrength(), myCreature1);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // Aura should remain on player1's battlefield (gain control is no-op for own aura)
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);

        // Should prompt for reattachment
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        harness.handlePermanentChosen(player1, myCreature2.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(myCreature2.getId());
    }


    @Test
    @DisplayName("When only one creature exists, aura stays attached (no reattachment prompt)")
    void auraStaysWhenNoOtherCreatures() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // Aura moved to player1's control
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);

        // No permanent choice should be prompted (only creature is the current target)
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();

        // Aura stays attached to the same creature, and player1 still controls it (its ruling)
        assertThat(aura.getAttachedTo()).isEqualTo(opponentCreature.getId());
    }


    @Test
    @DisplayName("Aura Graft fizzles if target aura is removed before resolution")
    void fizzlesIfAuraRemoved() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, aura.getId());

        // Remove the aura before resolution
        gd.playerBattlefields.get(player2.getId()).remove(aura);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Aura Graft should go to graveyard
        harness.assertInGraveyard(player1, "Aura Graft");
    }

    @Test
    @DisplayName("Aura Graft goes to caster's graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(myCreature.getId());
        harness.assertInGraveyard(player1, "Aura Graft");
    }


    @Test
    @DisplayName("Cannot choose invalid permanent during reattachment")
    void cannotChooseInvalidPermanent() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid permanent");
    }

    @Test
    @DisplayName("Wrong player cannot choose permanent during reattachment")
    void wrongPlayerCannotChoosePermanent() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThatThrownBy(() -> harness.handlePermanentChosen(player2, myCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not your turn");
    }

    @Test
    @DisplayName("Multiple creatures on both sides are all valid choices except current target")
    void multipleCreaturesAllValid() {
        Permanent opponentCreature1 = addCreatureReady(player2, new GrizzlyBears());
        Permanent opponentCreature2 = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature1);
        Permanent myCreature1 = addCreatureReady(player1, new GrizzlyBears());
        Permanent myCreature2 = addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(opponentCreature2.getId(), myCreature1.getId(), myCreature2.getId())
                .doesNotContain(opponentCreature1.getId());
    }


    @Test
    @DisplayName("Game log records control change and reattachment")
    void gameLogRecordsActions() {
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), opponentCreature);
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aura.getId());

        // Log should record gaining control
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("gains control of") && log.contains("Holy Strength"));

        harness.handlePermanentChosen(player1, myCreature.getId());

        // Log should record reattachment
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("Holy Strength") && log.contains("is now attached to") && log.contains("Grizzly Bears"));
    }

    @Test
    @DisplayName("Reattachment can choose an opponent's creature with hexproof")
    void reattachmentDoesNotTargetDestination() {
        Permanent originalCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent destination = addCreatureReady(player2, new TrollAscetic());
        addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), originalCreature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(destination.getId());
        harness.handlePermanentChosen(player1, destination.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(destination.getId());
        assertThat(harness.getGameQueryService().getEffectivePower(gd, destination)).isEqualTo(4);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, destination)).isEqualTo(4);
    }

    @Test
    @DisplayName("Aura Graft overrides an older control effect on the Aura")
    void gainControlOverridesOlderControlEffect() {
        Permanent originalCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent destination = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player1, new HolyStrength(), originalCreature);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Confiscate()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.castEnchantment(player2, 0, aura.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(aura);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());
        harness.runStateBasedActions();

        assertThat(aura.getAttachedTo()).isEqualTo(destination.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(aura);
    }


    @Test
    @DisplayName("An Aura with enchant creature you control can only move to a creature of its new controller")
    void enchantCreatureYouControlIsJudgedForNewController() {
        Permanent originalCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent otherOpponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new SetessanTraining(), originalCreature);
        Permanent myCreature1 = addCreatureReady(player1, new GrizzlyBears());
        Permanent myCreature2 = addCreatureReady(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(myCreature1.getId(), myCreature2.getId())
                .doesNotContain(originalCreature.getId(), otherOpponentCreature.getId());

        harness.handlePermanentChosen(player1, myCreature2.getId());

        assertThat(aura.getAttachedTo()).isEqualTo(myCreature2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(aura);
    }

    @Test
    @DisplayName("An Aura with enchant creature you control goes to its owner's graveyard when its new controller has no creature")
    void enchantCreatureYouControlFallsOffWithoutLegalHost() {
        Permanent originalCreature = addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new SetessanTraining(), originalCreature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Setessan Training");
        harness.assertNotOnBattlefield(player2, "Setessan Training");
        harness.assertInGraveyard(player2, "Setessan Training");
        harness.assertNotInGraveyard(player1, "Setessan Training");
    }

    @Test
    @DisplayName("Aura Graft doesn't resolve if the Aura is no longer attached to a permanent")
    void doesNotResolveIfAuraBecomesUnattached() {
        Permanent originalCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent myCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAuraAttachedTo(player2, new HolyStrength(), originalCreature);

        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0, aura.getId());

        // The enchanted creature leaves, so the Aura is attached to no permanent any more
        gd.playerBattlefields.get(player2.getId()).remove(originalCreature);
        harness.passBothPriorities();

        assertThat(aura.getAttachedTo()).isNotEqualTo(myCreature.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(aura);
        harness.assertInGraveyard(player2, "Holy Strength");
        harness.assertInGraveyard(player1, "Aura Graft");
    }


    private Permanent addAuraAttachedTo(Player owner, com.github.laxika.magicalvibes.model.Card auraCard, Permanent target) {
        Permanent auraPerm = harness.addToBattlefieldAndReturn(owner, auraCard);
        auraPerm.setAttachedTo(target.getId());
        return auraPerm;
    }
}

