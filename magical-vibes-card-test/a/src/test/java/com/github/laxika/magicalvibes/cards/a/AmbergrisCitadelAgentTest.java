package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.n.NarsetParterOfVeils;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({NarsetParterOfVeils.class, AmbergrisCitadelAgent.class, Forest.class, GrizzlyBears.class, Island.class,
        Mountain.class, Plains.class, Swamp.class})
class AmbergrisCitadelAgentTest extends BaseCardTest {

    @ParameterizedTest
    @CsvSource({"WHITE, 0, 2", "BLUE, 1, 3", "BLACK, 2, 2", "RED, 3, 2", "GREEN, 4, 2"})
    @DisplayName("Every specialized face draws even with an empty hand")
    void specializedFacesDrawEvenWhenTheHandIsEmpty(CardColor color, int abilityIndex, int drawCount) {
        Card discardedCard = switch (color) {
            case WHITE -> new Plains();
            case BLUE -> new Island();
            case BLACK -> new Swamp();
            case RED -> new Mountain();
            case GREEN -> new Forest();
        };
        Permanent ambergris = specialize(color, abilityIndex, discardedCard);
        Card firstDraw = new GrizzlyBears();
        Card secondDraw = new GrizzlyBears();
        Card thirdDraw = new GrizzlyBears();
        harness.setHand(player1, List.of());
        List<Card> expectedDraws = drawCount == 3
                ? List.of(firstDraw, secondDraw, thirdDraw) : List.of(firstDraw, secondDraw);
        harness.setLibrary(player1, expectedDraws);

        attackAndAccept(ambergris, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyElementsOf(expectedDraws);
    }

    @Test
    @DisplayName("Declining the attack ability keeps the hand and the library")
    void decliningTheBaseAttackAbilityKeepsTheHandAndLibrary() {
        Permanent ambergris = addCreatureReady(player1, new AmbergrisCitadelAgent());
        Card heldCard = new GrizzlyBears();
        Card libraryCard = new GrizzlyBears();
        harness.setHand(player1, List.of(heldCard));
        harness.setLibrary(player1, List.of(libraryCard));

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(ambergris)));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(heldCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @DisplayName("The white face boosts other creatures as the attack ability resolves")
    void whiteFaceBoostsCreaturesDuringTheAttackAbilityResolution() {
        Permanent ambergris = specialize(CardColor.WHITE, 0, new Plains());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);

        assertThat(gqs.getEffectivePower(gd, otherCreature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, otherCreature)).isEqualTo(5);
    }

    @Test
    @DisplayName("The red face deals its damage as the attack ability resolves")
    void redFaceDealsDamageDuringTheAttackAbilityResolution() {
        Permanent ambergris = specialize(CardColor.RED, 3, new Mountain());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);

