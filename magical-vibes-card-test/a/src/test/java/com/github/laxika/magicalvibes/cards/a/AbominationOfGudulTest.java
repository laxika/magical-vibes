package com.github.laxika.magicalvibes.cards.a;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.SmokeTeller;
import com.github.laxika.magicalvibes.cards.s.SpiritOfTheLabyrinth;
import com.github.laxika.magicalvibes.cards.s.StinkweedImp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({AbominationOfGudul.class, SmokeTeller.class, Forest.class, SpiritOfTheLabyrinth.class,
        StinkweedImp.class})
class AbominationOfGudulTest extends BaseCardTest {

    @Test
    @DisplayName("Accepting the combat-damage trigger draws a card, then discards a card")
    void acceptingTriggerDrawsThenDiscards() {
        harness.setHand(player1, new ArrayList<>(List.of(new SmokeTeller())));
        harness.setLibrary(player1, new ArrayList<>(List.of(new Forest())));
        addAttacker();

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Smoke Teller");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Declining the combat-damage trigger does not draw or discard")
    void decliningTriggerDoesNothing() {
        harness.setHand(player1, new ArrayList<>(List.of(new SmokeTeller())));
        harness.setLibrary(player1, new ArrayList<>(List.of(new Forest())));
        addAttacker();

        resolveCombat();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertInHand(player1, "Smoke Teller");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed(SpiritOfTheLabyrinth.class)
    @DisplayName("A player who can't draw another card this turn isn't offered the draw and doesn't discard")
    void prohibitedDrawCannotBeChosenAndDoesNotCauseDiscard() {
        Forest firstDraw = new Forest();
        Forest blockedDraw = new Forest();
        harness.addToBattlefield(player1, new SpiritOfTheLabyrinth());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(firstDraw, blockedDraw));
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw);
        addAttacker();

        resolveCombat();
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(blockedDraw);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed(StinkweedImp.class)
    @DisplayName("Dredging instead of the chosen draw finishes before the discard, which still happens")
    void dredgingInsteadOfDrawingStillDiscards() {
        SmokeTeller held = new SmokeTeller();
        StinkweedImp imp = new StinkweedImp();
        List<Forest> milled = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest());
        harness.setHand(player1, List.of(held));
        harness.setGraveyard(player1, List.of(imp));
        harness.setLibrary(player1, new ArrayList<>(milled));
        addAttacker();

        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(held, imp);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(held);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(6).contains(imp).containsAll(milled);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Flying prevents a creature without flying or reach from blocking it")
    void flyingPreventsGroundCreatureFromBlocking() {
        addCreatureReady(player1, new AbominationOfGudul());
        harness.addToBattlefield(player2, new SmokeTeller());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("With an empty hand, the card just drawn is discarded")
    void canDiscardTheCardJustDrawnFromAnEmptyHand() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        addAttacker();

        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
            harness.handleCardChosen(player1, 0);
        }

        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Combat damage dealt while face down doesn't trigger the draw")
    void faceDownCombatDamageDoesNotTriggerLooting() {
        harness.setLibrary(player1, List.of(new Forest()));
        Permanent attacker = castFaceDown();
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Turning it face up for its morph cost restores its combat-damage trigger")
    void payingMorphCostRestoresCombatDamageTrigger() {
        harness.setLibrary(player1, List.of(new Forest()));
        Permanent attacker = castFaceDown();
        assertThat(attacker.isFaceDown()).isTrue();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(attacker));

        assertThat(attacker.isFaceDown()).isFalse();
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        resolveCombat();
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AbominationOfGudul()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    private void addAttacker() {
        Permanent attacker = addCreatureReady(player1, new AbominationOfGudul());
        attacker.setAttacking(true);
    }
}
