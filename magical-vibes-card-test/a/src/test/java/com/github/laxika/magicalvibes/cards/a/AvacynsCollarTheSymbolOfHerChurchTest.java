package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BottleGnomes;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HinterlandHermit;
import com.github.laxika.magicalvibes.cards.h.HinterlandScourge;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.t.TavernRuffian;
import com.github.laxika.magicalvibes.cards.t.TavernSmasher;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvacynsCollarTheSymbolOfHerChurch.class, BottleGnomes.class,
        GrizzlyBears.class, HinterlandHermit.class, HinterlandScourge.class, LlanowarElves.class,
        TavernRuffian.class, TavernSmasher.class})
class AvacynsCollarTheSymbolOfHerChurchTest extends BaseCardTest {

    @Test
    @DisplayName("Shackle attaches the Collar to a creature an opponent controls")
    void shackleAttachesToAnOpponentCreature() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent collar = harness.addToBattlefieldAndReturn(player1,
                new AvacynsCollarTheSymbolOfHerChurch());
        addShackleMana();

        harness.activateAbility(player1, indexOf(player1, collar), null, creature.getId());
        harness.passBothPriorities();

        assertThat(collar.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("Shackle can't target your own creature or be activated at instant speed")
    void shackleRejectsYourOwnCreatureAndInstantSpeedActivation() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent collar = harness.addToBattlefieldAndReturn(player1,
                new AvacynsCollarTheSymbolOfHerChurch());
        addShackleMana();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(player1, collar), null, ownCreature.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(player1, collar), null, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The equipped creature can't attack, block or activate its abilities")
    void shackledCreatureCannotAttackBlockOrActivateAbilities() {
        Permanent creature = addCreatureReady(player2, new BottleGnomes());
        Permanent collar = attachCollar(creature);

        assertThatThrownBy(() -> declareAttackers(player2, List.of(indexOf(player2, creature))))
                .isInstanceOf(IllegalStateException.class);

        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(indexOf(player2, creature), indexOf(player1, attacker)))))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> harness.activateAbility(
                player2, indexOf(player2, creature), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");

        assertThat(collar.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("The equipped creature doesn't transform when its own transform ability resolves")
    void shackledCreatureCannotTransform() {
        Permanent creature = addCreatureReady(player2, new HinterlandHermit());
        attachCollar(creature);
        LastTurnFixtures.noSpellsCast(gd);

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(creature.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("The equipped creature can't activate a mana ability")
    void shackledCreatureCannotActivateManaAbility() {
        Permanent elves = addCreatureReady(player2, new LlanowarElves());
        attachCollar(elves);

        assertThatThrownBy(() -> harness.tapPermanent(player2, indexOf(player2, elves)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");

        assertThat(elves.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Shackle can't target a noncreature permanent an opponent controls")
    void shackleRejectsNoncreaturePermanent() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2,
                new AvacynsCollarTheSymbolOfHerChurch());
        Permanent collar = harness.addToBattlefieldAndReturn(player1,
                new AvacynsCollarTheSymbolOfHerChurch());
        addShackleMana();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(player1, collar), null, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(collar.isAttached()).isFalse();
    }

    @Test
    @DisplayName("An equipped daybound creature doesn't transform as it becomes night")
    void shackledDayboundCreatureStaysOnFrontFaceAtNight() {
        gd.dayNight = DayNight.DAY;
        Permanent werewolf = harness.enterBattlefieldAndReturn(player2, new TavernRuffian());
        attachCollar(werewolf);
        LastTurnFixtures.noSpellsCast(gd);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(werewolf.isTransformed()).isFalse();
        assertThat(werewolf.getCard()).isInstanceOf(TavernRuffian.class);
    }

    @Test
    @DisplayName("An equipped nightbound creature doesn't transform as it becomes day")
    void shackledNightboundCreatureStaysOnBackFaceAtDay() {
        gd.dayNight = DayNight.NIGHT;
        Permanent werewolf = harness.enterBattlefieldAndReturn(player2, new TavernRuffian());
        assertThat(werewolf.isTransformed()).isTrue();
        attachCollar(werewolf);
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(werewolf.isTransformed()).isTrue();
        assertThat(werewolf.getCard()).isInstanceOf(TavernSmasher.class);
    }

    @Test
    @DisplayName("Moving the Collar frees the creature it was attached to")
    void movingCollarReleasesThePreviouslyShackledCreature() {
        Permanent first = addCreatureReady(player2, new BottleGnomes());
        Permanent second = addCreatureReady(player2, new BottleGnomes());
        Permanent collar = attachCollar(first);
        addShackleMana();

        harness.activateAbility(player1, indexOf(player1, collar), null, second.getId());
        harness.passBothPriorities();

        assertThat(collar.getAttachedTo()).isEqualTo(second.getId());
        assertThatThrownBy(() -> harness.activateAbility(
                player2, indexOf(player2, second), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");

        harness.activateAbility(player2, indexOf(player2, first), null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(first);
        harness.assertLife(player2, 23);
    }

    @Test
    @DisplayName("The Collar stays on its creature when the new shackle target leaves before resolution")
    void targetLeavingBeforeResolutionPreservesThePreviousAttachment() {
        Permanent first = addCreatureReady(player2, new GrizzlyBears());
        Permanent second = addCreatureReady(player2, new BottleGnomes());
        Permanent collar = attachCollar(first);
        addShackleMana();

        harness.activateAbility(player1, indexOf(player1, collar), null, second.getId());
        harness.activateAbility(player2, indexOf(player2, second), null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(second);
        assertThat(collar.getAttachedTo()).isEqualTo(first.getId());
        assertThatThrownBy(() -> declareAttackers(player2, List.of(indexOf(player2, first))))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent attachCollar(Permanent creature) {
        Permanent collar = harness.addToBattlefieldAndReturn(player1,
                new AvacynsCollarTheSymbolOfHerChurch());
        collar.setAttachedTo(creature.getId());
        return collar;
    }

    private void addShackleMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }
}
