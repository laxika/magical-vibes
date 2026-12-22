package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockToTargetUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AtlasSizableStooge.class, AradaraExpress.class,GrizzlyBears.class, SerraAngel.class})
class AtlasSizableStoogeTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking gains life for each creature you control with power 4 or greater")
    void attackingGainsLifeForQualifyingCreatures() {
        addCreatureReady(player1, new AtlasSizableStooge());
        addCreatureReady(player1, new SerraAngel());
        addCreatureReady(player1, new GrizzlyBears());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 2);
    }

    @Test
    @DisplayName("Blocking gains life for each creature you control with power 4 or greater")
    void blockingGainsLifeForQualifyingCreatures() {
        addCreatureReady(player1, new AtlasSizableStooge());
        addCreatureReady(player1, new SerraAngel());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 2);
    }

    @Test
    @DisplayName("Blocking multiple creatures triggers the life gain only once")
    void blockingMultipleCreaturesGainsLifeOnce() {
        Permanent atlas = addCreatureReady(player1, new AtlasSizableStooge());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantAdditionalBlockToTargetUntilEndOfTurnEffect(1), atlas.getId(), Duration.UNTIL_END_OF_TURN));
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackersAndPrepareBlockers(player2, List.of(0, 1));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(0, 1)));
        resolveAllTriggers();

        harness.assertLife(player1, startingLife + 1);
    }

    @Test
    @DisplayName("Life gain counts current power at resolution and ignores opposing creatures")
    void countsCurrentPowerAtResolution() {
        addCreatureReady(player1, new AtlasSizableStooge());
        Permanent angel = addCreatureReady(player1, new SerraAngel());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new SerraAngel());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player1, List.of(0));
        PermanentGrants.setPowerBoost(gd, angel, -1);
        PermanentGrants.setPowerBoost(gd, bears, 2);
        resolveAllTriggers();

        harness.assertLife(player1, startingLife + 2);
    }

    @Test
    @DisplayName("The attack trigger resolves after Atlas leaves and does not count its last known power")
    void resolvesAfterAtlasLeavesBattlefield() {
        Permanent atlas = addCreatureReady(player1, new AtlasSizableStooge());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new SerraAngel());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player1, List.of(0));
        gd.playerBattlefields.get(player1.getId()).remove(atlas);
        gd.playerGraveyards.get(player1.getId()).add(atlas.getCard());
        resolveAllTriggers();

        harness.assertLife(player1, startingLife);
    }

    @Test
    @DisplayName("An uncrewed Vehicle with power 4 or greater is not counted")
    void doesNotCountUncrewedVehicle() {
        addCreatureReady(player1, new AtlasSizableStooge());
        harness.addToBattlefield(player1, new AradaraExpress());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        harness.assertLife(player1, startingLife + 1);
    }

    @Test
    @DisplayName("Another creature attacking without Atlas gains no life")
    void anotherCreatureAttackingDoesNotTrigger() {
        addCreatureReady(player1, new AtlasSizableStooge());
        addCreatureReady(player1, new SerraAngel());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();

        harness.assertLife(player1, startingLife);
    }
}
