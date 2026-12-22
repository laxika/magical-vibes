package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.Disfigure;
import com.github.laxika.magicalvibes.cards.g.GiantCindermaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeatherbackBaloth;
import com.github.laxika.magicalvibes.cards.m.MineWorker;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.service.turn.TurnCleanupService;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmixFiligreeThrasher.class, Disfigure.class, GiantCindermaw.class, GrizzlyBears.class,
        LeatherbackBaloth.class, MineWorker.class, Ornithopter.class})
class ArmixFiligreeThrasherTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding on attack gives a defending creature -X/-X from artifacts")
    void discardingWeakensDefendingCreature() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new LeatherbackBaloth());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player1, List.of(new Ornithopter()));
        harness.addToBattlefield(player1, new Ornithopter());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(-3);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining the attack trigger does not discard or weaken")
    void decliningDoesNothing() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The reflexive target must be a creature defending player controls")
    void onlyDefendingCreatureIsLegalTarget() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent defendingCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, defendingCreature.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The temporary debuff wears off at end of turn")
    void debuffWearsOffAtEndOfTurn() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-1);
        GameTestEngineContext.get().getBean(TurnCleanupService.class).applyCleanupResets(gd);

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @CardUsed({ArmixFiligreeThrasher.class, MineWorker.class, GiantCindermaw.class})
    @DisplayName("A discarded artifact card counts toward X but the opponent's artifacts don't")
    void discardedArtifactCountsButOpponentsArtifactsDoNot() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new GiantCindermaw());
        harness.addToBattlefield(player2, new MineWorker());
        harness.setGraveyard(player2, List.of(new MineWorker()));
        harness.setHand(player1, List.of(new MineWorker()));

        attackDiscardAndTarget(target);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(-2);
    }

    @Test
    @CardUsed({ArmixFiligreeThrasher.class, MineWorker.class, GrizzlyBears.class, LeatherbackBaloth.class})
    @DisplayName("X is counted as the reflexive ability resolves and doesn't change afterwards")
    void amountIsFixedAsReflexiveAbilityResolves() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new LeatherbackBaloth());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        attackDiscardAndTarget(target);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        harness.addToBattlefield(player1, new MineWorker());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(-2);

        harness.addToBattlefield(player1, new MineWorker());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(-2);
    }

    @Test
    @CardUsed({ArmixFiligreeThrasher.class, MineWorker.class, GiantCindermaw.class, Disfigure.class})
    @DisplayName("Killing Armix in response leaves the reflexive ability, which counts Armix in the graveyard")
    void reflexiveAbilityResolvesAfterArmixDies() {
        Permanent armix = addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new GiantCindermaw());
        harness.setHand(player1, List.of(new MineWorker()));
        harness.setHand(player2, List.of(new Disfigure()));

        attackDiscardAndTarget(target);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, armix.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Armix, Filigree Thrasher");
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(-2);
    }

    @Test
    @CardUsed({ArmixFiligreeThrasher.class, GiantCindermaw.class})
    @DisplayName("With no card in hand there is nothing to discard and no creature is weakened")
    void emptyHandDoesNothing() {
        addCreatureReady(player1, new ArmixFiligreeThrasher());
        Permanent target = addCreatureReady(player2, new GiantCindermaw());
        harness.setHand(player1, List.of());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction())
                .isNotInstanceOf(PendingInteraction.DiscardChoice.class)
                .isNotInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @CardUsed({ArmixFiligreeThrasher.class, MineWorker.class})
    @DisplayName("A card can be discarded even if the defending player controls no creature")
    void canDiscardWithoutLegalTarget() {
        Permanent armix = addCreatureReady(player1, new ArmixFiligreeThrasher());
        harness.setHand(player1, List.of(new MineWorker()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Mine Worker");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(PermanentGrants.toughnessBoostOf(gd, armix)).isZero();
    }

    /** Attacks with Armix, discards the first card in hand and targets {@code target} with the reflexive ability. */
    private void attackDiscardAndTarget(Permanent target) {
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, target.getId());
    }
}
