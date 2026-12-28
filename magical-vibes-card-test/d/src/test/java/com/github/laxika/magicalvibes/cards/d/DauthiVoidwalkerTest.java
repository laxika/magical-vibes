package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Staggershock;
import com.github.laxika.magicalvibes.cards.w.WalkingBallista;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.r.RottingRats;
import com.github.laxika.magicalvibes.cards.v.ValgavothTerrorEater;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.ExiledCards;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KalitasTraitorOfGhet.class, CruelEdict.class, DauthiVoidwalker.class, Shock.class, GrizzlyBears.class, DressDown.class, DreyKeeper.class,
        WalkingBallista.class, LeylineOfTheVoid.class, RestInPeace.class, ValgavothTerrorEater.class})
class DauthiVoidwalkerTest extends BaseCardTest {

    @Test
    void exilesOpponentCardsFromAnywhereWithVoidCounters() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, opponentCreature.getId());

        Card exiled = opponentCreature.getCard();
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).containsExactly(exiled.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(exiled);
    }

    @Test
    void choosesOnlyOpponentOwnedVoidCounterCardAndMayPlayItForFreeThisTurn() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        Card opponentCard = new GrizzlyBears();
        Card ownCard = new Shock();
        ExiledCards.addWithCounter(gd, player2.getId(), opponentCard, CounterType.VOID);
        ExiledCards.addWithCounter(gd, player1.getId(), ownCard, CounterType.VOID);

        advanceToUpkeep(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(opponentCard.getId());

        harness.handleMultipleCardsChosen(player1, List.of(opponentCard.getId()));

        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(opponentCard.getId(), player1.getId());
        assertThat(ExilePlayPermissions.withoutPayingCardIds(gd)).contains(opponentCard.getId());

        harness.castFromExile(player1, opponentCard.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == opponentCard);
        assertThat(gd.findExiledCard(opponentCard.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(opponentCard.getId());
    }

    @Test
    void removedReplacementAbilityDoesNotExileOpponentSpell() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        harness.addToBattlefield(player1, new DressDown());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(shock);
        assertThat(gd.findExiledCard(shock.getId())).isNull();
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
    }

    @Test
    void opponentTokensStillDie() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        harness.enterBattlefieldAndReturn(player2, new DreyKeeper());
        harness.passBothPriorities();
        Permanent squirrel = findPermanent(player2, "Squirrel");
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, squirrel.getId());

        assertThat(DepartureHistory.countCreatureDeathsUnder(gd.turnHistory(), player2.getId(), card -> true)).isEqualTo(1);
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(squirrel.getCard().getId());
    }

    @Test
    void ownSpellGoesToGraveyardWithoutVoidCounter() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        assertThat(gd.findExiledCard(shock.getId())).isNull();
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
    }

    @Test
    void chosenCreatureCannotBeCastDuringUpkeep() {
        addCreatureReady(player1, new DauthiVoidwalker());
        Card exiled = new GrizzlyBears();
        ExiledCards.addWithCounter(gd, player2.getId(), exiled, CounterType.VOID);
        advanceToUpkeep(player1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.UPKEEP,
                () -> harness.handleMultipleCardsChosen(player1, List.of(exiled.getId())));

        assertThatThrownBy(() -> harness.castFromExile(player1, exiled.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void unusedPermissionExpiresAtEndOfTurnButVoidCounterRemains() {
        addCreatureReady(player1, new DauthiVoidwalker());
        Card exiled = new GrizzlyBears();
        ExiledCards.addWithCounter(gd, player2.getId(), exiled, CounterType.VOID);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(exiled.getId()));

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(exiled.getId());
        assertThat(ExilePlayPermissions.withoutPayingCardIds(gd)).doesNotContain(exiled.getId());
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).contains(exiled.getId());
    }

    @Test
    void freeCastCannotChooseNonzeroManaCostX() {
        addCreatureReady(player1, new DauthiVoidwalker());
        Card exiled = new WalkingBallista();
        ExiledCards.addWithCounter(gd, player2.getId(), exiled, CounterType.VOID);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(exiled.getId()));

        harness.ensurePriority(player1);
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(exiled.getId()).xValue(3).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(exiled.getId())).isNotNull();
    }

    @Test
    void cannotBeBlockedByCreatureWithoutShadow() {
        addCreatureReady(player1, new DauthiVoidwalker());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shadow");
    }

    @Test
    void cannotBlockCreatureWithoutShadow() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new DauthiVoidwalker());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("shadow");
    }

    @Test
    void canBlockAnotherCreatureWithShadow() {
        addCreatureReady(player1, new DauthiVoidwalker());
        Permanent blocker = addCreatureReady(player2, new DauthiVoidwalker());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    void dyingOpponentCreatureOffersVoidCounterExileAlongsideKalitas() {
        harness.addToBattlefield(player1, new DauthiVoidwalker());
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Exile it with a void counter (Dauthi Voidwalker)", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.handleListChoice(player2, "Exile it with a void counter (Dauthi Voidwalker)");

        assertThat(gd.findExiledCard(bears.getCard().getId())).isNotNull();
        assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).containsExactly(bears.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Nested
    @DisplayName("Competing graveyard exile replacements (CR 616.1)")
    class CompetingGraveyardExileReplacements {

        @Test
        @DisplayName("An opponent's resolved spell with Rest in Peace out asks its controller, who may exile it plainly")
        void ownerChoosesPlainExileOverVoidCounter() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player1, new RestInPeace());
            Shock shock = castShockAtPlayer1();

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(choice.context()).isInstanceOf(ChoiceContext.ZoneMoveChoice.class);
            assertThat(choice.options())
                    .containsExactly("Exile it", "Exile it with a void counter (Dauthi Voidwalker)");
            assertThat(gd.findExiledCard(shock.getId())).isNull();

            harness.handleListChoice(player2, "Exile it");

            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
            assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(shock);
        }

        @Test
        @DisplayName("Its controller may instead apply Dauthi Voidwalker's replacement, exiling it with a void counter")
        void ownerChoosesVoidCounter() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player2, new RestInPeace());
            Shock shock = castShockAtPlayer1();

            harness.handleListChoice(player2, "Exile it with a void counter (Dauthi Voidwalker)");

            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(ExiledCards.withCounter(gd, CounterType.VOID)).containsEntry(shock.getId(), 1);
        }

        @Test
        @CardUsed(RottingRats.class)
        @DisplayName("A discarded card its owner then exiles with a void counter is recorded as discarded")
        void discardedCardKeepsItsDiscardCause() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player1, new RestInPeace());
            GrizzlyBears discarded = new GrizzlyBears();
            harness.setHand(player1, List.of(new RottingRats()));
            harness.setHand(player2, List.of(discarded));
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.castCreature(player1, 0);
            harness.passBothPriorities();
            harness.passBothPriorities();
            harness.handleCardChosen(player2, 0);
            harness.handleListChoice(player2, "Exile it with a void counter (Dauthi Voidwalker)");

            assertThat(ExiledCards.withCounter(gd, CounterType.VOID)).containsEntry(discarded.getId(), 1);
            assertThat(gd.turnHistory().events(ZoneChangeEvent.class).filter(move -> move.card() == discarded))
                    .singleElement()
                    .satisfies(move -> {
                        assertThat(move.from()).isEqualTo(Zone.HAND);
                        assertThat(move.to()).isEqualTo(Zone.EXILE);
                        assertThat(move.cause()).isEqualTo(ZoneChangeCause.DISCARD);
                        assertThat(move.causeControllerId()).isEqualTo(player1.getId());
                    });
        }

        @Test
        @DisplayName("Leyline of the Void and Rest in Peace only exile, so no choice is asked")
        void identicalOutcomesAskNothing() {
            harness.addToBattlefield(player1, new LeylineOfTheVoid());
            harness.addToBattlefield(player1, new RestInPeace());
            Shock shock = castShockAtPlayer1();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
        }

        @Test
        @DisplayName("With Valgavoth also out, its controller may have the card exiled with Valgavoth instead")
        void ownerChoosesBetweenTwoRiders() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            Permanent valgavoth = harness.addToBattlefieldAndReturn(player1, new ValgavothTerrorEater());
            Shock shock = castShockAtPlayer1();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactlyInAnyOrder("Exile it with a void counter (Dauthi Voidwalker)",
                            "Exile it with Valgavoth, Terror Eater");

            harness.handleListChoice(player2, "Exile it with Valgavoth, Terror Eater");

            assertThat(gd.getCardsExiledByPermanent(valgavoth.getId()))
                    .anyMatch(card -> card.getId().equals(shock.getId()));
            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
        }

        @Test
        @DisplayName("A dying creature's controller is offered the plain exile first and the void counter after it")
        void dyingCreatureOffersPlainExileAndVoidCounter() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player1, new RestInPeace());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new CruelEdict()));
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.castAndResolveSorcery(player1, 0, player2.getId());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Exile it", "Exile it with a void counter (Dauthi Voidwalker)");

            harness.handleListChoice(player2, "Exile it with a void counter (Dauthi Voidwalker)");

            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).containsExactly(bears.getCard().getId());
        }

        @Test
        @DisplayName("A stolen creature dying under competing replacements asks its controller, not its owner")
        void stolenCreatureAsksItsController() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player1, new RestInPeace());
            Card bears = new GrizzlyBears();
            bears.setOwnerId(player2.getId());
            Permanent stolen = harness.addToBattlefieldAndReturn(player1, bears);
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castAndResolveInstant(player1, 0, stolen.getId());

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.playerId()).isEqualTo(player1.getId());
            assertThat(choice.options()).containsExactly("Exile it", "Exile it with a void counter (Dauthi Voidwalker)");

            harness.handleListChoice(player1, "Exile it with a void counter (Dauthi Voidwalker)");

            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).containsExactly(bears.getId());
            assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(bears);
        }

        @Test
        @DisplayName("A resolved spell owned by an opponent asks the spell's controller, not its owner")
        void resolvedSpellAsksItsController() {
            harness.addToBattlefield(player1, new DauthiVoidwalker());
            harness.addToBattlefield(player1, new RestInPeace());
            Shock shock = new Shock();
            shock.setOwnerId(player2.getId());
            harness.setHand(player1, List.of(shock));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castAndResolveInstant(player1, 0, player2.getId());

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.playerId()).isEqualTo(player1.getId());
            assertThat(choice.context()).isInstanceOf(ChoiceContext.ZoneMoveChoice.class);

            harness.handleListChoice(player1, "Exile it");

            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(ExiledCards.withCounter(gd, CounterType.VOID).keySet()).doesNotContain(shock.getId());
        }

        private Shock castShockAtPlayer1() {
            Shock shock = new Shock();
            harness.setHand(player2, List.of(shock));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.castAndResolveInstant(player2, 0, player1.getId());
            return shock;
        }
    }

    @Test
    @CardUsed(Staggershock.class)
    @DisplayName("An opponent's rebound spell may be exiled with a void counter instead of rebounding")
    void opponentsReboundSpellMayBeExiledWithVoidCounterInstead() {
        harness.addToBattlefield(player2, new DauthiVoidwalker());
        Staggershock staggershock = new Staggershock();
        harness.setHand(player1, List.of(staggershock));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder("Exile it with rebound",
                "Exile it with a void counter (Dauthi Voidwalker)");

        harness.handleListChoice(player1, "Exile it with a void counter (Dauthi Voidwalker)");

        assertThat(ExiledCards.withCounter(gd, CounterType.VOID)).containsKey(staggershock.getId());
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }
}