        harness.assertLife(player2, 17);
    }


    @Test
    @DisplayName("The base face discards its hand and draws two when it attacks")
    void baseFaceDiscardsItsHandAndDrawsTwoWhenItAttacks() {
        Permanent ambergris = addCreatureReady(player1, new AmbergrisCitadelAgent());
        Card firstDraw = new GrizzlyBears();
        Card secondDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));

        attackAndAccept(ambergris, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw, secondDraw);
    }

    @Test
    @DisplayName("The white face boosts other creatures by the cards discarded this turn")
    void whiteFaceBoostsOtherCreaturesByCardsDiscardedThisTurn() {
        Permanent ambergris = specialize(CardColor.WHITE, 0, new Plains());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, otherCreature)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, ambergris)).isEqualTo(4);
    }

    @Test
    @DisplayName("The blue face draws three cards")
    void blueFaceDrawsThreeCards() {
        Permanent ambergris = specialize(CardColor.BLUE, 1, new Island());
        Card firstDraw = new GrizzlyBears();
        Card secondDraw = new GrizzlyBears();
        Card thirdDraw = new GrizzlyBears();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw));

        attackAndAccept(ambergris, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw, secondDraw, thirdDraw);
    }

    @Test
    @DisplayName("The black face's reflexive ability shrinks an opposing creature by the cards discarded this turn")
    void blackFaceGivesAnOpposingCreatureMinusTwoMinusTwo() {
        Permanent ambergris = specialize(CardColor.BLACK, 2, new Swamp());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        opposingCreature.tap();
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposingCreature);
    }

    @Test
    @DisplayName("The red face deals damage to each opponent")
    void redFaceDealsDamageToEachOpponent() {
        Permanent ambergris = specialize(CardColor.RED, 3, new Mountain());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);
        resolveAllTriggers();
        resolveCombat();

        harness.assertLife(player2, 13);
    }

    @Test
    @DisplayName("The green face's reflexive ability puts counters on another creature")
    void greenFacePutsCountersOnAnotherCreature() {
        Permanent ambergris = specialize(CardColor.GREEN, 4, new Forest());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, otherCreature.getId());
        resolveAllTriggers();

        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A nonland card of the chosen color can be discarded to specialize")
    void specializesByDiscardingACardOfTheChosenColor() {
        specialize(CardColor.GREEN, 4, new GrizzlyBears());

        harness.assertOnBattlefield(player1, "Ambergris, Agent of Balance");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A card of another color can't be discarded to specialize")
    void specializeRejectsACardOfAnotherColor() {
        addCreatureReady(player1, new AmbergrisCitadelAgent());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Specialize can't be activated outside a main phase")
    void specializeRequiresSorceryTiming() {
        addCreatureReady(player1, new AmbergrisCitadelAgent());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Mountain");
    }

    @Test
    @DisplayName("The white face doesn't boost creatures an opponent controls")
    void whiteFaceDoesNotBoostOpposingCreatures() {
        Permanent ambergris = specialize(CardColor.WHITE, 0, new Plains());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        attackAndAccept(ambergris, true);

        assertThat(gqs.getEffectivePower(gd, opposingCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining the red face's attack ability deals no damage")
    void decliningTheRedFaceAbilityDealsNoDamage() {
        Permanent ambergris = specialize(CardColor.RED, 3, new Mountain());
        Card heldCard = new GrizzlyBears();
        harness.setHand(player1, List.of(heldCard));

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(ambergris)));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> harness.handleMayAbilityChosen(player1, false));

        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(heldCard);
    }

    @Test
    @DisplayName("The black face's reflexive ability can target only a creature an opponent controls")
    void blackFaceTargetsOnlyOpposingCreatures() {
        Permanent ambergris = specialize(CardColor.BLACK, 2, new Swamp());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());

        attackAndAccept(ambergris, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(opposingCreature.getId());
    }

    @Test
    @DisplayName("The green face's reflexive ability can target neither Ambergris nor an opponent's creature")
    void greenFaceTargetsOnlyAnotherCreatureYouControl() {
        Permanent ambergris = specialize(CardColor.GREEN, 4, new Forest());
        Permanent otherCreature = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        attackAndAccept(ambergris, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(otherCreature.getId());
    }

    @Test
    @DisplayName("A player who can't draw two cards isn't offered the discard, as both are one action")
    void playerWhoCannotDrawTwoCardsIsNotAsked() {
        harness.addToBattlefieldAndReturn(player2, new NarsetParterOfVeils())
                .setCounterCount(CounterType.LOYALTY, 5);
        addCreatureReady(player1, new AmbergrisCitadelAgent());
        Card kept = new NarsetParterOfVeils();
        harness.setHand(player1, List.of(kept));

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
    }

    private Permanent specialize(CardColor color, int abilityIndex, Card discardedCard) {
        harness.setHand(player1, List.of(new AmbergrisCitadelAgent(), discardedCard));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, abilityIndex, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    /** Attacks and accepts the discard, staying in the declare attackers step when {@code stayInDeclareAttackers}. */
    private void attackAndAccept(Permanent ambergris, boolean stayInDeclareAttackers) {
        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(ambergris)));
        harness.passBothPriorities();
        if (stayInDeclareAttackers) {
            harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> harness.handleMayAbilityChosen(player1, true));
        } else {
            harness.handleMayAbilityChosen(player1, true);
        }
    }
}
