package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.w.WalkingCorpse;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({SilentDeparture.class, WalkingCorpse.class, Forest.class})
class SilentDepartureTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Silent Departure targeting a creature puts it on the stack")
    void castingTargetingCreaturePutsOnStack() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, targetId);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Silent Departure");
        assertThat(entry.getTargetId()).isEqualTo(targetId);
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player2, new Forest());
        UUID landId = harness.getPermanentId(player2, "Forest");

        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, landId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Resolving returns creature to owner's hand")
    void resolvingReturnsCreatureToHand() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, targetId);

        // Creature removed from battlefield
        harness.assertNotOnBattlefield(player2, "Walking Corpse");
        // Creature returned to owner's hand
        harness.assertInHand(player2, "Walking Corpse");
    }

    @Test
    @DisplayName("Silent Departure goes to caster's graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, targetId);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Silent Departure");
    }

    @Test
    @DisplayName("Fizzles if target is removed before resolution")
    void fizzlesIfTargetRemoved() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, targetId);

        // Remove target before resolution
        harness.getGameData().playerBattlefields.get(player2.getId()).clear();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        // Hand should not have the creature
        harness.assertNotInHand(player2, "Walking Corpse");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Silent Departure still goes to graveyard
        harness.assertInGraveyard(player1, "Silent Departure");
    }

    @Test
    @DisplayName("Flashback from graveyard returns creature to hand")
    void flashbackFromGraveyard() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setGraveyard(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, targetId);

        // Creature removed from battlefield
        harness.assertNotOnBattlefield(player2, "Walking Corpse");
        // Creature returned to owner's hand
        harness.assertInHand(player2, "Walking Corpse");
    }

    @Test
    @DisplayName("Flashback exiles the spell after resolving")
    void flashbackExilesAfterResolving() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");

        harness.setGraveyard(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveFlashback(player1, 0, targetId);

        GameData gd = harness.getGameData();
        // Should NOT be in graveyard
        harness.assertNotInGraveyard(player1, "Silent Departure");
        // Should be in exile
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Silent Departure"));
    }

    @Test
    @DisplayName("Can return a creature controlled by the caster")
    void returnsOwnCreature() {
        harness.addToBattlefield(player1, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player1, "Walking Corpse");
        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, targetId);

        harness.assertNotOnBattlefield(player1, "Walking Corpse");
        harness.assertInHand(player1, "Walking Corpse");
        harness.assertInGraveyard(player1, "Silent Departure");
    }

    @Test
    @DisplayName("Returns a stolen creature to its owner rather than its controller")
    void returnsStolenCreatureToOwner() {
        harness.addToBattlefield(player1, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player1, "Walking Corpse");
        setOwnerAndController(gqs.findPermanentById(gd, targetId), player2, player1);
        harness.setHand(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, targetId);

        harness.assertNotOnBattlefield(player1, "Walking Corpse");
        harness.assertInHand(player2, "Walking Corpse");
        harness.assertNotInHand(player1, "Walking Corpse");
    }

    @Test
    @DisplayName("Flashback exiles the spell even when its target becomes illegal")
    void flashbackExilesWithMissingTarget() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");
        harness.setGraveyard(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castFlashback(player1, 0, targetId);
        harness.getGameData().playerBattlefields.get(player2.getId()).clear();
        harness.passBothPriorities();

        assertThat(harness.getGameData().stack).isEmpty();
        harness.assertNotInHand(player2, "Walking Corpse");
        harness.assertNotInGraveyard(player1, "Silent Departure");
        assertThat(harness.getGameData().getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Silent Departure"));
    }

    @Test
    @DisplayName("Flashback requires its full five-mana cost")
    void cannotFlashbackWithOnlyNormalCastingCost() {
        harness.addToBattlefield(player2, new WalkingCorpse());
        UUID targetId = harness.getPermanentId(player2, "Walking Corpse");
        harness.setGraveyard(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class);

        assertThat(harness.getGameData().stack).isEmpty();
        harness.assertInGraveyard(player1, "Silent Departure");
        harness.assertOnBattlefield(player2, "Walking Corpse");
    }

    @Test
    @DisplayName("Flashback isn't offered while there is no creature to target, and is once there is one")
    void flashbackIsOfferedOnlyWithALegalTarget() {
        harness.setGraveyard(player1, List.of(new SilentDeparture()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        // A spell can't be cast without a legal set of targets (CR 601.2c).
        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(harness.getGameData(), player1.getId())).isEmpty();

        harness.addToBattlefield(player2, new WalkingCorpse());

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(harness.getGameData(), player1.getId())).containsExactly(0);
    }
}
