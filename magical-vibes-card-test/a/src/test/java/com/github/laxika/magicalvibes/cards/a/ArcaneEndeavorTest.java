package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.r.RealityShift;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneEndeavor.class, PixieGuide.class, Divination.class, Forest.class, GrizzlyBears.class, Opt.class, RealityShift.class})
class ArcaneEndeavorTest extends BaseCardTest {

    @Test
    @DisplayName("Chosen result draws that many and other result caps instant or sorcery cast")
    void chosenResultDrawsThatManyAndOtherResultCapsInstantOrSorceryCast() {
        ArcaneEndeavor endeavor = new ArcaneEndeavor();
        Opt eligibleSpell = new Opt();
        Divination tooExpensiveSpell = new Divination();
        GrizzlyBears creature = new GrizzlyBears();
        harness.forceDieRolls(2, 1);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(endeavor, eligibleSpell, tooExpensiveSpell, creature));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "2");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(5)
                .contains(eligibleSpell, tooExpensiveSpell, creature);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(eligibleSpell);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(eligibleSpell);
    }

    @Test
    @DisplayName("Choosing the other result draws the other number")
    void choosingTheOtherResultDrawsTheOtherNumber() {
        ArcaneEndeavor endeavor = new ArcaneEndeavor();
        harness.forceDieRolls(3, 6);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.castFromHand(player1, endeavor, "{5}{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "6");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A spell within the chosen result but above the other result isn't offered, nor is a creature spell")
    void spellAboveTheOtherResultIsNotOffered() {
        Divination tooExpensiveSpell = new Divination();
        GrizzlyBears creature = new GrizzlyBears();
        harness.forceDieRolls(2, 4);
        harness.setLibrary(player1, List.of(tooExpensiveSpell, creature, new Forest(), new Forest(), new Forest()));

        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "4");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4).contains(tooExpensiveSpell, creature);
    }

    @Test
    @DisplayName("Equal rolls draw and allow casting without a number choice")
    void equalRollsDrawAndAllowCastingWithoutANumberChoice() {
        Divination drawnSpell = new Divination();
        harness.forceDieRolls(3, 3);
        harness.setLibrary(player1, List.of(drawnSpell, new Forest(), new Forest(), new Forest(), new Forest()));

        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3).contains(drawnSpell);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(drawnSpell);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4).doesNotContain(drawnSpell);
        harness.assertInGraveyard(player1, "Divination");
    }

    @Test
    @DisplayName("May decline casting after drawing")
    void mayDeclineCastingAfterDrawing() {
        Opt drawnSpell = new Opt();
        harness.forceDieRolls(1, 1);
        harness.setLibrary(player1, List.of(drawnSpell, new Forest()));

        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnSpell);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Arcane Endeavor");
    }

    @Test
    @DisplayName("Accepting one spell does not allow casting a second spell")
    void acceptingOneSpellDoesNotAllowCastingASecondSpell() {
        Divination firstSpell = new Divination();
        Opt secondSpell = new Opt();
        harness.forceDieRolls(2, 3);
        harness.setLibrary(player1, List.of(firstSpell, secondSpell, new Forest(), new Forest()));

        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "2");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(firstSpell);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(secondSpell);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3).contains(secondSpell);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Spell with no legal targets remains in hand")
    @CardUsed({ArcaneEndeavor.class, RealityShift.class, Forest.class})
    void spellWithNoLegalTargetsRemainsInHand() {
        RealityShift uncastableSpell = new RealityShift();
        harness.forceDieRolls(1, 2);
        harness.setLibrary(player1, List.of(uncastableSpell, new Forest()));

        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1");
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(uncastableSpell);
        assertThat(gd.stack).isEmpty();
        harness.assertNotInGraveyard(player1, "Reality Shift");
    }

    @Test
    @DisplayName("Pixie Guide adds one die to the two-die roll and the lowest of the three is ignored")
    void pixieGuideAddsOneDieToTheWholeRoll() {
        harness.addToBattlefield(player1, new PixieGuide());
        harness.forceDieRolls(3, 1, 6);
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));
        harness.castFromHand(player1, new ArcaneEndeavor(), "{5}{U}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("3", "6");
        harness.handleListChoice(player1, "6");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
    }
}
