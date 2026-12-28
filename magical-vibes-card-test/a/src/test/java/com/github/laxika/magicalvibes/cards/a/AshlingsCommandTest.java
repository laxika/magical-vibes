package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.f.FlamekinGildweaver;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshlingsCommand.class, AirElemental.class, FirdochCore.class, FlamekinGildweaver.class,
        GrizzlyBears.class, Forest.class, Island.class})
class AshlingsCommandTest extends BaseCardTest {

    @Test
    @DisplayName("Copies an Elemental you control and deals 2 damage to each creature the target player controls")
    void copyElementalAndDamageTargetPlayersCreatures() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent enemyElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 2},
                List.of(elemental.getId(), player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(bearsId));
        assertThat(enemyElemental.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("The same player can be the target of both the draw mode and the Treasure mode")
    void drawAndCreateTreasuresCanShareTargetPlayer() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest(), new Island()));
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{1, 3},
                List.of(player2.getId(), player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .hasSize(2)
                .allMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("The copy mode can't target an Elemental an opponent controls")
    void copyModeRejectsElementalControlledByOpponent() {
        Permanent opponentElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 3},
                List.of(opponentElemental.getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The copy mode can't target a creature you control that isn't an Elemental")
    void copyModeRejectsNonElementalControlledByCaster() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 3},
                List.of(bears.getId(), player1.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("If the Elemental is gone, no copy is created but the target player still creates two Treasures")
    void illegalCopyTargetDoesNotPreventTreasuresForLegalPlayerTarget() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 3},
                List.of(elemental.getId(), player2.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(elemental);
        gd.playerGraveyards.get(player1.getId()).add(elemental.getCard());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .hasSize(2)
                .allMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getName().equals("Treasure"));
    }

    @Test
    @DisplayName("The damage mode and the Treasure mode each use their own target player")
    void damageAndTreasuresUseTheirOwnPlayerTargets() {
        Permanent friendlyElemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent enemyElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{2, 3},
                List.of(player2.getId(), player1.getId()));
        harness.passBothPriorities();

        assertThat(friendlyElemental.getMarkedDamage()).isZero();
        assertThat(enemyElemental.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2)
                .allMatch(permanent -> permanent.getCard().getName().equals("Treasure"));
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(enemyElemental);
    }

    @Test
    @DisplayName("The copy mode can copy a noncreature kindred permanent that is an Elemental")
    void copiesNoncreatureKindredElemental() {
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 3},
                List.of(core.getId(), player2.getId()));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Firdoch Core"))
                .hasSize(2)
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(2);
    }

    @Test
    @DisplayName("The token doesn't copy counters, and the copied permanent's enters ability triggers for it")
    void copyIgnoresCountersAndTriggersEntersAbility() {
        Permanent gildweaver = harness.addToBattlefieldAndReturn(player1, new FlamekinGildweaver());
        gildweaver.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setLibrary(player1, List.of(new Forest(), new Island()));
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 1},
                List.of(gildweaver.getId(), player1.getId()));
        resolveAllTriggers();

        List<Permanent> copies = findPermanents(player1, "Flamekin Gildweaver").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(copies).hasSize(1);
        assertThat(copies.getFirst().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The token is created before the damage is dealt, so it is dealt damage when you target yourself")
    void damageModeHitsTheTokenCreatedByTheCopyMode() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent enemyElemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AshlingsCommand()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castModalInstantWithModes(player1, 0, 2, 2, new int[]{0, 2},
                List.of(elemental.getId(), player1.getId()));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Air Elemental"))
                .hasSize(2)
                .allMatch(permanent -> permanent.getMarkedDamage() == 2);
        assertThat(enemyElemental.getMarkedDamage()).isZero();
    }
}
