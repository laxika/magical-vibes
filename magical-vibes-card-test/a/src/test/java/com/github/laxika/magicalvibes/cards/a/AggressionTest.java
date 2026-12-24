package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.d.DeathWard;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredPlains;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Aggression.class, BalduvianBears.class, DeathWard.class, GlacialWall.class, RayOfCommand.class,
        SnowCoveredPlains.class})
class AggressionTest extends BaseCardTest {

    private Permanent attach(Player auraController, Permanent host) {
        Permanent aura = new Permanent(new Aggression());
        aura.setAttachedTo(host.getId());
        gd.playerBattlefields.get(auraController.getId()).add(aura);
        return aura;
    }

    private Permanent addCreature(Player owner) {
        return addCreatureReady(owner, new BalduvianBears());
    }

    private void runEndStep(Player player) {
        harness.forceActivePlayer(player);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Enchanted creature has first strike and trample")
    void grantsFirstStrikeAndTrample() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Enchanted creature is destroyed at its controller's end step if it didn't attack")
    void destroysNonAttacker() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);

        runEndStep(player1);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Enchanted creature survives if it attacked this turn")
    void sparesAttacker() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(bears)));
        resolveCombat();

        runEndStep(player1);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
    }

    @Test
    @DisplayName("Moving Aggression after its trigger does not change the creature it destroys")
    void triggerKeepsOriginalEnchantedCreatureWhenAuraMoves() {
        Permanent originalCreature = addCreature(player1);
        Permanent newCreature = addCreature(player1);
        CombatHistoryFixtures.creatureAttacked(gd, newCreature);
        Permanent aura = attach(player1, originalCreature);

        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        aura.setAttachedTo(newCreature.getId());

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(originalCreature);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(newCreature);
    }

    @Test
    @DisplayName("Trigger only fires on the enchanted creature's controller's end step")
    void doesNotFireOnOtherPlayersEndStep() {
        Permanent bears = addCreature(player2);
        attach(player1, bears);

        runEndStep(player1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);

        runEndStep(player2);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("A creature that attacked before Aggression was attached survives")
    void sparesCreatureThatAttackedBeforeAttachment() {
        Permanent bears = addCreature(player1);
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(bears)));
        resolveCombat();
        attach(player1, bears);

        runEndStep(player1);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
    }

    @Test
    @DisplayName("Summoning sickness does not prevent Aggression from destroying a nonattacker")
    void destroysSummoningSickCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        attach(player1, bears);

        runEndStep(player1);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Aggression's controller controls its trigger on an opponent's creature")
    void auraControllerControlsEndStepTrigger() {
        Permanent bears = addCreature(player2);
        attach(player1, bears);
        harness.forceActivePlayer(player2);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Removing Aggression after it triggers does not save the creature")
    void triggerResolvesAfterAuraLeaves() {
        Permanent bears = addCreature(player1);
        Permanent aura = attach(player1, bears);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        gd.playerBattlefields.get(player1.getId()).remove(aura);
        gd.playerGraveyards.get(player1.getId()).add(aura.getCard());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Regenerating the creature in response replaces Aggression's destruction")
    void regenerationReplacesDestruction() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new DeathWard()));
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(bears.getId())).isZero();
    }

    @Test
    @DisplayName("The creature is still destroyed if another player gains control of it after the ability triggers")
    void destroysCreatureThatChangedControllerInResponse() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("Cannot enchant a Wall")
    void cannotEnchantWall() {
        Permanent wall = harness.addToBattlefieldAndReturn(player1, new GlacialWall());
        harness.setHand(player1, List.of(new Aggression()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, wall.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot enchant a noncreature permanent")
    void cannotEnchantNonCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new SnowCoveredPlains());
        harness.setHand(player1, List.of(new Aggression()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can enchant a non-Wall creature")
    void enchantsNonWallCreature() {
        Permanent bears = addCreature(player1);
        harness.setHand(player1, List.of(new Aggression()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        Permanent aura = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof Aggression)
                .findFirst()
                .orElseThrow();
        assertThat(aura.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("The ability goes on the stack for a creature that attacked and does nothing as it resolves")
    void triggersForAnAttackerAndDoesNothing() {
        Permanent bears = addCreature(player1);
        attach(player1, bears);
        CombatHistoryFixtures.creatureAttacked(gd, bears);

        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).anySatisfy(entry -> assertThat(entry.getCard().getName()).isEqualTo("Aggression"));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
    }
}
