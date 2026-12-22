package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Stun;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmoredGuardian.class, GrizzlyBears.class, Stun.class})
class ArmoredGuardianTest extends BaseCardTest {

    @Test
    @DisplayName("Target creature you control gains protection from the chosen color")
    void grantsProtectionFromChosenColor() {
        addReadyGuardian(player1);
        Permanent bears = addReadyBears(player1);
        addWhiteProtectionMana();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);
    }

    @Test
    @DisplayName("Protection from the chosen color wears off at end of turn")
    void protectionWearsOffAtEndOfTurn() {
        addReadyGuardian(player1);
        Permanent bears = addReadyBears(player1);
        addWhiteProtectionMana();

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.BLUE);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).doesNotContain(CardColor.BLUE);
    }

    @Test
    @DisplayName("The protection ability cannot target an opponent's creature")
    void protectionAbilityCannotTargetOpponentCreature() {
        addReadyGuardian(player1);
        Permanent enemyBears = addReadyBears(player2);
        addWhiteProtectionMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, enemyBears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The second ability grants this creature shroud until end of turn")
    void grantsShroudUntilEndOfTurn() {
        Permanent guardian = addReadyGuardian(player1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, guardian, Keyword.SHROUD)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, guardian, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Protection can target the Guardian itself and accumulate different colors")
    void selfProtectionAccumulatesDifferentColors() {
        Permanent guardian = addReadyGuardian(player1);
        addWhiteProtectionMana();
        harness.activateAbility(player1, 0, 0, null, guardian.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        addWhiteProtectionMana();
        harness.activateAbility(player1, 0, 0, null, guardian.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        assertThat(PermanentGrants.protectionColorsOf(gd, guardian))
                .contains(CardColor.RED, CardColor.GREEN);
    }

    @Test
    @DisplayName("Protection from blue prevents targeting by the Guardian's ability")
    void protectionFromSourceColorPreventsTargeting() {
        Permanent guardian = addReadyGuardian(player1);
        addWhiteProtectionMana();
        harness.activateAbility(player1, 0, 0, null, guardian.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        addWhiteProtectionMana();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, guardian.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Shroud makes an already pending protection ability fail to resolve")
    void shroudInvalidatesPendingProtectionTarget() {
        Permanent guardian = addReadyGuardian(player1);
        addWhiteProtectionMana();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, guardian.getId());
        harness.activateAbility(player1, 0, 1, null, null);

        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, guardian, Keyword.SHROUD)).isTrue();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.protectionColorsOf(gd, guardian)).isEmpty();
    }

    @Test
    @DisplayName("A Guardian with shroud can still activate its untargeted shroud ability")
    void shroudDoesNotPreventUntargetedActivation() {
        Permanent guardian = addReadyGuardian(player1);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, guardian, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Gaining shroud in response to an opponent's Stun stops the whole spell, so no card is drawn")
    void shroudInResponseCountersOpponentSpell() {
        Permanent guardian = addReadyGuardian(player1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castStun(guardian);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, guardian, Keyword.SHROUD)).isTrue();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Stun");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Protection from red in response to an opponent's Stun stops the whole spell, so no card is drawn")
    void protectionInResponseCountersOpponentSpell() {
        addReadyGuardian(player1);
        Permanent bears = addReadyBears(player1);
        addWhiteProtectionMana();
        castStun(bears);

        harness.activateAbility(player1, 0, 0, null, bears.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Stun");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    private void castStun(Permanent target) {
        harness.setHand(player2, List.of(new Stun()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, target.getId());
    }

    private void addWhiteProtectionMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private Permanent addReadyGuardian(Player player) {
        return addCreatureReady(player, new ArmoredGuardian());
    }

    private Permanent addReadyBears(Player player) {
        return addCreatureReady(player, new GrizzlyBears());
    }
}
