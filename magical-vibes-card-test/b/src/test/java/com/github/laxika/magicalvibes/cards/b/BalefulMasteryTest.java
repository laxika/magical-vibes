package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FistOfSuns;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JungleDelver;
import com.github.laxika.magicalvibes.cards.k.KillianInkDuelist;
import com.github.laxika.magicalvibes.cards.k.KopalaWardenOfWaves;
import com.github.laxika.magicalvibes.cards.n.NicolBolasPlaneswalker;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalefulMastery.class, Forest.class, GrizzlyBears.class, NicolBolasPlaneswalker.class,
        KillianInkDuelist.class, KopalaWardenOfWaves.class, JungleDelver.class, Twincast.class,
        FistOfSuns.class})
class BalefulMasteryTest extends BaseCardTest {

    @Test
    @DisplayName("Normal casting exiles target creature without making the opponent draw")
    void normalCastExilesCreatureWithoutBonusDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        addNormalMana();
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
    }

    @Test
    @DisplayName("Alternate casting exiles the target and makes the opponent draw")
    void alternateCastExilesTargetAndOpponentDraws() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(target.getId()));
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize + 1);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can target a planeswalker")
    void canTargetPlaneswalker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NicolBolasPlaneswalker());
        target.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new BalefulMastery()));
        addNormalMana();

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(target.getId()));
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new BalefulMastery()));
        addNormalMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature or planeswalker");
    }

    @Test
    @DisplayName("Alternate casting can exile your own creature and draws only on resolution")
    void alternateCastCanExileOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);

        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target.getCard());
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize + 1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An illegal target prevents the alternate-cost opponent draw")
    void illegalTargetPreventsOpponentDraw() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.setGraveyard(player2, List.of(target.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target.getCard());
        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(card -> card instanceof BalefulMastery);
    }

    @Test
    @DisplayName("With several opponents, the caster chooses the one opponent who draws")
    void casterChoosesTheOpponentWhoDraws() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setLibrary(player3, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int player2HandSize = gd.playerHands.get(player2.getId()).size();

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice).isNotNull();
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.playerHands.get(player3.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(player2HandSize);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("A reduction for spells that target a creature lowers the alternative cost: {1}{B} costs only {B}")
    void targetingReductionLowersAlternativeCost() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("A targeting reduction lets the alternative cost show as castable with only {B}")
    void targetingReductionMakesAlternativeCostPlayable() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        GameActionAvailabilityService availability = harness.getGameActionAvailabilityService();

        assertThat(availability.getPlayableCardIndices(gd, player1.getId())).doesNotContain(0);

        harness.addToBattlefield(player1, new KillianInkDuelist());

        assertThat(availability.getPlayableCardIndices(gd, player1.getId())).contains(0);
    }

    @Test
    @DisplayName("A tax on spells that target a Merfolk is added to the alternative cost")
    void targetingTaxIncreasesAlternativeCost() {
        harness.addToBattlefield(player2, new KopalaWardenOfWaves());
        Permanent merfolk = harness.addToBattlefieldAndReturn(player2, new JungleDelver());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, merfolk.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstantWithAlternateCost(player1, 0, merfolk.getId(), List.of());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A copy of a spell cast for {1}{B} makes an opponent of the copy's controller draw")
    void copyKeepsAlternateCostAndUsesItsOwnControllersOpponent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Forest player1Draw = new Forest();
        Forest player2Draw = new Forest();
        harness.setLibrary(player1, List.of(player1Draw));
        harness.setLibrary(player2, List.of(player2Draw));
        BalefulMastery mastery = new BalefulMastery();
        harness.setHand(player1, List.of(mastery));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstantWithAlternateCost(player1, 0, target.getId(), List.of());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, mastery.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(player1Draw);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());

        // The original's only target is gone, so none of its effects happen.
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(player2Draw);
    }

    @Test
    @DisplayName("Paying a different alternative cost exiles the target without making the opponent draw")
    void anotherAlternativeCostDoesNotMakeOpponentDraw() {
        harness.addToBattlefield(player1, new FistOfSuns());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Forest libraryCard = new Forest();
        harness.setLibrary(player2, List.of(libraryCard));
        harness.setHand(player1, List.of(new BalefulMastery()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castNaming(harness.permanentAlternativeCostId(player1, "Fist of Suns"),
                () -> harness.castInstant(player1, 0, target.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(libraryCard);
    }

    private void addNormalMana() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
