package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VanguardOfTheRose.class, GrizzlyBears.class, Spellbook.class})
class VanguardOfTheRoseTest extends BaseCardTest {

    @Test
    void sacrificingAnotherCreatureGrantsIndestructibleAndTaps() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent sacrificed = addCreatureReady(player1, new GrizzlyBears());
        addMana();

        harness.activateAbility(player1, battlefieldIndex(vanguard), null, null);
        harness.passBothPriorities();

        assertThat(vanguard.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrificed.getCard());
    }

    @Test
    void sacrificingAnotherArtifactGrantsIndestructibleAndTaps() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        addMana();

        harness.activateAbility(player1, battlefieldIndex(vanguard), null, null);
        harness.passBothPriorities();

        assertThat(vanguard.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrificed.getCard());
    }

    @Test
    void cannotActivateWithoutAnotherCreatureOrArtifact() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        addMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(vanguard), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void indestructibleWearsOffAtEndOfTurn() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent sacrificed = addCreatureReady(player1, new GrizzlyBears());
        addMana();

        harness.activateAbility(player1, battlefieldIndex(vanguard), null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    void sacrificeIsPaidBeforeIndestructibleAndTappingResolve() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        addMana();

        harness.activateAbility(player1, battlefieldIndex(vanguard), null, null);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrificed.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(sacrificed);
        assertThat(vanguard.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.passBothPriorities();

        assertThat(vanguard.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    void canActivateWhileTappedAndSummoningSick() {
        Permanent vanguard = harness.addToBattlefieldAndReturn(player1, new VanguardOfTheRose());
        vanguard.setSummoningSick(true);
        vanguard.tap();
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Spellbook());
        addMana();

        harness.activateAbility(player1, battlefieldIndex(vanguard), null, null);
        harness.passBothPriorities();

        assertThat(vanguard.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrificed.getCard());
    }

    @Test
    void cannotSacrificeOpponentsPermanent() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent opponentsArtifact = harness.addToBattlefieldAndReturn(player2, new Spellbook());
        addMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(vanguard), null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentsArtifact);
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    void cannotActivateWithoutManaEvenWithSacrificeAvailable() {
        Permanent vanguard = addCreatureReady(player1, new VanguardOfTheRose());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Spellbook());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(vanguard), null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vanguard, artifact);
        assertThat(vanguard.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }
}
