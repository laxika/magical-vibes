package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OrcishOriflamme;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Chastise.class, GrizzlyBears.class, DrudgeSkeletons.class, OrcishOriflamme.class})
class ChastiseTest extends BaseCardTest {

    private void prepareChastise() {
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Chastise()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.passPriority(player1);
    }

    private void castChastise(UUID targetId) {
        prepareChastise();
        harness.castInstant(player2, 0, targetId);
    }

    private void castAndResolveChastise(UUID targetId) {
        prepareChastise();
        harness.castAndResolveInstant(player2, 0, targetId);
    }

    private Permanent addAttacker(Player owner) {
        Permanent attacker = addCreatureReady(owner, new GrizzlyBears());
        attacker.setAttacking(true);
        return attacker;
    }

    @Test
    @DisplayName("Destroys the attacking creature and controller gains life equal to its power")
    void destroysAndGainsLife() {
        harness.setLife(player2, 15);
        Permanent attacker = addAttacker(player1);

        castAndResolveChastise(attacker.getId());

        // Grizzly Bears (2/2) destroyed -> into owner's graveyard
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        // Caster gains life equal to power (2): 15 + 2 = 17
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Life gain accounts for power modifiers")
    void lifeGainAccountsForPowerModifiers() {
        harness.setLife(player2, 10);
        Permanent attacker = addAttacker(player1);
        PermanentGrants.setPowerBoost(gd, attacker, 3); // 2 + 3 = 5 effective power

        castAndResolveChastise(attacker.getId());

        // Effective power 5 -> caster gains 5 life (10 + 5 = 15)
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Gains life even when the attacking creature regenerates")
    void gainsLifeWhenTargetRegenerates() {
        harness.setLife(player2, 15);
        Permanent attacker = addAttacker(player1);
        WaitingEffects.addRegenerationShields(gd, attacker.getId(), 1);

        castAndResolveChastise(attacker.getId());

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(attacker.isTapped()).isTrue();
        assertThat(attacker.isAttacking()).isFalse();
        assertThat(gd.regenerationShieldCount(attacker.getId())).isZero();
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Cannot target a non-attacking creature")
    void cannotTargetNonAttackingCreature() {
        addAttacker(player2); // valid target elsewhere so spell is playable
        harness.addToBattlefield(player1, new GrizzlyBears());
        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");

        prepareChastise();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("attacking creature");
    }

    @Test
    @DisplayName("Fizzles if target creature is removed before resolution")
    void fizzlesIfTargetRemoved() {
        harness.setLife(player2, 20);
        Permanent attacker = addAttacker(player1);

        castChastise(attacker.getId());
        harness.getGameData().playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        // No life gain when the spell fizzles
        harness.assertLife(player2, 20);
        assertThat(gameLogContains("fizzles")).isTrue();
        harness.assertInGraveyard(player2, "Chastise");
    }

    @Test
    @DisplayName("Fizzles if the target stops attacking before resolution")
    void fizzlesIfTargetStopsAttacking() {
        harness.setLife(player2, 20);
        Permanent attacker = addAttacker(player1);

        castChastise(attacker.getId());
        attacker.setAttacking(false);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 20);
        assertThat(gameLogContains("fizzles")).isTrue();
        harness.assertInGraveyard(player2, "Chastise");
    }

    @Test
    @DisplayName("Uses the surviving creature's power after regeneration removes its attacking bonus")
    void usesPowerAfterRegeneration() {
        harness.setLife(player2, 15);
        harness.addToBattlefield(player1, new OrcishOriflamme());
        Permanent attacker = addCreatureReady(player1, new DrudgeSkeletons());
        attacker.setAttacking(true);
        WaitingEffects.addRegenerationShields(gd, attacker.getId(), 1);

        castAndResolveChastise(attacker.getId());

        harness.assertOnBattlefield(player1, "Drudge Skeletons");
        harness.assertNotInGraveyard(player1, "Drudge Skeletons");
        assertThat(attacker.isAttacking()).isFalse();
        assertThat(attacker.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(attacker.getId())).isZero();
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Uses power at resolution rather than when the spell was cast")
    void usesPowerAtResolution() {
        harness.setLife(player2, 15);
        Permanent attacker = addAttacker(player1);

        castChastise(attacker.getId());
        PermanentGrants.setPowerBoost(gd, attacker, 3);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Negative power causes no life gain or life loss")
    void negativePowerDoesNotChangeLife() {
        harness.setLife(player2, 15);
        Permanent attacker = addAttacker(player1);
        PermanentGrants.setPowerBoost(gd, attacker, -3);

        castAndResolveChastise(attacker.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player2, 15);
    }
}
