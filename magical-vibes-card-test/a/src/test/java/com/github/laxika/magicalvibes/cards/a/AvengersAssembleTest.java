package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HydraulicHelper;
import com.github.laxika.magicalvibes.cards.i.IronheartCleverChampion;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvengersAssemble.class, AgentMariaHill.class, GrizzlyBears.class,
        HydraulicHelper.class, IronheartCleverChampion.class, MaskwoodNexus.class,
        Opalescence.class})
class AvengersAssembleTest extends BaseCardTest {

    @Test
    @DisplayName("Gives +2/+2 to Heroes you control but not to other creatures or opposing Heroes")
    void boostsHeroesYouControlButNotOtherCreatures() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        Permanent ownHero = addCreatureReady(player1, new AgentMariaHill());
        Permanent ownNonHero = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentHero = addCreatureReady(player2, new AgentMariaHill());

        assertThat(gqs.getEffectivePower(gd, ownHero)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, ownHero)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, ownNonHero)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownNonHero)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opponentHero)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opponentHero)).isEqualTo(1);
    }

    @Test
    @DisplayName("Draws at an opponent's end step when a Hero entered under your control this turn")
    void drawsAtEndStepWhenHeroEntersUnderYourControl() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.enterBattlefieldAndReturn(player1, new AgentMariaHill());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Draws at the end step when you attacked with a Hero this turn")
    void drawsAtEndStepWhenYouAttackWithAHero() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        addCreatureReady(player1, new AgentMariaHill());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(1));
        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Does not draw when no Hero attacked or entered this turn")
    void doesNotDrawWhenNeitherConditionWasMet() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Draws only one card when a Hero both attacked and entered this turn")
    void drawsOnlyOneCardWhenBothConditionsAreMet() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        addCreatureReady(player1, new AgentMariaHill());
        harness.enterBattlefieldAndReturn(player1, new IronheartCleverChampion());
        harness.setLibrary(player1, List.of(new AvengersAssemble(), new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(1));
        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Does not draw when a Hero entered only under an opponent's control")
    void doesNotDrawForAnOpponentsHeroEntering() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.enterBattlefieldAndReturn(player2, new AgentMariaHill());
        harness.setLibrary(player1, List.of(new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Does not draw when only a non-Hero entered under your control")
    void doesNotDrawForANonHeroEntering() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.enterBattlefieldAndReturn(player1, new HydraulicHelper());
        harness.setLibrary(player1, List.of(new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Does not draw when only an opponent attacked with a Hero")
    void doesNotDrawWhenOnlyAnOpponentAttackedWithAHero() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        addCreatureReady(player2, new AgentMariaHill());
        harness.setLibrary(player1, List.of(new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player2, List.of(0));
        resolveEndStep(player2);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Draws for a Hero that entered this turn before the enchantment did")
    void drawsForAHeroThatEnteredBeforeTheEnchantment() {
        harness.enterBattlefieldAndReturn(player1, new AgentMariaHill());
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.setLibrary(player1, List.of(new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Can be cast during an opponent's turn and boosts Heroes as soon as it resolves")
    void canBeCastDuringAnOpponentsTurnAndBoostsHeroesImmediately() {
        Permanent hero = addCreatureReady(player1, new AgentMariaHill());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player1, new AvengersAssemble(), "{4}{W}");
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, hero)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, hero)).isEqualTo(3);
    }

    @Test
    @DisplayName("Draws when a creature entered while Maskwood Nexus made it a Hero")
    void drawsWhenANonHeroEntersAsAHeroDueToMaskwoodNexus() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        harness.enterBattlefieldAndReturn(player1, new HydraulicHelper());
        harness.setLibrary(player1, List.of(new AvengersAssemble()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Draws when the enchantment itself entered as a Hero this turn")
    void drawsWhenItEnteredAsAHeroItself() {
        harness.addToBattlefield(player1, new Opalescence());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        Permanent assemble = harness.enterBattlefieldAndReturn(player1, new AvengersAssemble());
        assertThat(gqs.isCreature(gd, assemble)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, assemble, CardSubtype.HERO)).isTrue();
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Gives itself +2/+2 while it is a Hero creature")
    void boostsItselfWhileItIsAHero() {
        Permanent assemble = harness.addToBattlefieldAndReturn(player1, new AvengersAssemble());
        harness.addToBattlefield(player1, new Opalescence());
        harness.addToBattlefield(player1, new MaskwoodNexus());

        assertThat(gqs.getEffectivePower(gd, assemble)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, assemble)).isEqualTo(7);
    }

    @Test
    @DisplayName("Draws when the Hero that entered this turn has left the battlefield")
    void drawsAfterTheEnteredHeroLeft() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        Permanent hero = harness.enterBattlefieldAndReturn(player1, new AgentMariaHill());
        gd.playerBattlefields.get(player1.getId()).remove(hero);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Draws when the Hero that attacked this turn has left the battlefield")
    void drawsAfterTheAttackingHeroLeft() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        Permanent hero = addCreatureReady(player1, new AgentMariaHill());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(1));
        gd.playerBattlefields.get(player1.getId()).remove(hero);
        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Does not draw when you attacked only with a non-Hero")
    void doesNotDrawWhenOnlyANonHeroAttacked() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(1));
        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Draws when a creature attacked while Maskwood Nexus made it a Hero")
    void drawsWhenAttackerWasAHeroDueToMaskwoodNexus() {
        harness.addToBattlefield(player1, new AvengersAssemble());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player1, List.of(2));
        resolveEndStep(player1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    private void resolveEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
