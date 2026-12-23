package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.Bandage;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MightOfOaks;
import com.github.laxika.magicalvibes.cards.o.OboroPalaceInTheClouds;
import com.github.laxika.magicalvibes.cards.s.ShiftingBorders;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Twincast.class, Bandage.class, Boomerang.class, CounselOfTheSoratami.class,
        GloriousAnthem.class, GrizzlyBears.class, MightOfOaks.class, Blaze.class,
        Island.class, ShiftingBorders.class, OboroPalaceInTheClouds.class, RaiseDead.class})
class TwincastTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Casting Twincast puts it on the stack targeting a spell")
    void castingPutsOnStackTargetingSpell() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        Twincast twincast = new Twincast();
        harness.setHand(player2, List.of(twincast));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        UUID counselCardId = counsel.getId();
        harness.castInstant(player2, 0, counselCardId);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(2);
        StackEntry twincastEntry = gd.stack.getLast();
        assertThat(twincastEntry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(twincastEntry.getCard().getId()).isEqualTo(twincast.getId());
        assertThat(twincastEntry.getTargetId()).isEqualTo(counselCardId);
    }

    @Test
    @DisplayName("Cannot target a creature spell with Twincast")
    void cannotTargetCreatureSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        UUID bearsCardId = bears.getId();
        assertThatThrownBy(() -> harness.castInstant(player2, 0, bearsCardId))
                .isInstanceOf(IllegalStateException.class);
    }

    // ===== Resolving — copying a sorcery =====

    @Test
    @DisplayName("Resolving creates a copy of the target sorcery on the stack")
    void resolvingCreatesCopyOnStack() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        // Resolve Twincast — should create a copy on stack
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        GameData gd = harness.getGameData();
        // Original counsel + copy should be on the stack
        assertThat(gd.stack).hasSize(2);
        StackEntry copyEntry = gd.stack.getLast();
        assertThat(copyEntry.getDescription()).isEqualTo("Copy of Counsel of the Soratami");
        assertThat(copyEntry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(copyEntry.isCopy()).isTrue();
        assertThat(copyEntry.getControllerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Copy of draw spell makes the copy controller draw cards")
    void copyOfDrawSpellDrawsForCopyController() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, counsel.getId());

        GameData gd = harness.getGameData();
        // Capture after both spells are cast (hands are now empty)
        int p2HandAfterCast = gd.playerHands.get(player2.getId()).size();

        // Resolve Twincast
        harness.passBothPriorities();
        // Resolve copy of Counsel — player2 draws 2
        harness.passBothPriorities();

        int p2HandAfter = gd.playerHands.get(player2.getId()).size();
        assertThat(p2HandAfter - p2HandAfterCast).isEqualTo(2);
    }

    @Test
    @DisplayName("Original spell still resolves after copy resolves")
    void originalSpellStillResolves() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, counsel.getId());

        GameData gd = harness.getGameData();
        // Capture after both spells are cast (player1's hand is now empty)
        int p1HandAfterCast = gd.playerHands.get(player1.getId()).size();

        // Resolve Twincast → copy created
        harness.passBothPriorities();
        // Resolve copy → player2 draws 2
        harness.passBothPriorities();
        // Resolve original → player1 draws 2
        harness.passBothPriorities();

        int p1HandAfter = gd.playerHands.get(player1.getId()).size();
        assertThat(p1HandAfter - p1HandAfterCast).isEqualTo(2);
    }

    // ===== Copy does not go to graveyard =====

    @Test
    @DisplayName("Spell copy ceases to exist and does not go to any graveyard")
    void copyDoesNotGoToGraveyard() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());
        GameData gd = harness.getGameData();
        UUID copyCardId = gd.stack.getLast().getCard().getId();
        // Resolve copy
        harness.passBothPriorities();
        // Resolve original
        harness.passBothPriorities();

        // Copy should not be in any graveyard
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(copyCardId));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(copyCardId));
    }

    @Test
    @DisplayName("Twincast itself goes to caster's graveyard after resolving")
    void twincastGoesToCasterGraveyard() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        harness.assertInGraveyard(player2, "Twincast");
    }

    @Test
    @DisplayName("Original spell goes to its owner's graveyard after resolving")
    void originalSpellGoesToOwnerGraveyard() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());
        // Resolve copy
        harness.passBothPriorities();
        // Resolve original
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c == counsel);
    }

    // ===== Copying targeted spells =====

    @Test
    @DisplayName("Copying a targeted instant preserves the target")
    void copyingTargetedInstantPreservesTarget() {
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, bears).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, boomerang.getId());

        GameData gd = harness.getGameData();
        // The copy waits off the stack until its new targets are decided (CR 707.10c).
        StackEntry copyEntry = gd.stagedCopies.getFirst();
        assertThat(copyEntry.getDescription()).isEqualTo("Copy of Boomerang");
        assertThat(copyEntry.getTargetId()).isEqualTo(bearsPermId);
    }

    @Test
    @DisplayName("Copy bounces the target and the original spell fizzles")
    void copyAndOriginalBothBounce() {
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, bears).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast → creates copy, may-ability prompt for retarget
        harness.castAndResolveInstant(player2, 0, boomerang.getId());
        // Decline retarget — keep original target
        harness.handleMayAbilityChosen(player2, false);
        // Resolve copy → bounces Grizzly Bears
        harness.passBothPriorities();

        // Bears should be back in player1's hand after the copy's bounce
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");

        // Original Boomerang should fizzle since target is gone
        harness.passBothPriorities();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    // ===== Fizzle =====

    @Test
    @DisplayName("Twincast fizzles if target spell is countered before it resolves")
    void fizzlesIfTargetSpellCountered() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, counsel.getId());

        // Remove target spell from stack to simulate it being countered
        GameData gd = harness.getGameData();
        gd.stack.removeIf(se -> se.getCard() == counsel);

        harness.passBothPriorities();

        // Twincast fizzles
        assertThat(gameLogContains("fizzles")).isTrue();
        // Twincast still goes to graveyard when fizzling
        harness.assertInGraveyard(player2, "Twincast");
    }

    // ===== Copy identity =====

    @Test
    @DisplayName("Copy has a different card identity than the original spell")
    void copyHasDifferentIdentity() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(2);

        StackEntry original = gd.stack.getFirst();
        StackEntry copy = gd.stack.getLast();

        assertThat(copy.getCard().getId()).isNotEqualTo(original.getCard().getId());
    }

    // ===== Copying your own spell =====

    @Test
    @DisplayName("Player can Twincast their own spell")
    void canCopyOwnSpell() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        Twincast twincast = new Twincast();
        harness.setHand(player1, List.of(counsel, twincast));
        harness.addMana(player1, ManaColor.BLUE, 5);

        GameData gd = harness.getGameData();
        int p1HandBefore = gd.playerHands.get(player1.getId()).size();

        harness.castSorcery(player1, 0, 0);
        // After casting counsel, twincast is now at index 0

        // Resolve Twincast → creates copy
        harness.castAndResolveInstant(player1, 0, counsel.getId());
        // Resolve copy → player1 draws 2
        harness.passBothPriorities();
        // Resolve original → player1 draws 2
        harness.passBothPriorities();

        // Player1 cast 2 cards (hand -2), then drew 4 total (hand +4) = net +2
        int p1HandAfter = gd.playerHands.get(player1.getId()).size();
        assertThat(p1HandAfter - p1HandBefore).isEqualTo(2);
    }

    // ===== Game log =====

    @Test
    @DisplayName("Game log records that a copy was created")
    void gameLogRecordsCopyCreation() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        assertThat(gameLogContains("A copy of Counsel of the Soratami is created.")).isTrue();
    }

    @Test
    @DisplayName("Game log records copy resolving")
    void gameLogRecordsCopyResolving() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());
        // Resolve copy
        harness.passBothPriorities();

        assertThat(gameLogContains("Copy of Counsel of the Soratami resolves.")).isTrue();
    }

    // ===== Stack is empty after everything resolves =====

    @Test
    @DisplayName("Stack is empty after Twincast, copy, and original all resolve")
    void stackEmptyAfterFullResolution() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, counsel.getId());
        // Resolve copy
        harness.passBothPriorities();
        // Resolve original
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
    }

    // ===== Copying an instant =====

    @Test
    @DisplayName("Twincast can copy an instant spell")
    void canCopyInstantSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player2, bears).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast
        harness.castAndResolveInstant(player2, 0, boomerang.getId());

        GameData gd = harness.getGameData();
        // The copy waits off the stack until its new targets are decided (CR 707.10c).
        StackEntry copyEntry = gd.stagedCopies.getFirst();
        assertThat(copyEntry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(copyEntry.getDescription()).isEqualTo("Copy of Boomerang");
    }

    @Test
    @CardUsed({ShiftingBorders.class, OboroPalaceInTheClouds.class})
    @DisplayName("Copying a multi-target spell offers new target choices")
    void copyOfMultiTargetSpellOffersRetarget() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new OboroPalaceInTheClouds());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new OboroPalaceInTheClouds());

        ShiftingBorders shiftingBorders = new ShiftingBorders();
        harness.setHand(player1, List.of(shiftingBorders));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, List.of(ownLand.getId(), opponentLand.getId()));
        harness.passPriority(player1);

        harness.castAndResolveInstant(player2, 0, shiftingBorders.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
    }

    // ===== Copy retarget — "You may choose new targets for the copy" =====

    @Test
    @DisplayName("Copying a targeted spell offers retarget may-ability prompt")
    void copyOfTargetedSpellOffersRetarget() {
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, bears).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast → copy created, may-ability prompt for retarget
        harness.castAndResolveInstant(player2, 0, boomerang.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Accepting retarget and choosing new target redirects the copy")
    void acceptRetargetChangesTarget() {
        GrizzlyBears bears1 = new GrizzlyBears();
        GrizzlyBears bears2 = new GrizzlyBears();
        UUID bears1PermId = harness.addToBattlefieldAndReturn(player1, bears1).getId();
        UUID bears2PermId = harness.addToBattlefieldAndReturn(player2, bears2).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        // Player1 casts Boomerang targeting their own bears
        harness.castInstant(player1, 0, bears1PermId);
        harness.passPriority(player1);

        // Resolve Twincast → copy created
        harness.castAndResolveInstant(player2, 0, boomerang.getId());
        // Accept retarget
        harness.handleMayAbilityChosen(player2, true);

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        // Choose player2's bears as new target
        harness.handlePermanentChosen(player2, bears2PermId);

        // Verify the copy's target changed
        StackEntry copyEntry = gd.stack.getLast();
        assertThat(copyEntry.getDescription()).isEqualTo("Copy of Boomerang");
        assertThat(copyEntry.getTargetId()).isEqualTo(bears2PermId);

        // Resolve copy → bounces player2's bears
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        // Player1's bears should still be on battlefield
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Untargeted spell copy does not offer retarget prompt")
    void copyOfUntargetedSpellSkipsRetarget() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);

        // Resolve Twincast → copy created, no retarget prompt
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        GameData gd = harness.getGameData();
        // Should NOT be awaiting may-ability choice
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        // Copy should be on the stack
        assertThat(gd.stack).anySatisfy(se ->
                assertThat(se.getDescription()).isEqualTo("Copy of Counsel of the Soratami"));
    }

    @Test
    @DisplayName("Retarget of creature-targeting spell only offers creatures, not other permanents")
    void retargetCreatureSpellOnlyOffersCreatures() {
        // Creature + enchantment on battlefield
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, bears).getId();

        GloriousAnthem anthem = new GloriousAnthem();
        UUID anthemPermId = harness.addToBattlefieldAndReturn(player1, anthem).getId();

        // Player1 casts Might of Oaks targeting bears
        MightOfOaks might = new MightOfOaks();
        harness.setHand(player1, List.of(might));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast → accept retarget
        harness.castAndResolveInstant(player2, 0, might.getId());
        harness.handleMayAbilityChosen(player2, true);

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        // Valid targets should include the creature but NOT the enchantment
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(bearsPermId);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(anthemPermId);
    }

    @Test
    @DisplayName("Retarget of 'any target' spell includes both creatures and players")
    void retargetAnyTargetSpellIncludesPlayers() {
        // Creature on battlefield
        GrizzlyBears bears = new GrizzlyBears();
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, bears).getId();

        // Player1 casts Bandage targeting bears
        Bandage bandage = new Bandage();
        harness.setHand(player1, List.of(bandage));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, bearsPermId);
        harness.passPriority(player1);

        // Resolve Twincast → accept retarget
        harness.castAndResolveInstant(player2, 0, bandage.getId());
        harness.handleMayAbilityChosen(player2, true);

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        // Valid targets should include the creature AND both players
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(bearsPermId);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(player2.getId());
    }

    @Test
    @DisplayName("Twincast cannot copy an activated ability on the stack")
    void cannotTargetActivatedAbility() {
        harness.addToBattlefield(player1, new OboroPalaceInTheClouds());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        UUID abilityId = gd.stack.getLast().getTargetableId();
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, abilityId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The controller can change both targets of a copied spell")
    void canChangeBothTargetsOfCopy() {
        Permanent firstLand = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent secondLand = harness.addToBattlefieldAndReturn(player2, new Island());
        Permanent thirdLand = harness.addToBattlefieldAndReturn(player1, new Island());
        ShiftingBorders borders = new ShiftingBorders();
        harness.setHand(player1, List.of(borders));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, List.of(firstLand.getId(), secondLand.getId()));
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, borders.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, thirdLand.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, firstLand.getId());
        assertThat(gd.stack.getLast().getTargetIds())
                .containsExactly(thirdLand.getId(), firstLand.getId());
        assertThat(gd.stack.getFirst().getTargetIds())
                .containsExactly(firstLand.getId(), secondLand.getId());
    }

    @Test
    @DisplayName("A copy retains the chosen X value and can damage a new target")
    void copyRetainsChosenXValue() {
        Blaze blaze = new Blaze();
        harness.setHand(player1, List.of(blaze));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 4, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, blaze.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("A copy keeps the original's target object, not the card that came back to the graveyard since")
    void copyKeepsTheOriginalGraveyardTargetObject() {
        GrizzlyBears bears = new GrizzlyBears();
        RaiseDead raiseDead = new RaiseDead();
        harness.setGraveyard(player1, List.of(bears));
        harness.setHand(player1, List.of(raiseDead, new Twincast()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, bears.getId());
        gd.markGraveyardExit(bears.getId());
        gd.markGraveyardEntry(bears);
        harness.castAndResolveInstant(player1, 0, raiseDead.getId());
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, false);
        }
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }
}
