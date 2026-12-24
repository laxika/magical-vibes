package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.Aeolipile;
import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.i.IcatianInfantry;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalmOfRestoration.class, Aeolipile.class, IcatianInfantry.class})
class BalmOfRestorationTest extends BaseCardTest {

    @Test
    @DisplayName("The life gain mode gains 2 life and sacrifices Balm of Restoration")
    void lifeGainModeGainsTwoLifeAndSacrificesBalm() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, 0, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
        harness.assertInGraveyard(player1, "Balm of Restoration");
    }

    @Test
    @DisplayName("The prevention mode can target a player and shields them from 2 damage")
    void preventionModeTargetsAPlayerAndCreatesATwoDamageShield() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        assertThat(Prevention.nextToPlayers(gd).get(player2.getId())).isEqualTo(2);
        harness.assertInGraveyard(player1, "Balm of Restoration");
    }

    @Test
    @DisplayName("The prevention mode can't be activated without a target")
    void preventionModeRequiresATarget() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("requires a target");
    }

    @Test
    @DisplayName("The prevention mode prevents only the next 2 damage dealt to the target player")
    void preventionModePreventsOnlyTheNextTwoDamageToTarget() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player1, new Aeolipile());
        harness.addToBattlefield(player1, new Aeolipile());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 20);

        harness.activateAbility(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The prevention mode prevents damage to a target creature")
    void preventionModeWorksForTargetCreature() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player1, new Aeolipile());
        harness.addToBattlefield(player2, new IcatianInfantry());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        var target = findPermanent(player2, "Icatian Infantry");
        harness.activateAbility(player1, 0, 1, target.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @CardUsed(GarrukWildspeaker.class)
    @DisplayName("The prevention mode prevents damage to a target planeswalker")
    void preventionModeWorksForTargetPlaneswalker() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player1, new Aeolipile());
        var target = harness.addToBattlefieldAndReturn(player2, new GarrukWildspeaker());
        target.setCounterCount(CounterType.LOYALTY, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, target.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(Prevention.next(gd, target.getId())).isZero();
    }

    @Test
    @DisplayName("The prevention mode doesn't protect players or creatures other than its target")
    void preventionModeProtectsOnlyItsTarget() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player1, new Aeolipile());
        var creature = harness.addToBattlefieldAndReturn(player2, new IcatianInfantry());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, 1, creature.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(Prevention.next(gd, creature.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Damage dealt in response isn't prevented, and the ability does nothing once its target is gone")
    void damageInResponseIsNotPrevented() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player1, new Aeolipile());
        var creature = harness.addToBattlefieldAndReturn(player2, new IcatianInfantry());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, creature.getId());
        harness.activateAbility(player1, 0, 0, creature.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Icatian Infantry");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(Prevention.next(gd, creature.getId())).isZero();
    }

    @Test
    @DisplayName("Can't be activated while Balm of Restoration is tapped")
    void cannotActivateWhenAlreadyTapped() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        findPermanent(player1, "Balm of Restoration").tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Balm of Restoration is sacrificed as a cost, before the life gain resolves")
    void sacrificeIsPaidBeforeLifeGainResolves() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, 0, null);

        harness.assertNotOnBattlefield(player1, "Balm of Restoration");
        harness.assertInGraveyard(player1, "Balm of Restoration");
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Can't be activated without mana, and no cost is paid")
    void cannotActivateWithoutMana() {
        var balm = harness.addToBattlefieldAndReturn(player1, new BalmOfRestoration());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Balm of Restoration");
        assertThat(balm.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The prevention mode can't target a noncreature artifact")
    void preventionModeCannotTargetANoncreatureArtifact() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        var artifact = harness.addToBattlefieldAndReturn(player2, new Aeolipile());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Balm of Restoration");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Unused prevention expires at end of turn")
    void unusedPreventionExpiresAtEndOfTurn() {
        harness.addToBattlefield(player1, new BalmOfRestoration());
        harness.addToBattlefield(player2, new Aeolipile());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, 1, player2.getId());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }
}
