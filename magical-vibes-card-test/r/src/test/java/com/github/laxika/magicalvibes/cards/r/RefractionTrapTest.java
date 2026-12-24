package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.ChainReaction;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GnarledMass;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfPunishment;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RefractionTrap.class, GrizzlyBears.class, Shock.class, GiantGrowth.class, ChainReaction.class,
        GnarledMass.class, LeylineOfPunishment.class, VampireNighthawk.class, CrawWurm.class, Pyroclasm.class})
class RefractionTrapTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents damage to the controller and redirects it to any target")
    void preventsDamageAndRedirectsIt() {
        Permanent attacker = addAttacker(player2);
        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, attacker.getId());

        runCombatDamage();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Prevents damage to a controlled permanent and redirects it")
    void preventsDamageToControlledPermanent() {
        Permanent blocker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        Permanent attacker = addAttacker(player2);
        blockAttackerAt(blocker, 0);
        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, attacker.getId());

        runCombatDamage();

        assertThat(blocker.getMarkedDamage()).isZero();
        assertThat(attacker.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Can pay {W} after an opponent casts a red instant")
    void canUseAlternateCostAfterRedInstant() {
        castRedInstantFromOpponent();
        Permanent source = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        preparePlayer1MainPhase();
        harness.castWithAlternateCost(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, source.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Alternate cost is unavailable without an opponent red instant or sorcery")
    void alternateCostRequiresRedInstantOrSorcery() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        preparePlayer2MainPhase();
        harness.castAndResolveInstant(player2, 0, creature.getId());

        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        preparePlayer1MainPhase();

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("condition is not met");
    }

    @Test
    @DisplayName("Resolution asks the controller to choose a damage source")
    void choosesSourceOnResolution() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        castForMana(player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Damage from an unchosen source is not prevented")
    void onlyPreventsChosenSourceDamage() {
        Permanent chosen = addAttacker(player2);
        addAttacker(player2);
        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, chosen.getId());

        runCombatDamage();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The controller's own red instant does not enable the alternate cost")
    void ownRedInstantDoesNotEnableAlternateCost() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("condition is not met");
    }

    @Test
    @DisplayName("Can pay the alternate cost after an opponent casts a red sorcery")
    void canUseAlternateCostAfterRedSorcery() {
        harness.setHand(player2, List.of(new ChainReaction()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        preparePlayer2MainPhase();
        harness.castSorcery(player2, 0);
        harness.passBothPriorities();
        Permanent source = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        preparePlayer1MainPhase();
        harness.castWithAlternateCost(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, source.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Prevents only three damage when the chosen source deals five")
    void capsPreventionAtThree() {
        Permanent attacker = addAttacker(player2);
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, attacker.getId());

        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, attacker.getId());
        runCombatDamage();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Prevented damage is dealt by Refraction Trap to its creature target")
    void dealsPreventedDamageToCreatureTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent attacker = addAttacker(player2);

        castForMana(target.getId());
        harness.handlePermanentChosen(player1, attacker.getId());
        runCombatDamage();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("The damage is dealt by Refraction Trap, so the chosen source's lifelink gains its controller nothing")
    void preventedDamageIsNotTheChosenSourcesLifelinkDamage() {
        Permanent attacker = addAttacker(player2, new VampireNighthawk());
        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, attacker.getId());

        runCombatDamage();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The damage is dealt by Refraction Trap, so the chosen source's deathtouch doesn't apply to it")
    void preventedDamageIsNotTheChosenSourcesDeathtouchDamage() {
        Permanent target = addCreatureReady(player2, new GnarledMass());
        Permanent attacker = addAttacker(player2, new VampireNighthawk());
        castForMana(target.getId());
        harness.handlePermanentChosen(player1, attacker.getId());

        runCombatDamage();

        harness.assertLife(player1, 20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Damage that can't be prevented is dealt normally and Refraction Trap deals none")
    void unpreventableDamageIsNeitherPreventedNorDealtByTheTrap() {
        harness.addToBattlefield(player2, new LeylineOfPunishment());
        Permanent attacker = addAttacker(player2);
        castForMana(player2.getId());
        harness.handlePermanentChosen(player1, attacker.getId());

        runCombatDamage();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A chosen burn spell's damage to you is prevented and Refraction Trap deals that much")
    void preventsChosenSpellDamageToYou() {
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());

        castInResponse(player2.getId());
        harness.handlePermanentChosen(player1, shock.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A chosen burn spell's damage to a creature you control is prevented and dealt by Refraction Trap")
    void preventsChosenSpellDamageToYourCreature() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, bears.getId());

        castInResponse(player2.getId());
        harness.handlePermanentChosen(player1, shock.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(bears.getMarkedDamage()).isZero();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The chosen source's damage to several of your creatures at once uses the shield up once")
    void sharedByAllDamageTheChosenSourceDealsAtOnce() {
        Permanent first = addCreatureReady(player1, new CrawWurm());
        Permanent second = addCreatureReady(player1, new CrawWurm());
        Pyroclasm pyroclasm = new Pyroclasm();
        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(pyroclasm));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castSorcery(player2, 0, 0);

        castInResponse(player2.getId());
        harness.handlePermanentChosen(player1, pyroclasm.getId());
        harness.passBothPriorities();

        assertThat(first.getMarkedDamage() + second.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 17);
    }

    private void castInResponse(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }

    private void castForMana(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new RefractionTrap()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0, targetId);
    }

    private void castRedInstantFromOpponent() {
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        preparePlayer2MainPhase();
        harness.castAndResolveInstant(player2, 0, player2.getId());
    }

    private Permanent addAttacker(com.github.laxika.magicalvibes.model.Player player) {
        return addAttacker(player, new GrizzlyBears());
    }

    private Permanent addAttacker(com.github.laxika.magicalvibes.model.Player player,
                                  com.github.laxika.magicalvibes.model.Card card) {
        Permanent attacker = addCreatureReady(player, card);
        attacker.setAttacking(true);
        harness.forceActivePlayer(player);
        return attacker;
    }

    private void runCombatDamage() {
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private void preparePlayer1MainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void preparePlayer2MainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
