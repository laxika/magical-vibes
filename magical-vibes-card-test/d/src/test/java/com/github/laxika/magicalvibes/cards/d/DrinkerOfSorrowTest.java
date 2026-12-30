package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.e.EnormousBaloth;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DrinkerOfSorrow.class, DefiantElf.class, EnormousBaloth.class, Forest.class, FugitiveWizard.class})
class DrinkerOfSorrowTest extends BaseCardTest {

    @Test
    void combatDamageToPlayerMakesItsControllerSacrificeAPermanent() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());
        drinker.setAttacking(true);
        Permanent sacrifice = addCreatureReady(player1, new Forest());

        resolveCombat();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(PermanentChoiceContext.RecordChosenPermanents.class);

        harness.handlePermanentChosen(player1, sacrifice.getId());

        harness.assertOnBattlefield(player1, "Drinker of Sorrow");
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    void combatDamageToCreatureMakesItsControllerSacrificeAPermanent() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());
        drinker.setAttacking(true);
        Permanent sacrifice = addCreatureReady(player1, new DefiantElf());

        Permanent blocker = addCreatureReady(player2, new FugitiveWizard());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(PermanentChoiceContext.RecordChosenPermanents.class);

        harness.handlePermanentChosen(player1, sacrifice.getId());

        harness.assertOnBattlefield(player1, "Drinker of Sorrow");
        harness.assertNotOnBattlefield(player1, "Defiant Elf");
        harness.assertInGraveyard(player2, "Fugitive Wizard");
    }

    @Test
    void combatDamageTriggerStillResolvesIfDrinkerDiesInCombat() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());
        drinker.setAttacking(true);
        Permanent sacrifice = addCreatureReady(player1, new DefiantElf());
        addCreatureReady(player1, new FugitiveWizard());

        Permanent blocker = addCreatureReady(player2, new EnormousBaloth());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(PermanentChoiceContext.RecordChosenPermanents.class);

        harness.handlePermanentChosen(player1, sacrifice.getId());

        harness.assertInGraveyard(player1, "Drinker of Sorrow");
        harness.assertInGraveyard(player1, "Defiant Elf");
        harness.assertOnBattlefield(player1, "Fugitive Wizard");
        harness.assertOnBattlefield(player2, "Enormous Baloth");
    }

    @Test
    void sacrificesItselfWhenItIsTheOnlyPermanent() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());
        drinker.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Drinker of Sorrow");
        harness.assertNotOnBattlefield(player1, "Drinker of Sorrow");
        harness.assertLife(player2, 15);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void canChooseToSacrificeItselfInsteadOfAnotherPermanent() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());
        drinker.setAttacking(true);
        addCreatureReady(player1, new DefiantElf());

        resolveCombat();
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, drinker.getId());

        harness.assertInGraveyard(player1, "Drinker of Sorrow");
        harness.assertNotOnBattlefield(player1, "Drinker of Sorrow");
        harness.assertOnBattlefield(player1, "Defiant Elf");
        harness.assertLife(player2, 15);
    }

    @Test
    void cannotBlock() {
        Permanent drinker = addCreatureReady(player1, new DrinkerOfSorrow());

        assertThat(bls.canBlock(gd, drinker)).isFalse();
    }
}
