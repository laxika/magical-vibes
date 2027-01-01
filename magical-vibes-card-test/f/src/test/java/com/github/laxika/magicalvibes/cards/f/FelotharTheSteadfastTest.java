package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.w.WallOfVines;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FelotharTheSteadfast.class, Forest.class, GoblinPiker.class, GrizzlyBears.class,
        HillGiant.class, WallOfVines.class, GloriousAnthem.class})
class FelotharTheSteadfastTest extends BaseCardTest {

    @Test
    @DisplayName("Own creatures assign combat damage equal to toughness")
    void ownCreaturesUseToughnessForCombatDamage() {
        addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent ownWall = addCreatureReady(player1, new WallOfVines());
        Permanent opponentWall = addCreatureReady(player2, new WallOfVines());

        assertThat(gqs.getEffectiveCombatDamage(gd, ownWall)).isEqualTo(3);
        assertThat(gqs.getEffectiveCombatDamage(gd, opponentWall)).isZero();
    }

    @Test
    @DisplayName("Own creatures can attack as though they did not have defender")
    void ownDefenderCanAttack() {
        addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent wall = addCreatureReady(player1, new WallOfVines());
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareAttackers(player1);
        gs.declareAttackers(gd, player1, List.of(battlefieldIndex(player1, wall)), null, null);

        assertThat(wall.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("The defender bypass does not affect an opponent's creatures")
    void opponentDefenderCannotAttack() {
        addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent opponentWall = addCreatureReady(player2, new WallOfVines());
        addCreatureReady(player1, new GrizzlyBears());

        prepareDeclareAttackers(player2);

        assertThatThrownBy(() -> gs.declareAttackers(gd, player2, List.of(battlefieldIndex(player2, opponentWall)), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The activated ability draws by toughness, then discards by power")
    void activatedAbilityUsesSacrificedPowerAndToughness() {
        Permanent felothar = addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent sacrificed = addCreatureReady(player1, new GoblinPiker());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new HillGiant()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
        prepareMainPhase();

        harness.activateAbility(player1, battlefieldIndex(player1, felothar), 0, null, null);
        harness.handlePermanentChosen(player1, sacrificed.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(felothar.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Goblin Piker");
        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Felothar itself deals combat damage equal to its toughness")
    void felotharDealsFiveCombatDamage() {
        Permanent felothar = addCreatureReady(player1, new FelotharTheSteadfast());
        harness.setLife(player2, 20);
        prepareDeclareAttackers(player1);
        gs.declareAttackers(gd, player1, List.of(battlefieldIndex(player1, felothar)), null, null);

        harness.resolveCombatDamage();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Sacrificing a zero-power creature draws without discarding")
    void zeroPowerSacrificeDoesNotDiscard() {
        Permanent felothar = addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent wall = addCreatureReady(player1, new WallOfVines());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
        prepareMainPhase();

        harness.activateAbility(player1, battlefieldIndex(player1, felothar), 0, null, null);
        harness.handlePermanentChosen(player1, wall.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice).isFalse();
        harness.assertInGraveyard(player1, "Wall of Vines");
    }

    @Test
    @DisplayName("Sacrifice uses power and toughness including static boosts before leaving the battlefield")
    void sacrificeIncludesStaticBoosts() {
        Permanent felothar = addCreatureReady(player1, new FelotharTheSteadfast());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GoblinPiker());
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new HillGiant(), new HillGiant(), new HillGiant(), new Forest()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
        prepareMainPhase();

        harness.activateAbility(player1, battlefieldIndex(player1, felothar), 0, null, null);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerHands.get(player1.getId())).allSatisfy(card ->
                assertThat(card).isInstanceOf(HillGiant.class));
    }
}
