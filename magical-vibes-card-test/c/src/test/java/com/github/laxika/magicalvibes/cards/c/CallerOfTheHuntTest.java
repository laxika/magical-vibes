package com.github.laxika.magicalvibes.cards.c;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.d.DeadlyInsect;
import com.github.laxika.magicalvibes.cards.f.FreshVolunteers;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CallerOfTheHunt.class, DeadlyInsect.class, FreshVolunteers.class, BloodbraidElf.class})
class CallerOfTheHuntTest extends BaseCardTest {

    @Test
    void countsCreaturesOfTheChosenTypeAcrossTheBattlefield() {
        harness.addToBattlefield(player1, new DeadlyInsect());
        harness.addToBattlefield(player2, new DeadlyInsect());
        harness.addToBattlefield(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new CallerOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreatureWithChosenType(player1, 0, CardSubtype.INSECT);
        harness.passBothPriorities();

        Permanent caller = findPermanent(player1, "Caller of the Hunt");
        assertThat(gqs.getEffectivePower(gd, caller)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, caller)).isEqualTo(2);

        harness.addToBattlefield(player2, new DeadlyInsect());
        assertThat(gqs.getEffectivePower(gd, caller)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, caller)).isEqualTo(3);
    }

    @Test
    void countsItselfWhenTheChosenTypeMatches() {
        harness.addToBattlefield(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new CallerOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreatureWithChosenType(player1, 0, CardSubtype.HUMAN);
        harness.passBothPriorities();

        Permanent caller = findPermanent(player1, "Caller of the Hunt");
        assertThat(gqs.getEffectivePower(gd, caller)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, caller)).isEqualTo(2);

        harness.addToBattlefield(player1, new FreshVolunteers());
        assertThat(gqs.getEffectivePower(gd, caller)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, caller)).isEqualTo(3);
    }

    @Test
    void diesWhenNoCreaturesOfTheChosenTypeExist() {
        harness.addToBattlefield(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new CallerOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreatureWithChosenType(player1, 0, CardSubtype.INSECT);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Caller of the Hunt");
        harness.assertInGraveyard(player1, "Caller of the Hunt");
    }

    @Test
    void enteringWithoutBeingCastDoesNotChooseAType() {
        harness.addToBattlefield(player2, new FreshVolunteers());
        harness.enterBattlefieldAndReturn(player1, new CallerOfTheHunt());
        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player1, "Caller of the Hunt");
        harness.assertInGraveyard(player1, "Caller of the Hunt");
    }

    @Test
    void cannotBeCastWithoutChoosingAType() {
        harness.setHand(player1, List.of(new CallerOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotBeCastWithANonCreatureType() {
        harness.setHand(player1, List.of(new CallerOfTheHunt()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castCreatureWithChosenType(player1, 0, CardSubtype.FOREST))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A cascade cast asks the creature type, the most common one offered first")
    void cascadeCastAsksCreatureType() {
        harness.addToBattlefield(player1, new DeadlyInsect());
        harness.addToBattlefield(player2, new DeadlyInsect());
        cascadeInto(new CallerOfTheHunt());

        assertThat(harness.optionLabels(player1).getFirst()).isEqualTo(CardSubtype.INSECT.name());
        harness.handleListChoice(player1, CardSubtype.INSECT.name());
        harness.passBothPriorities();

        Permanent caller = findPermanent(player1, "Caller of the Hunt");
        assertThat(gqs.getEffectivePower(gd, caller)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, caller)).isEqualTo(2);
    }

    private void cascadeInto(com.github.laxika.magicalvibes.model.Card card) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(card));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
    }
}
