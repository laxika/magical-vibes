package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MoleModule.class, GrizzlyBears.class, Shock.class})
class MoleModuleTest extends BaseCardTest {

    @Test
    void crewTwoAnimatesMoleModule() {
        Permanent mole = addMoleModuleReady();
        Permanent crew = addCreatureReady(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, mole)).isTrue();
        assertThat(crew.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Combat damage mills four and the controller may put a milled permanent card onto the battlefield")
    void combatDamageMillsFourAndMayPutPermanentOntoBattlefield() {
        Permanent mole = addAttackingMoleModule();
        Card permanent = new GrizzlyBears();
        harness.setLibrary(player1, List.of(permanent, new Shock(), new Shock(), new Shock()));

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(permanent);
        harness.handleMultipleCardsChosen(player1, List.of(permanent.getId()));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(mole.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("The controller may decline to put the milled permanent card onto the battlefield")
    void mayDeclinePuttingMilledPermanentOntoBattlefield() {
        addAttackingMoleModule();
        Card permanent = new GrizzlyBears();
        harness.setLibrary(player1, List.of(permanent, new Shock(), new Shock(), new Shock()));

        resolveCombat();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(permanent);
    }

    @Test
    @DisplayName("Only permanent cards milled this way are offered, not older graveyard cards")
    void onlyPermanentsFromThisMillCanBeChosen() {
        addAttackingMoleModule();
        Card oldPermanent = new GrizzlyBears();
        gd.playerGraveyards.get(player1.getId()).add(oldPermanent);
        Card milledPermanent = new MoleModule();
        harness.setLibrary(player1, List.of(milledPermanent, new Shock(), new Shock(), new Shock()));

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(milledPermanent);
        harness.handleMultipleCardsChosen(player1, List.of(milledPermanent.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(oldPermanent)
                .doesNotContain(milledPermanent);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == milledPermanent && !permanent.isTapped());
        assertThat(countPermanents(player1, "Mole Module")).isEqualTo(2);
    }

    @Test
    @DisplayName("A short library is milled entirely and its permanent card may still be put onto the battlefield")
    void millsAllAvailableCardsWhenLibraryHasFewerThanFour() {
        addAttackingMoleModule();
        Card permanent = new GrizzlyBears();
        Card instant = new Shock();
        harness.setLibrary(player1, List.of(permanent, instant));

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(permanent);
        harness.handleMultipleCardsChosen(player1, List.of(permanent.getId()));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(instant);
    }

    @Test
    void noChoiceIsOfferedWhenNoPermanentWasMilled() {
        addAttackingMoleModule();
        List<Card> cards = List.of(new Shock(), new Shock(), new Shock(), new Shock());
        harness.setLibrary(player1, cards);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(cards);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    private Permanent addMoleModuleReady() {
        return addCreatureReady(player1, new MoleModule());
    }

    private Permanent addAttackingMoleModule() {
        Permanent mole = addMoleModuleReady();
        animateUntilEndOfTurn(mole, 6, 6);
        mole.setAttacking(true);
        return mole;
    }
}
