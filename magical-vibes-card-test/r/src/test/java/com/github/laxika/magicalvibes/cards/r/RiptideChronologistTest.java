package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.s.Seasinger;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.a.AphettoAlchemist;
import com.github.laxika.magicalvibes.cards.a.AvianChangeling;
import com.github.laxika.magicalvibes.cards.n.NosyGoblin;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RiptideChronologist.class, AphettoAlchemist.class, AvianChangeling.class, NosyGoblin.class,
        Seasinger.class, Island.class})
class RiptideChronologistTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrifices itself and untaps every creature of the chosen type")
    void sacrificesAndUntapsChosenType() {
        Permanent chronologist = addCreatureReady(player1, new RiptideChronologist());
        Permanent ownWizard = addCreatureReady(player1, new AphettoAlchemist());
        Permanent opponentWizard = addCreatureReady(player2, new AphettoAlchemist());
        Permanent goblin = addCreatureReady(player1, new NosyGoblin());
        ownWizard.tap();
        opponentWizard.tap();
        goblin.tap();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WIZARD");

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(chronologist);
        assertThat(ownWizard.isTapped()).isFalse();
        assertThat(opponentWizard.isTapped()).isFalse();
        assertThat(goblin.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A Changeling is untapped as a creature of the chosen type")
    void changelingMatchesChosenType() {
        addCreatureReady(player1, new RiptideChronologist());
        Permanent changeling = addCreatureReady(player2, new AvianChangeling());
        changeling.tap();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GOBLIN");

        assertThat(changeling.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A tapped, summoning-sick Chronologist can activate and is sacrificed before resolution")
    void tappedSummoningSickSourcePaysSacrificeImmediately() {
        Permanent chronologist = harness.addToBattlefieldAndReturn(player1, new RiptideChronologist());
        chronologist.setSummoningSick(true);
        chronologist.tap();
        Permanent wizard = addCreatureReady(player2, new AphettoAlchemist());
        wizard.tap();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(chronologist);
        harness.assertInGraveyard(player1, "Riptide Chronologist");
        assertThat(wizard.isTapped()).isTrue();

        harness.passBothPriorities();
        harness.handleListChoice(player1, "WIZARD");

        assertThat(wizard.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A creature type with no matching creatures can be chosen")
    void canChooseAbsentCreatureType() {
        addCreatureReady(player1, new RiptideChronologist());
        Permanent wizard = addCreatureReady(player2, new AphettoAlchemist());
        wizard.tap();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "DRAGON");

        assertThat(wizard.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Riptide Chronologist");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Untapping a creature that holds another gives the held one back after both untap")
    void untapsControlSourceTogetherWithHeldCreature() {
        addCreatureReady(player1, new RiptideChronologist());
        harness.addToBattlefield(player1, new Island());
        Permanent seasinger = addCreatureReady(player1, new Seasinger());
        harness.addToBattlefield(player2, new Island());
        Permanent held = addCreatureReady(player2, new AvianChangeling());
        harness.activateAbility(player1, 2, null, held.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(held);
        held.tap();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "MERFOLK");

        assertThat(seasinger.isTapped()).isFalse();
        assertThat(held.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(held);
    }
}
