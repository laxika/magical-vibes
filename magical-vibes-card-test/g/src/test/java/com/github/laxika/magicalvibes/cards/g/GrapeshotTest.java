package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.a.AegisSculptor;
import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
import com.github.laxika.magicalvibes.cards.s.StormKilnArtist;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({Grapeshot.class, AshcoatBear.class, StormKilnArtist.class, AegisSculptor.class})
class GrapeshotTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 1 damage to target player")
    void dealsDamageToPlayer() {
        harness.setLife(player2, 20);
        castGrapeshot(player2.getId());

        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Deals 1 damage to target creature")
    void dealsDamageToCreature() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new AshcoatBear()).getId();
        castGrapeshot(targetId);

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()).getFirst().getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Storm creates one copy for each spell cast before Grapeshot")
    void stormCreatesCopiesForEachPriorSpell() {
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castEarlierThisTurn(gd, player2.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());

        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(2);
    }

    @Test
    @DisplayName("Storm copies deal damage when their targets are unchanged")
    void stormCopiesDealDamageToOriginalTarget() {
        harness.setLife(player2, 20);
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castEarlierThisTurn(gd, player2.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());

        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(2);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("A Storm copy may be retargeted to another player")
    void stormCopyMayChooseNewTargetPlayer() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());

        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Storm ignores spells cast after Grapeshot")
    void stormCountIsFixedWhenGrapeshotIsCast() {
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());
        castEarlierThisTurn(gd, player2.getId(), new AshcoatBear());

        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A Storm copy may target a creature independently of the original spell")
    void stormCopyMayChooseNewTargetCreature() {
        UUID creatureId = harness.addToBattlefieldAndReturn(player2, new AshcoatBear()).getId();
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, creatureId);
        resolveAllTriggers();

        assertThat(findPermanent(player2, "Ashcoat Bear").getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 19);
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(2);
    }

    @Test
    @DisplayName("Abilities the storm copies trigger go on the stack only once every copy's targets are decided")
    void copyTriggersWaitForEveryCopy() {
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castEarlierThisTurn(gd, player2.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());
        // Added after the cast, so only the copies trigger its "whenever you copy" ability.
        harness.addToBattlefield(player1, new StormKilnArtist());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        // The first copy is on the stack, but its trigger waits for the second copy (CR 603.3).
        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(1);
        assertThat(gd.stack).noneMatch(GrapeshotTest::isStormKilnArtistTrigger);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).extracting(entry -> entry.isCopy() ? "copy"
                        : isStormKilnArtistTrigger(entry) ? "trigger" : "original")
                .containsExactly("original", "copy", "copy", "trigger", "trigger");
    }

    @Test
    @DisplayName("Ward triggers from storm copies retargeted at a ward creature go on the stack above every copy")
    void wardTriggersFromRetargetedCopiesWaitForEveryCopy() {
        UUID sculptorId = harness.addToBattlefieldAndReturn(player2, new AegisSculptor()).getId();
        castEarlierThisTurn(gd, player1.getId(), new AshcoatBear());
        castEarlierThisTurn(gd, player2.getId(), new AshcoatBear());
        castGrapeshot(player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, sculptorId);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, sculptorId);

        assertThat(gd.stack).extracting(entry -> entry.isCopy() ? "copy"
                        : entry.getCard().getName().equals("Aegis Sculptor") ? "ward" : "original")
                .containsExactly("original", "copy", "copy", "ward", "ward");
    }

    private static boolean isStormKilnArtistTrigger(StackEntry entry) {
        return entry.getCard().getName().equals("Storm-Kiln Artist");
    }

    private void castGrapeshot(UUID targetId) {
        harness.setHand(player1, List.of(new Grapeshot()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, targetId);
    }

}
