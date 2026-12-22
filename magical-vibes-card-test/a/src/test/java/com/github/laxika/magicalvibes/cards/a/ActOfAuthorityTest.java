package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeliodGodOfTheSun;
import com.github.laxika.magicalvibes.cards.n.NinthBridgePatrol;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ActOfAuthority.class, GrizzlyBears.class, Ornithopter.class, AuraOfSilence.class,
        HeliodGodOfTheSun.class, NinthBridgePatrol.class})
class ActOfAuthorityTest extends BaseCardTest {

    @Test
    @DisplayName("On entering, may exile a target artifact")
    void etbMayExileArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        castActOfAuthority();
        chooseTargetAndResolve(artifact.getId(), true);

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getName)
                .contains("Ornithopter");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof ActOfAuthority);
    }

    @Test
    @DisplayName("Declining the entering ability leaves the target and enchantment in play")
    void decliningEtbLeavesTarget() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        castActOfAuthority();
        chooseTargetAndResolve(artifact.getId(), false);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("At upkeep, exiling a permanent gives its controller control of Act of Authority")
    void upkeepExileHandsOverControl() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new AuraOfSilence());

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, enchantment.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getName)
                .contains("Aura of Silence");
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(permanent -> permanent.getId().equals(act.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(permanent -> permanent.getId().equals(act.getId()));
    }

    @Test
    @DisplayName("Only artifacts and enchantments are legal targets")
    void rejectsCreatureTarget() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castActOfAuthority();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .doesNotContain(creature.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Declining the upkeep ability neither exiles nor transfers control")
    void decliningUpkeepLeavesBothPermanents() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        advanceToUpkeep(player1);
        chooseTargetAndResolve(artifact.getId(), false);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(act);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The entering ability can exile Act of Authority itself")
    void etbCanExileItself() {
        castActOfAuthority();
        java.util.UUID actId = harness.getPermanentId(player1, "Act of Authority");

        chooseTargetAndResolve(actId, true);

        harness.assertNotOnBattlefield(player1, "Act of Authority");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName).contains("Act of Authority");
    }

    @Test
    @DisplayName("The upkeep ability can exile Act of Authority itself")
    void upkeepCanExileItself() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());

        advanceToUpkeep(player1);
        chooseTargetAndResolve(act.getId(), true);

        harness.assertNotOnBattlefield(player1, "Act of Authority");
        harness.assertNotOnBattlefield(player2, "Act of Authority");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName).contains("Act of Authority");
    }

    @Test
    @DisplayName("An upkeep target sacrificed in response does not transfer control")
    void missingUpkeepTargetDoesNotTransferControl() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new AuraOfSilence());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());

        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, enchantment.getId());
        harness.activateAbility(player2, 0, null, artifact.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Aura of Silence");
        harness.assertInGraveyard(player1, "Ornithopter");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(act);
        harness.assertNotOnBattlefield(player2, "Act of Authority");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exiling your own artifact at upkeep keeps Act of Authority under your control")
    void upkeepExilingOwnArtifactKeepsControl() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());

        advanceToUpkeep(player1);
        chooseTargetAndResolve(artifact.getId(), true);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName).contains("Ornithopter");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(act);
        harness.assertNotOnBattlefield(player2, "Act of Authority");
    }

    @Test
    @DisplayName("The new controller can use the upkeep ability on their own upkeep to hand Act of Authority back")
    void newControllerCanHandItBack() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player2, new AuraOfSilence());

        advanceToUpkeep(player1);
        chooseTargetAndResolve(enchantment.getId(), true);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(act);

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, ownArtifact.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(act);
        harness.assertNotOnBattlefield(player2, "Act of Authority");
    }

    @Test
    @CardUsed({ActOfAuthority.class, AuraOfSilence.class, HeliodGodOfTheSun.class, NinthBridgePatrol.class})
    @DisplayName("The upkeep target is exiled before control changes, so Act of Authority's devotion doesn't make Heliod leave as a creature")
    void upkeepExilePrecedesControlChange() {
        Permanent act = harness.addToBattlefieldAndReturn(player1, new ActOfAuthority());
        // Devotion to white: Heliod 1 + Patrol 1 + Aura of Silence 2 = 4. Act of Authority would make it 6.
        Permanent heliod = harness.addToBattlefieldAndReturn(player2, new HeliodGodOfTheSun());
        Permanent patrol = harness.addToBattlefieldAndReturn(player2, new NinthBridgePatrol());
        harness.addToBattlefield(player2, new AuraOfSilence());

        advanceToUpkeep(player1);
        chooseTargetAndResolve(heliod.getId(), true);

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getName).contains("Heliod, God of the Sun");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(act);
        assertThat(gd.stack).isEmpty();
        assertThat(patrol.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void castActOfAuthority() {
        harness.castFromHand(player1, new ActOfAuthority(), "{1}{W}{W}");
        harness.passBothPriorities();
    }

    private void chooseTargetAndResolve(java.util.UUID targetId, boolean accept) {
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, accept);
    }
}
