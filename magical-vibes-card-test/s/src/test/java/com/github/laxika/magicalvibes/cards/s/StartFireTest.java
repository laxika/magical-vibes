package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvokeCalamity;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StartFire.class, GrizzlyBears.class})
class StartFireTest extends BaseCardTest {

    @Test
    @DisplayName("Start creates two 1/1 Warriors with vigilance")
    void startCreatesTwoVigilantWarriors() {
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalInstant(player1, 0, 0, List.of());
        harness.passBothPriorities();

        List<Permanent> warriors = findPermanents(player1, "Warrior").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(warriors).hasSize(2);
        assertThat(warriors).allSatisfy(warrior -> {
            assertThat(warrior.getCard().getPower()).isEqualTo(1);
            assertThat(warrior.getCard().getToughness()).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, warrior, Keyword.VIGILANCE)).isTrue();
        });
    }

    @Test
    @DisplayName("Fire divides 2 damage between two targets")
    void fireDividesTwoDamageAmongTwoTargets() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int lifeBefore = gd.getLife(player2.getId());

        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).targetIds(List.of(player2.getId(), bears.getId()))
                .damageAssignments(Map.of(player2.getId(), 1, bears.getId(), 1)).build());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 1);
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Fire may deal both damage to one target")
    void fireCanDealBothDamageToOneTarget() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        int lifeBefore = gd.getLife(player2.getId());
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).targetIds(List.of(player2.getId()))
                .damageAssignments(Map.of(player2.getId(), 2)).build());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Fire's 2 damage to one creature destroys a 2-toughness creature")
    void fireCanDestroyACreatureWithBothDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).targetIds(List.of(bears.getId()))
                .damageAssignments(Map.of(bears.getId(), 2)).build());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Warrior")).isEmpty();
    }

    @Test
    @DisplayName("A target that leaves keeps its share of Fire's damage undealt")
    void fireDoesNotRedistributeDamageWhenOneTargetLeaves() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int lifeBefore = gd.getLife(player2.getId());
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).targetIds(List.of(player2.getId(), bears.getId()))
                .damageAssignments(Map.of(player2.getId(), 1, bears.getId(), 1)).build());
        gd.playerBattlefields.get(player2.getId()).remove(bears);
        gd.playerHands.get(player2.getId()).add(bears.getCard());
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 1);
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Fire can't assign 0 damage to a target (CR 601.2d)")
    void fireRejectsATargetAssignedZeroDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new StartFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1)
                .targetIds(List.of(player2.getId(), bears.getId()))
                .damageAssignments(Map.of(player2.getId(), 2, bears.getId(), 0)).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Fire cast from a graveyard by an effect has its targets and division chosen as it is cast")
    @CardUsed(InvokeCalamity.class)
    void fireCastByAnEffectDividesItsDamage() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        StartFire startFire = new StartFire();
        harness.setGraveyard(player1, List.of(startFire));
        int lifeBefore = gd.getLife(player2.getId());
        harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
        harness.passBothPriorities();
        while (!gd.pendingMayAbilities.getFirst().sourceCard().getId().equals(startFire.getId())) {
            harness.handleMayAbilityChosen(player1, false);
        }
        harness.handleMayAbilityChosen(player1, true);

        harness.handleListChoice(player1, gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .options().stream().filter(option -> option.startsWith("Fire")).findFirst().orElseThrow());
        // Two targets for 2 damage: each is dealt 1, the only division (CR 601.2d).
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), bears.getId()));
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Fire");
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 1);
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
    }
}
