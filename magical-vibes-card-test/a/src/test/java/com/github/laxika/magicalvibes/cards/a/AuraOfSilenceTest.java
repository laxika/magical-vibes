package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.Juggernaut;
import com.github.laxika.magicalvibes.cards.w.WhispersilkCloak;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AuraOfSilence.class, AngelicChorus.class, AngelsFeather.class, GrizzlyBears.class, Juggernaut.class, WhispersilkCloak.class})
class AuraOfSilenceTest extends BaseCardTest {

    // ===== Casting and resolving =====

    @Test
    @DisplayName("Casting Aura of Silence puts it on the stack as an enchantment spell")
    void castingPutsItOnStack() {
        harness.castFromHand(player1, new AuraOfSilence(), "{1}{W}{W}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Aura of Silence");
        assertThat(entry.getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Aura of Silence resolves onto the battlefield")
    void resolvesOntoBattlefield() {
        harness.castFromHand(player1, new AuraOfSilence(), "{1}{W}{W}");
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Aura of Silence");
    }

    // ===== Static ability: cost increase =====

    @Test
    @DisplayName("Opponent's enchantment spells cost {2} more")
    void opponentEnchantmentsCostMore() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        // Player2 tries to cast Angelic Chorus ({3}{W}{W} = 5 mana), needs 7 with Aura
        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();

        // 5 mana is not enough (needs 5 + 2 = 7)
        assertThatThrownBy(() -> harness.castFromHand(player2, new AngelicChorus(), "{3}{W}{W}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Opponent can still cast enchantments with enough mana to cover the increase")
    void opponentCanCastWithEnoughMana() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.WHITE, 2);

        // 7 mana is enough (5 + 2 = 7)
        harness.castFromHand(player2, new AngelicChorus(), "{3}{W}{W}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().stack.getFirst().getCard().getName()).isEqualTo("Angelic Chorus");
        // All 7 mana should be spent (2W colored + 5 generic, including 2 extra)
        assertThat(harness.getGameData().playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Own enchantment spells are not affected by own Aura of Silence")
    void ownEnchantmentsNotAffected() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        // Player1 can cast their own enchantment for normal cost
        harness.castFromHand(player1, new AngelicChorus(), "{3}{W}{W}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Creature spells are not affected by cost increase")
    void creatureSpellsNotAffected() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        // Grizzly Bears costs {1}{G} = 2 mana, no increase for creatures
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("Two Auras of Silence stack the cost increase to {4}")
    void twoAurasStackCostIncrease() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.WHITE, 3);
        // Aura costs {1}{W}{W} = 3, plus {4} from two opposing Auras = 7 total

        // 6 mana is not enough (needs 3 + 4 = 7)
        assertThatThrownBy(() -> harness.castFromHand(player2, new AuraOfSilence(), "{1}{W}{W}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("An enchantment spell can be cast under two opposing Auras of Silence by paying {4} more")
    void canPayForTwoAuras() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.WHITE, 4);

        harness.castFromHand(player2, new AuraOfSilence(), "{1}{W}{W}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("With an Aura of Silence on each side, a player's spell is taxed only by the opponent's")
    void onlyOpposingAuraTaxesWhenBothPlayersControlOne() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.castFromHand(player2, new AngelsFeather(), "{2}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    // ===== Sacrifice ability =====

    @Test
    @DisplayName("Sacrificing Aura of Silence removes it from battlefield and puts it in graveyard")
    void sacrificeRemovesFromBattlefield() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);

        harness.assertNotOnBattlefield(player1, "Aura of Silence");
        harness.assertInGraveyard(player1, "Aura of Silence");
    }

    @Test
    @DisplayName("Sacrifice puts activated ability on the stack with target")
    void sacrificePutsAbilityOnStack() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        assertThat(entry.getCard().getName()).isEqualTo("Aura of Silence");
        assertThat(entry.getControllerId()).isEqualTo(player1.getId());
        assertThat(entry.getTargetId()).isEqualTo(targetId);
    }

    @Test
    @DisplayName("Sacrifice ability resolves and destroys target enchantment")
    void sacrificeDestroysTargetEnchantment() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertInGraveyard(player2, "Angelic Chorus");
    }

    @Test
    @DisplayName("Can sacrifice to destroy own enchantment")
    void canDestroyOwnEnchantment() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player1, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player1, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Angelic Chorus");
        harness.assertInGraveyard(player1, "Angelic Chorus");
    }

    @Test
    @DisplayName("Sacrifice ability fizzles if target is removed before resolution")
    void sacrificeFizzlesIfTargetRemoved() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);

