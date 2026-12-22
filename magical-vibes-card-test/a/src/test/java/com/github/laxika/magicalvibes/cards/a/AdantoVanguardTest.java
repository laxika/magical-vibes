package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CavalcadeOfCalamity;
import com.github.laxika.magicalvibes.cards.u.UnfriendlyFire;
import com.github.laxika.magicalvibes.cards.w.WalkThePlank;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdantoVanguard.class, CavalcadeOfCalamity.class, WalkThePlank.class, UnfriendlyFire.class})
class AdantoVanguardTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +2/+0 while attacking")
    void getsPlusTwoPlusZeroWhileAttacking() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));

        // 1/1 + 2/0 = 3/1 while attacking
        assertThat(gqs.getEffectivePower(gd, vanguard)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, vanguard)).isEqualTo(1);
    }

    @Test
    @DisplayName("No boost when not attacking")
    void noBoostWhenNotAttacking() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());

        // Not attacking — should remain 1/1
        assertThat(gqs.getEffectivePower(gd, vanguard)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, vanguard)).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying 4 life grants indestructible until end of turn")
    void payLifeGrantsIndestructible() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).contains(Keyword.INDESTRUCTIBLE);
    }

    @Test
    @DisplayName("Cannot activate ability with less than 4 life")
    void cannotActivateWithInsufficientLife() {
        addCreatureReady(player1, new AdantoVanguard());
        harness.setLife(player1, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough life");
    }

    @Test
    @DisplayName("Can activate multiple times to pay more life")
    void canActivateMultipleTimes() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(12);
        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).contains(Keyword.INDESTRUCTIBLE);
    }

    @Test
    @DisplayName("Indestructible wears off at end of turn")
    void indestructibleWearsOffAtEndOfTurn() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).contains(Keyword.INDESTRUCTIBLE);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).doesNotContain(Keyword.INDESTRUCTIBLE);
    }

    @Test
    @DisplayName("Activation at exactly 4 life is accepted but player loses before ability resolves (CR 704.5a)")
    void canActivateAtExactlyFourLife() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.setLife(player1, 4);

        // Activation is accepted (4 >= 4), life cost is paid, but SBAs fire immediately
        // and the player loses at 0 life before the ability resolves (CR 704.3 / 704.5a)
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).doesNotContain(Keyword.INDESTRUCTIBLE);
    }

    @Test
    @DisplayName("Attack bonus applies only to the attacking Vanguard and ends after combat")
    void attackBonusEndsAfterCombatAndDoesNotBoostOtherCreatures() {
        Permanent attacking = addCreatureReady(player1, new AdantoVanguard());
        Permanent idle = addCreatureReady(player1, new AdantoVanguard());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));

        assertThat(gqs.getEffectivePower(gd, attacking)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, idle)).isEqualTo(1);

        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        harness.assertLife(player2, 17);
        assertThat(gqs.getEffectivePower(gd, attacking)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can activate while tapped and summoning sick, protecting only the source")
    void canActivateWhileTappedAndSummoningSickAndOnlyProtectsSource() {
        Permanent vanguard = harness.addToBattlefieldAndReturn(player1, new AdantoVanguard());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AdantoVanguard());
        vanguard.setSummoningSick(true);
        vanguard.tap();

        harness.activateAbility(player1, 0, null, null);

        harness.assertLife(player1, 16);
        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).doesNotContain(Keyword.INDESTRUCTIBLE);
        harness.passBothPriorities();

        assertThat(PermanentGrants.keywordsOf(gd, vanguard)).contains(Keyword.INDESTRUCTIBLE);
        assertThat(PermanentGrants.keywordsOf(gd, other)).doesNotContain(Keyword.INDESTRUCTIBLE);
        assertThat(vanguard.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Survives a destroy effect while indestructible")
    void indestructiblePreventsDestroyEffect() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new WalkThePlank()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, vanguard.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vanguard);
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card instanceof AdantoVanguard);
    }

    @Test
    @DisplayName("Attack triggers that check power see the +2/+0 bonus")
    void attackTriggersSeeBoostedPower() {
        addCreatureReady(player1, new AdantoVanguard());
        harness.addToBattlefield(player1, new CavalcadeOfCalamity());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));

        assertThat(gd.stack).isEmpty();
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Activating in response to lethal damage saves the Vanguard")
    void activatingInResponseToDamageSavesVanguard() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.setHand(player2, List.of(new UnfriendlyFire()));
        harness.addMana(player2, ManaColor.RED, 5);

        harness.castInstant(player2, 0, vanguard.getId());
        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 16);
        assertThat(vanguard.getMarkedDamage()).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vanguard);
    }

    @Test
    @DisplayName("Survives lethal damage while indestructible")
    void indestructiblePreventsLethalDamageDestruction() {
        Permanent vanguard = addCreatureReady(player1, new AdantoVanguard());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new UnfriendlyFire()));
        harness.addMana(player2, ManaColor.RED, 5);

        harness.castAndResolveInstant(player2, 0, vanguard.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vanguard);
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card instanceof AdantoVanguard);
    }
}
