package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.g.GoblinPiledriver;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Standardize;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AirdropCondor.class, GoblinPiledriver.class, GlorySeeker.class, Island.class, Shock.class,
        Standardize.class})
class AirdropCondorTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices a Goblin and deals damage equal to its power to a player")
    void sacrificesGoblinAndDealsItsPowerToPlayer() {
        Permanent condor = addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player1, new GoblinPiledriver());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(condor).doesNotContain(goblin);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(goblin.getCard());
    }

    @Test
    @DisplayName("Uses the Goblin's effective power when it is sacrificed")
    void usesEffectiveSacrificedPower() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player1, new GoblinPiledriver());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Can deal the sacrificed Goblin's power to a creature")
    void dealsDamageToCreature() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player1, new GoblinPiledriver());
        goblin.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("Cannot sacrifice a non-Goblin creature")
    void cannotSacrificeNonGoblinCreature() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent nonGoblin = addCreatureReady(player1, new GlorySeeker());
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(nonGoblin);
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        addCreatureReady(player1, new AirdropCondor());
        addCreatureReady(player1, new GoblinPiledriver());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can activate while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent condor = harness.addToBattlefieldAndReturn(player1, new AirdropCondor());
        condor.setSummoningSick(true);
        condor.tap();
        addCreatureReady(player1, new GoblinPiledriver());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertOnBattlefield(player1, "Airdrop Condor");
    }

    @Test
    @DisplayName("Uses the chosen Goblin's power when several Goblins can be sacrificed")
    void usesChosenGoblinsPower() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent remaining = addCreatureReady(player1, new GoblinPiledriver());
        Permanent sacrificed = addCreatureReady(player1, new GoblinPiledriver());
        sacrificed.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.handlePermanentChosen(player1, sacrificed.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(remaining).doesNotContain(sacrificed);
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("The targeted Goblin can be sacrificed as the cost, leaving an illegal target")
    void canSacrificeTargetedGoblin() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player1, new GoblinPiledriver());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, goblin.getId());
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Airdrop Condor");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still deals damage when the Condor is destroyed in response")
    void dealsDamageAfterCondorLeavesBattlefield() {
        Permanent condor = addCreatureReady(player1, new AirdropCondor());
        addCreatureReady(player1, new GoblinPiledriver());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, condor.getId());
        harness.assertInGraveyard(player1, "Airdrop Condor");
        harness.assertLife(player2, 20);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The Condor can be sacrificed to its own ability while it is a Goblin")
    void canSacrificeItselfWhileGoblin() {
        addCreatureReady(player1, new AirdropCondor());
        harness.castFromHand(player1, new Standardize(), "{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.assertInGraveyard(player1, "Airdrop Condor");
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Sacrificing a Goblin with power 0 deals no damage")
    void zeroPowerGoblinDealsNoDamage() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player1, new GoblinPiledriver());
        goblin.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.assertInGraveyard(player1, "Goblin Piledriver");
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot sacrifice a Goblin an opponent controls")
    void cannotSacrificeOpponentsGoblin() {
        addCreatureReady(player1, new AirdropCondor());
        Permanent goblin = addCreatureReady(player2, new GoblinPiledriver());
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(goblin);
    }
}
