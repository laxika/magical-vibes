package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.i.ImplementOfImprovement;
import com.github.laxika.magicalvibes.cards.p.PrizefighterConstruct;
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

@CardUsed({AlleyEvasion.class, ImplementOfImprovement.class, PrizefighterConstruct.class})
class AlleyEvasionTest extends BaseCardTest {

    @Test
    @DisplayName("The boost mode gives a creature you control +1/+2 until end of turn")
    void boostsTargetCreatureYouControl() {
        Permanent construct = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 0, construct.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, construct)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, construct)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, construct)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, construct)).isZero();
    }

    @Test
    @DisplayName("The return mode returns a creature you control to its owner's hand")
    void returnsTargetCreatureYouControlToItsOwnersHand() {
        Permanent construct = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 1, construct.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Prizefighter Construct");
        harness.assertInHand(player1, "Prizefighter Construct");
    }

    @Test
    @DisplayName("The boost mode affects only the target and leaves it on the battlefield")
    void boostModeAffectsOnlyTheTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target, other);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isZero();
    }

    @Test
    @DisplayName("The return mode returns only the target and doesn't boost your other creature")
    void returnModeAffectsOnlyTheTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(other).doesNotContain(target);
        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isZero();
        harness.assertInHand(player1, "Prizefighter Construct");
    }

    @Test
    @DisplayName("The boost mode can't target a noncreature permanent you control")
    void boostModeCannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new PrizefighterConstruct());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ImplementOfImprovement());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The return mode can't target a noncreature permanent you control")
    void returnModeCannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new PrizefighterConstruct());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ImplementOfImprovement());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The boost mode can't target a creature an opponent controls")
    void boostModeCannotTargetCreatureOpponentControls() {
        harness.addToBattlefield(player2, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 0,
                harness.getPermanentId(player2, "Prizefighter Construct")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The return mode can't target a creature an opponent controls")
    void returnModeCannotTargetCreatureOpponentControls() {
        harness.addToBattlefield(player2, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1,
                harness.getPermanentId(player2, "Prizefighter Construct")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature you control but don't own returns to its owner's hand, not yours")
    void returnsBorrowedCreatureToOwnerRatherThanController() {
        PrizefighterConstruct card = new PrizefighterConstruct();
        card.setOwnerId(player2.getId());
        Permanent construct = harness.addToBattlefieldAndReturn(player1, card);
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, 1, construct.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Prizefighter Construct");
        harness.assertInHand(player2, "Prizefighter Construct");
        harness.assertNotInHand(player1, "Prizefighter Construct");
    }

    @Test
    @DisplayName("The boost mode does nothing if an opponent gains control of the target before it resolves")
    void boostDoesNotResolveAfterTargetChangesController() {
        Permanent construct = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 0, construct.getId());

        gd.playerBattlefields.get(player1.getId()).remove(construct);
        gd.playerBattlefields.get(player2.getId()).add(construct);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, construct)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, construct)).isZero();
        harness.assertOnBattlefield(player2, "Prizefighter Construct");
        harness.assertInGraveyard(player1, "Alley Evasion");
    }

    @Test
    @DisplayName("The return mode does nothing if an opponent gains control of the target before it resolves")
    void returnDoesNotResolveAfterTargetChangesController() {
        Permanent construct = harness.addToBattlefieldAndReturn(player1, new PrizefighterConstruct());
        harness.setHand(player1, List.of(new AlleyEvasion()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 1, construct.getId());

        gd.playerBattlefields.get(player1.getId()).remove(construct);
        gd.playerBattlefields.get(player2.getId()).add(construct);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Prizefighter Construct");
        harness.assertNotInHand(player1, "Prizefighter Construct");
        harness.assertNotInHand(player2, "Prizefighter Construct");
        harness.assertInGraveyard(player1, "Alley Evasion");
    }
}