        // Remove target before resolution
        harness.getGameData().playerBattlefields.get(player2.getId()).clear();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    @Test
    @DisplayName("Cannot sacrifice targeting a creature")
    void cannotTargetCreature() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new GrizzlyBears());

        UUID bearId = harness.getPermanentId(player2, "Grizzly Bears");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bearId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact or enchantment");
    }

    @Test
    @DisplayName("An invalid target does not pay Aura of Silence's sacrifice cost")
    void invalidTargetDoesNotSacrificeAura() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new GrizzlyBears());

        UUID bearId = harness.getPermanentId(player2, "Grizzly Bears");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bearId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("artifact or enchantment");

        harness.assertOnBattlefield(player1, "Aura of Silence");
        harness.assertNotInGraveyard(player1, "Aura of Silence");
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot sacrifice without specifying a target")
    void cannotSacrificeWithoutTarget() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("requires a target");
    }

    @Test
    @DisplayName("A permanent without Aura of Silence's ability can't be sacrificed for it")
    void cannotSacrificePermanentWithoutAbility() {
        harness.addToBattlefield(player1, new AngelicChorus());
        harness.addToBattlefield(player2, new AngelicChorus());

        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no activated ability");
    }

    @Test
    @DisplayName("Cost increase stops applying after Aura of Silence is sacrificed")
    void costIncreaseStopsAfterSacrifice() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelicChorus());

        // Sacrifice the Aura
        UUID targetId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        // Now player2 should be able to cast enchantments at normal cost
        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        // 3 mana is enough (no more cost increase)
        harness.castFromHand(player2, new AuraOfSilence(), "{1}{W}{W}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().stack.getFirst().getCard().getName()).isEqualTo("Aura of Silence");
    }

    // ===== Artifact interactions =====

    @Test
    @DisplayName("Opponent's artifact spells cost {2} more")
    void opponentArtifactsCostMore() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        // 2 mana is not enough (needs 2 + 2 = 4)
        assertThatThrownBy(() -> harness.castFromHand(player2, new AngelsFeather(), "{2}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Aura taxes artifacts cast by the opponent of its controller")
    void secondPlayerAuraTaxesFirstPlayerArtifact() {
        harness.addToBattlefield(player2, new AuraOfSilence());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromHand(player1, new AngelsFeather(), "{2}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Opponent can cast artifact with enough mana to cover the increase")
    void opponentCanCastArtifactWithEnoughMana() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.castFromHand(player2, new AngelsFeather(), "{2}");

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().stack.getFirst().getCard().getName()).isEqualTo("Angel's Feather");
        assertThat(harness.getGameData().playerManaPools.get(player2.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Opponent's artifact creature spells are taxed — an artifact creature is an artifact spell (CR 205.2b)")
    void opponentArtifactCreaturesCostMore() {
        harness.addToBattlefield(player1, new AuraOfSilence());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Juggernaut()));
        harness.addMana(player2, ManaColor.COLORLESS, 5);

        // Juggernaut is {4}; with the tax it needs {6}, so 5 mana is not enough.
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);

        assertThat(harness.getGameData().stack).hasSize(1);
        assertThat(harness.getGameData().stack.getFirst().getCard().getName()).isEqualTo("Juggernaut");
    }

    @Test
    @DisplayName("Sacrifice ability can destroy target artifact")
    void sacrificeDestroysTargetArtifact() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new AngelsFeather());

        UUID targetId = harness.getPermanentId(player2, "Angel's Feather");
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Angel's Feather");
        harness.assertInGraveyard(player2, "Angel's Feather");
    }

    @Test
    @DisplayName("Aura of Silence cannot target an artifact creature with shroud")
    void cannotTargetArtifactCreatureWithShroud() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        Permanent juggernaut = harness.addToBattlefieldAndReturn(player2, new Juggernaut());
        Permanent cloak = harness.addToBattlefieldAndReturn(player2, new WhispersilkCloak());
        cloak.setAttachedTo(juggernaut.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, juggernaut.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Aura of Silence");
        harness.assertNotInGraveyard(player1, "Aura of Silence");
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Aura of Silence can target itself before paying its sacrifice cost")
    void canTargetItself() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        UUID auraId = harness.getPermanentId(player1, "Aura of Silence");

        harness.activateAbility(player1, 0, null, auraId);

        harness.assertInGraveyard(player1, "Aura of Silence");
        assertThat(harness.getGameData().stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(harness.getGameData().stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Aura of Silence");
        assertThat(harness.getGameData().playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Aura of Silence destroys artifact creatures as artifacts")
    void sacrificeDestroysArtifactCreature() {
        harness.addToBattlefield(player1, new AuraOfSilence());
        harness.addToBattlefield(player2, new Juggernaut());

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player2, "Juggernaut"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Juggernaut");
        harness.assertInGraveyard(player2, "Juggernaut");
        assertThat(harness.getGameData().stack).isEmpty();
    }
}

