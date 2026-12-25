package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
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

@CardUsed({StarAthlete.class, GrizzlyBears.class})
class StarAthleteTest extends BaseCardTest {

    @Test
    @DisplayName("The target's controller may sacrifice it instead of being dealt damage")
    void controllerMaySacrificeTheTarget() {
        addCreatureReady(player1, new StarAthlete());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Deals 5 damage to the target's controller when they keep it")
    void controllerMayDeclineAndTakeDamage() {
        addCreatureReady(player1, new StarAthlete());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Nothing happens when the target left before the ability resolves")
    void nothingHappensWhenTheTargetLeft() {
        addCreatureReady(player1, new StarAthlete());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, target);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        // Only Star Athlete's 3 combat damage: the ability deals none.
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Blitz grants haste, draws on death and sacrifices it at the next end step")
    void blitzGrantsHasteDrawsOnDeathAndSacrificesAtTheNextEndStep() {
        harness.setHand(player1, List.of(new StarAthlete()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        Permanent starAthlete = findPermanent(player1, "Star Athlete");
        assertThat(gqs.hasKeyword(gd, starAthlete, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Star Athlete");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Blitz grants haste as soon as the spell resolves")
    @CardUsed(StarAthlete.class)
    void blitzHasHasteImmediatelyWhenTheSpellResolves() {
        harness.setHand(player1, List.of(new StarAthlete()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        Permanent athlete = findPermanent(player1, "Star Athlete");
        assertThat(gqs.hasKeyword(gd, athlete, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A normal cast neither grants haste nor schedules the sacrifice")
    @CardUsed(StarAthlete.class)
    void normalCastingDoesNotGrantHasteOrScheduleSacrifice() {
        harness.setHand(player1, List.of(new StarAthlete()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent athlete = findPermanent(player1, "Star Athlete");
        assertThat(gqs.hasKeyword(gd, athlete, Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Star Athlete");
        harness.assertNotInGraveyard(player1, "Star Athlete");
    }

    @Test
    @DisplayName("Can target your own permanent, and you take the damage when you keep it")
    @CardUsed(StarAthlete.class)
    void canTargetYourOwnNonlandPermanentAndDeclineSacrifice() {
        addCreatureReady(player1, new StarAthlete());
        Permanent target = addCreatureReady(player1, new StarAthlete());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 15);
        assertThat(findPermanents(player1, "Star Athlete")).hasSize(2);
    }

    @Test
    @DisplayName("A blitzed Star Athlete sacrificed to its own ability draws a card")
    @CardUsed(StarAthlete.class)
    void blitzDrawsWhenSacrificedBeforeTheEndStep() {
        harness.setHand(player1, List.of(new StarAthlete()));
        harness.setLibrary(player1, List.of(new StarAthlete()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        resolveAllTriggers();

        Permanent athlete = findPermanent(player1, "Star Athlete");
        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(athlete.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Star Athlete");
        harness.assertInHand(player1, "Star Athlete");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A normally cast Star Athlete draws nothing when it dies")
    @CardUsed(StarAthlete.class)
    void normallyCastCreatureDoesNotDrawWhenItDies() {
        harness.setHand(player1, List.of(new StarAthlete()));
        harness.setLibrary(player1, List.of(new StarAthlete()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent athlete = findPermanent(player1, "Star Athlete");
        athlete.setSummoningSick(false);
        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(athlete.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Star Athlete");
        harness.assertNotInHand(player1, "Star Athlete");
        harness.assertLife(player1, 20);
    }
}
