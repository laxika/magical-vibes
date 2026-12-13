package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.v.ViciousVerse;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StingerquillVoxmancerViciousVerse.class, ViciousVerse.class})
class StingerquillVoxmancerViciousVerseTest extends BaseCardTest {

    @Test
    @DisplayName("Becomes prepared at the beginning of its controller's upkeep")
    void becomesPreparedOnUpkeep() {
        Permanent voxmancer = addVoxmancer();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(voxmancer.isPrepared()).isTrue();
        assertThat(gd.findExiledCard(voxmancer.getPreparedSpellCardId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger when it is already prepared")
    void noTriggerWhenAlreadyPrepared() {
        Permanent voxmancer = addVoxmancer();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        UUID firstCopy = voxmancer.getPreparedSpellCardId();

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(voxmancer.getPreparedSpellCardId()).isEqualTo(firstCopy);
    }

    @Test
    @DisplayName("Does not become prepared on an opponent's upkeep")
    void notOnOpponentsUpkeep() {
        Permanent voxmancer = addVoxmancer();

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(voxmancer.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("Casting the prepared Vicious Verse deals 1 damage to target opponent and unprepares the creature")
    void viciousVerseDamagesOpponent() {
        Permanent voxmancer = prepareVoxmancer();
        int life = gd.playerLifeTotals.get(player2.getId());

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, voxmancer.getPreparedSpellCardId(), player2.getId());
        assertThat(voxmancer.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(life - 1);
    }

    @Test
    @DisplayName("Vicious Verse can't target its controller")
    void viciousVerseCannotTargetSelf() {
        Permanent voxmancer = prepareVoxmancer();

        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, voxmancer.getPreparedSpellCardId(), player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent prepareVoxmancer() {
        Permanent voxmancer = addVoxmancer();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return voxmancer;
    }

    private Permanent addVoxmancer() {
        Permanent voxmancer = harness.addToBattlefieldAndReturn(player1, new StingerquillVoxmancerViciousVerse());
        voxmancer.setSummoningSick(false);
        return voxmancer;
    }
}
