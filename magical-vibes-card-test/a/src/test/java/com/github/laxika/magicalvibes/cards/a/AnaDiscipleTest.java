package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CetaSanctuary;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnaDisciple.class, AngelfireCrusader.class, CetaSanctuary.class})
class AnaDiscipleTest extends BaseCardTest {

    @Test
    @DisplayName("Blue ability gives target creature flying until end of turn")
    void givesTargetCreatureFlyingUntilEndOfTurn() {
        addCreatureReady(player1, new AnaDisciple());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AngelfireCrusader());
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Black ability gives target creature -2/-0 until end of turn")
    void weakensTargetCreatureUntilEndOfTurn() {
        addCreatureReady(player1, new AnaDisciple());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AngelfireCrusader());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(0);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(0);
    }

    @Test
    @DisplayName("Blue ability cannot target a noncreature permanent")
    void abilitiesCannotTargetNoncreaturePermanent() {
        addCreatureReady(player1, new AnaDisciple());
        Permanent sanctuary = harness.addToBattlefieldAndReturn(player2, new CetaSanctuary());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, sanctuary.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Each ability can target the Disciple itself")
    void bothAbilitiesCanTargetTheDiscipleItself(int abilityIndex) {
        Permanent disciple = addCreatureReady(player1, new AnaDisciple());
        harness.addMana(player1, abilityIndex == 0 ? ManaColor.BLUE : ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, abilityIndex, null, disciple.getId());

        assertThat(disciple.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, disciple, Keyword.FLYING)).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, disciple)).isZero();

        harness.passBothPriorities();

        if (abilityIndex == 0) {
            assertThat(gqs.hasKeyword(gd, disciple, Keyword.FLYING)).isTrue();
        } else {
            assertThat(gqs.getEffectivePower(gd, disciple)).isEqualTo(-1);
            assertThat(gqs.getEffectiveToughness(gd, disciple)).isEqualTo(1);
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(disciple);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be activated while the Disciple is summoning sick")
    void neitherAbilityCanBeActivatedWhileSummoningSick(int abilityIndex) {
        Permanent disciple = harness.addToBattlefieldAndReturn(player1, new AnaDisciple());
        harness.addMana(player1, abilityIndex == 0 ? ManaColor.BLUE : ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, disciple.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(disciple.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be activated while the Disciple is tapped")
    void neitherAbilityCanBeActivatedWhileTapped(int abilityIndex) {
        Permanent disciple = addCreatureReady(player1, new AnaDisciple());
        disciple.tap();
        harness.addMana(player1, abilityIndex == 0 ? ManaColor.BLUE : ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, disciple.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Neither ability can be paid for with the other ability's color")
    void neitherAbilityCanBePaidWithTheOtherColor(int abilityIndex) {
        Permanent disciple = addCreatureReady(player1, new AnaDisciple());
        harness.addMana(player1, abilityIndex == 0 ? ManaColor.BLACK : ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, abilityIndex, null, disciple.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(disciple.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Each ability still resolves after the Disciple leaves the battlefield")
    void abilitiesResolveAfterTheDiscipleLeavesTheBattlefield(int abilityIndex) {
        Permanent disciple = addCreatureReady(player1, new AnaDisciple());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AngelfireCrusader());
        harness.addMana(player1, abilityIndex == 0 ? ManaColor.BLUE : ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, abilityIndex, null, target.getId());
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, disciple));
        harness.assertInGraveyard(player1, "Ana Disciple");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isEqualTo(abilityIndex == 0);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(abilityIndex == 0 ? 0 : -2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("Black ability cannot target a noncreature permanent")
    void blackAbilityCannotTargetNoncreaturePermanent() {
        addCreatureReady(player1, new AnaDisciple());
        Permanent sanctuary = harness.addToBattlefieldAndReturn(player2, new CetaSanctuary());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, sanctuary.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
