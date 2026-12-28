package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(LightfootRogue.class)
class LightfootRogueTest extends BaseCardTest {

    @Test
    @DisplayName("A result from 1 through 9 grants deathtouch")
    void lowRollGrantsDeathtouch() {
        Permanent rogue = attackWithRoll(9);

        assertThat(PermanentGrants.powerBoostOf(gd, rogue)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, rogue)).containsExactly(Keyword.DEATHTOUCH);
    }

    @Test
    @DisplayName("A result from 10 through 19 grants +1/+0 and deathtouch")
    void middleRollBoostsAndGrantsDeathtouch() {
        Permanent rogue = attackWithRoll(10);

        assertThat(PermanentGrants.powerBoostOf(gd, rogue)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, rogue)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, rogue)).containsExactly(Keyword.DEATHTOUCH);
    }

    @Test
    @DisplayName("A result of 20 grants +3/+0, first strike, and deathtouch")
    void criticalRollBoostsAndGrantsKeywords() {
        Permanent rogue = attackWithRoll(20);

        assertThat(PermanentGrants.powerBoostOf(gd, rogue)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, rogue)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, rogue))
                .containsExactlyInAnyOrder(Keyword.FIRST_STRIKE, Keyword.DEATHTOUCH);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 19})
    @DisplayName("The remaining range boundaries select the correct outcome")
    void remainingRangeBoundaries(int result) {
        Permanent rogue = attackWithRoll(result);

        assertThat(PermanentGrants.powerBoostOf(gd, rogue)).isEqualTo(result == 1 ? 0 : 1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, rogue)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, rogue)).containsExactly(Keyword.DEATHTOUCH);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 20})
    @DisplayName("Every roll outcome expires at the end of the turn")
    void rollOutcomeExpiresAtEndOfTurn(int result) {
        Permanent rogue = attackWithRoll(result);
        assertThat(PermanentGrants.keywordsOf(gd, rogue)).contains(Keyword.DEATHTOUCH);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, rogue)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, rogue)).isZero();
        assertThat(gqs.hasKeyword(gd, rogue, Keyword.DEATHTOUCH)).isFalse();
        assertThat(gqs.hasKeyword(gd, rogue, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("An attacking Rogue does not grant its bonuses to another Rogue")
    void bonusesApplyOnlyToAttackingRogue() {
        Permanent otherRogue = addCreatureReady(player1, new LightfootRogue());
        harness.forceDieRolls(20);
        Permanent attacker = addCreatureReady(player1, new LightfootRogue());

        declareAttackers(List.of(1));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(3);
        assertThat(PermanentGrants.keywordsOf(gd, attacker))
                .containsExactlyInAnyOrder(Keyword.FIRST_STRIKE, Keyword.DEATHTOUCH);
        assertThat(PermanentGrants.powerBoostOf(gd, otherRogue)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, otherRogue)).isEmpty();
    }

    private Permanent attackWithRoll(int result) {
        harness.forceDieRolls(result);
        Permanent rogue = addCreatureReady(player1, new LightfootRogue());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        return rogue;
    }
}
