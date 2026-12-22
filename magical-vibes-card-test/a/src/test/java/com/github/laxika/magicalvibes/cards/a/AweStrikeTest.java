package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.SourceNextDamageToAnyTargetShield;
import com.github.laxika.magicalvibes.cards.s.SpikeshotGoblin;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.t.ThrashingWumpus;
import com.github.laxika.magicalvibes.cards.t.Triskelion;
import com.github.laxika.magicalvibes.cards.y.YotianSoldier;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AweStrike.class, SpikeshotGoblin.class, YotianSoldier.class, Shatter.class, Triskelion.class,
        ThrashingWumpus.class, AgelessEntity.class})
class AweStrikeTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents the target creature's next noncombat damage and gains that much life")
    void preventsTargetCreaturesNextNoncombatDamage() {
        harness.setLife(player1, 20);
        Permanent spikeshotGoblin = addCreatureReady(player2, new SpikeshotGoblin());
        castAweStrike(spikeshotGoblin.getId());

        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.activateAbility(player2, indexOf(player2, spikeshotGoblin), null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        assertThat(gd.shields(SourceNextDamageToAnyTargetShield.class)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the target creature's next combat damage and gains the full prevented amount")
    void preventsTargetCreaturesNextCombatDamage() {
        harness.setLife(player1, 20);
        Permanent attacker = addCreatureReady(player2, creatureWithPower(4));
        castAweStrike(attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        assertThat(gd.shields(SourceNextDamageToAnyTargetShield.class)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the target creature's next damage to another creature and gains that much life")
    void preventsTargetCreaturesNextDamageToAnotherCreature() {
        harness.setLife(player1, 20);
        Permanent source = addCreatureReady(player2, new SpikeshotGoblin());
        Permanent recipient = addCreatureReady(player1, new YotianSoldier());
        castAweStrike(source.getId());

        harness.addMana(player2, ManaColor.RED, 1);
        harness.activateAbility(player2, indexOf(player2, source), null, recipient.getId());
        harness.passBothPriorities();

        assertThat(recipient.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        assertThat(gd.shields(SourceNextDamageToAnyTargetShield.class)).isEmpty();
    }

    @Test
    @DisplayName("A different creature's damage is not prevented and the shield remains")
    void doesNotPreventDamageFromDifferentCreature() {
        harness.setLife(player1, 20);
        Permanent target = addCreatureReady(player2, creatureWithPower(4));
        Permanent other = addCreatureReady(player2, creatureWithPower(2));
        castAweStrike(target.getId());

        other.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.shields(SourceNextDamageToAnyTargetShield.class))
                .anyMatch(shield -> shield.sourceId().equals(target.getId()));
    }

    @Test
    @DisplayName("The prevention shield expires at the end of the turn")
    void preventionShieldExpiresAtEndOfTurn() {
        harness.setLife(player1, 20);
        Permanent attacker = addCreatureReady(player2, creatureWithPower(4));
        castAweStrike(attacker.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        attacker.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.getLife(player1.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Cannot target a player")
    void cannotTargetPlayer() {
        harness.setHand(player1, List.of(new AweStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Only the first damage event is prevented")
    void doesNotPreventSecondDamageEvent() {
        harness.setLife(player1, 20);
        Permanent source = addCreatureReady(player2, new SpikeshotGoblin());
        castAweStrike(source.getId());

        harness.addMana(player2, ManaColor.RED, 2);
        harness.activateAbility(player2, indexOf(player2, source), null, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 21);

        source.untap();
        harness.activateAbility(player2, indexOf(player2, source), null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Can target your own creature and gains life for damage prevented to an opponent")
    void preventsOwnCreaturesDamageToOpponent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent source = addCreatureReady(player1, new SpikeshotGoblin());
        castAweStrike(source.getId());

        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, indexOf(player1, source), null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Prevents an activated ability's damage after its creature source leaves the battlefield")
    void preventsDamageAfterSourceLeavesBattlefield() {
        harness.setLife(player1, 20);
        Permanent source = harness.enterBattlefieldAndReturn(player2, new Triskelion());
        castAweStrike(source.getId());

        harness.activateAbility(player2, indexOf(player2, source), null, player1.getId());
        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.assertNotOnBattlefield(player2, "Triskelion");
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Prevents all the damage the target creature deals to several creatures and players at once")
    void preventsNoncombatDamageToEveryRecipientOfOneEvent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent wumpus = addCreatureReady(player2, new ThrashingWumpus());
        Permanent soldier = addCreatureReady(player1, new YotianSoldier());
        castAweStrike(wumpus.getId());

        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.activateAbility(player2, indexOf(player2, wumpus), null, null);
        harness.passBothPriorities();

        assertThat(wumpus.getMarkedDamage()).isZero();
        assertThat(soldier.getMarkedDamage()).isZero();
        harness.assertLife(player2, 20);
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Combat damage prevented to two blockers is gained as one life-gain event")
    void gainsLifeOnceForDamagePreventedToTwoBlockers() {
        harness.setLife(player1, 20);
        Permanent entity = addCreatureReady(player1, new AgelessEntity());
        Permanent firstBlocker = addCreatureReady(player2, new YotianSoldier());
        Permanent secondBlocker = addCreatureReady(player2, new YotianSoldier());
        castAweStrike(entity.getId());
        entity.setAttacking(true);
        firstBlocker.setBlocking(true);
        firstBlocker.addBlockingTarget(0);
        secondBlocker.setBlocking(true);
        secondBlocker.addBlockingTarget(0);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            resolveCombat();
            harness.handleCombatDamageAssigned(player1, 0,
                    Map.of(firstBlocker.getId(), 2, secondBlocker.getId(), 2));
        });

        assertThat(firstBlocker.getMarkedDamage()).isZero();
        assertThat(secondBlocker.getMarkedDamage()).isZero();
        harness.assertLife(player1, 24);
        // One "whenever you gain life" ability for the total of 4, not one for each blocker.
        assertThat(gd.stack).hasSize(1);
    }

    private void castAweStrike(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new AweStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, targetId);
    }

    private YotianSoldier creatureWithPower(int power) {
        YotianSoldier card = new YotianSoldier();
        card.setPower(power);
        return card;
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }
}
