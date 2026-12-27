package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.FeatherTheRedeemed;
import com.github.laxika.magicalvibes.cards.g.GandalfOfTheSecretFire;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GoliathDaydreamer;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LilahUndefeatedSlickshot;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.v.VirulentSwipe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RodOfAbsorption.class, Divination.class, Opt.class, Ornithopter.class})
class RodOfAbsorptionTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a resolving sorcery and tracks it as exiled with the Rod")
    void exilesResolvingInstantOrSorceryWithRodTracking() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.setLibrary(player1, List.of(new Opt(), new Opt(), new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                .extracting(Card::getId)
                .containsExactly(divination.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .doesNotContain(divination.getId());
    }

    @Test
    @DisplayName("Sacrificing it casts any number of its exiled cards within the X mana value limit")
    void sacrificesAndCastsAnyNumberWithinTheXManaValueLimit() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        Divination divination = new Divination();
        gd.addToExile(player1.getId(), opt, rod.getId());
        gd.addToExile(player1.getId(), divination, rod.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 4, null);
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(opt.getId(), divination.getId());
        harness.castInTurn(player1, List.of(opt.getId(), divination.getId()));

        assertThat(gd.findExiledCard(opt.getId())).isNull();
        assertThat(gd.findExiledCard(divination.getId())).isNull();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                .contains(opt.getId(), divination.getId());
    }

    @Test
    @DisplayName("A spell whose mana value the total left of X can't cover is no longer offered")
    void spellAboveWhatIsLeftOfXIsNoLongerOffered() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        Divination divination = new Divination();
        gd.addToExile(player1.getId(), opt, rod.getId());
        gd.addToExile(player1.getId(), divination, rod.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 3, null);
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(opt.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).containsExactly(opt.getId());
        assertThat(gd.findExiledCard(divination.getId())).isNotNull();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Island.class})
    @DisplayName("A spell whose cast was given up may be chosen again (CR 601.2)")
    void spellWhoseCastWasGivenUpIsOfferedAgain() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Opt opt = new Opt();
        Divination divination = new Divination();
        gd.addToExile(player1.getId(), opt, rod.getId());
        gd.addToExile(player1.getId(), divination, rod.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 4, null);
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(opt.getId()));
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);
        assertThat(gd.findExiledCard(opt.getId())).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(opt.getId()));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(island));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).validCardIds())
                .containsExactly(divination.getId());
        harness.handleMultipleCardsChosen(player1, List.of());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                .containsExactly(opt.getId());
        assertThat(gd.findExiledCard(divination.getId())).isNotNull();
    }

    @Test
    @DisplayName("A simulation copied between two casts goes on with what is left of X, and leaves the game waiting")
    void simulationGoesOnBetweenTwoCasts() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        Divination divination = new Divination();
        Divination second = new Divination();
        for (Card card : List.of(opt, divination, second)) {
            gd.addToExile(player1.getId(), card, rod.getId());
        }
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 5, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(opt.getId()));

        GameData simulation = gd.simulationCopy();
        gs.handleInteractionAnswer(simulation, player1, new InteractionAnswer.CardsChosen(List.of(divination.getId())));

        assertThat(simulation.interaction.isAwaitingInput()).isFalse();
        assertThat(simulation.stack).extracting(entry -> entry.getCard().getId())
                .containsExactly(opt.getId(), divination.getId());
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).doesNotContain(divination.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).validCardIds())
                .containsExactlyInAnyOrder(divination.getId(), second.getId());
    }

    @Test
    @DisplayName("An opponent's spell resolves normally before being exiled with the Rod")
    void opponentSpellResolvesNormallyBeforeBeingExiled() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Divination divination = new Divination();
        harness.setHand(player2, List.of(divination));
        harness.setLibrary(player2, List.of(new Opt(), new Opt(), new Opt()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                .extracting(Card::getId).containsExactly(divination.getId());
        assertThat(gd.findExiledCard(divination.getId()).ownerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Two Rods let the spell's controller choose which one exiles it")
    void multipleRodsLetSpellControllerChooseAtResolution() {
        Permanent ownRod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Permanent opponentsRod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.setLibrary(player1, List.of(new Opt(), new Opt(), new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(replacementOptions()).containsExactlyInAnyOrder(
                "Exile it with Rod of Absorption", opponentsRodLabel());

        harness.handleListChoice(player1, opponentsRodLabel());

        assertThat(gd.getCardsExiledByPermanent(opponentsRod.getId()))
                .extracting(Card::getId).containsExactly(divination.getId());
        assertThat(gd.getCardsExiledByPermanent(ownRod.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent-owned card cast for free goes to its owner's graveyard")
    void opponentOwnedSpellReturnsToItsOwnersGraveyardAfterFreeCast() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Divination divination = new Divination();
        gd.addToExile(player2.getId(), divination, rod.getId());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Opt(), new Opt(), new Opt()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 3, null);
        harness.passBothPriorities();
        harness.castInTurn(player1, List.of(divination.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getId).contains(divination.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).doesNotContain(divination.getId());
    }

    @Test
    @DisplayName("May decline every spell, even when X is zero")
    void mayDeclineAllSpellsEvenWhenXIsZero() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        gd.addToExile(player1.getId(), opt, rod.getId());
        gd.addToExile(player1.getId(), new Ornithopter(), rod.getId());

        harness.activateAbility(player1, 0, 0, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(opt.getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Rod of Absorption");
        harness.assertNotOnBattlefield(player1, "Rod of Absorption");
    }

    @Test
    @DisplayName("Activation offers only cards exiled with that Rod")
    void activationOnlyOffersCardsExiledWithThatRod() {
        Permanent firstRod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Permanent secondRod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        Divination divination = new Divination();
        gd.addToExile(player1.getId(), opt, firstRod.getId());
        gd.addToExile(player1.getId(), divination, secondRod.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 4, null);
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.validCardIds()).containsExactly(opt.getId());
        harness.handleMultipleCardsChosen(player1, List.of());
        assertThat(gd.findExiledCard(divination.getId())).isNotNull();
    }

    @Test
    @DisplayName("An instant finishes its scry and draw before being exiled")
    void instantFinishesScryAndDrawBeforeBeingExiled() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Opt opt = new Opt();
        Divination drawn = new Divination();
        harness.setHand(player1, List.of(opt));
        harness.setLibrary(player1, List.of(drawn, new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(drawn.getId());
        assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                .extracting(Card::getId).containsExactly(opt.getId());
        harness.assertNotInGraveyard(player1, "Opt");
    }

    @Nested
    @DisplayName("When another replacement would also keep the resolving spell out of the graveyard")
    class CompetingReplacements {

        @Test
        @CardUsed({GoliathDaydreamer.class, DarkRitual.class})
        @DisplayName("Its controller may choose Goliath Daydreamer's dream-counter exile over the Rod")
        void choosesDreamCounterExileOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new GoliathDaydreamer());
            DarkRitual ritual = castDarkRitual();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    opponentsRodLabel(), "Exile it with a dream counter");
            harness.handleListChoice(player1, "Exile it with a dream counter");

            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).containsEntry(ritual.getId(), 1);
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
            harness.assertNotInGraveyard(player1, "Dark Ritual");
        }

        @Test
        @CardUsed({GoliathDaydreamer.class, DarkRitual.class})
        @DisplayName("Choosing the Rod over a dream-counter exile puts no dream counter on the card")
        void choosesRodOverDreamCounterExile() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new GoliathDaydreamer());
            DarkRitual ritual = castDarkRitual();

            harness.handleListChoice(player1, opponentsRodLabel());

            assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                    .extracting(Card::getId).containsExactly(ritual.getId());
            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).doesNotContainKey(ritual.getId());
        }

        @Test
        @CardUsed({LilahUndefeatedSlickshot.class, Terminate.class, GrizzlyBears.class})
        @DisplayName("Its controller may choose the Rod over Lilah's plot, and the card isn't plotted")
        void choosesRodOverPlot() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new LilahUndefeatedSlickshot());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Terminate terminate = new Terminate();
            harness.setHand(player1, List.of(terminate));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castInstant(player1, 0, bears.getId());
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    opponentsRodLabel(), "Exile it and it becomes plotted");
            harness.handleListChoice(player1, opponentsRodLabel());

            assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                    .extracting(Card::getId).containsExactly(terminate.getId());
            assertThat(gd.plottedCardIds).doesNotContain(terminate.getId());
        }

        @Test
        @CardUsed({LilahUndefeatedSlickshot.class, Terminate.class, GrizzlyBears.class})
        @DisplayName("Choosing Lilah's plot over the Rod plots the card")
        void choosesPlotOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new LilahUndefeatedSlickshot());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Terminate terminate = new Terminate();
            harness.setHand(player1, List.of(terminate));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castInstant(player1, 0, bears.getId());
            resolveAllTriggers();
            harness.handleListChoice(player1, "Exile it and it becomes plotted");

            assertThat(gd.plottedCardIds).contains(terminate.getId());
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
        }

        @Test
        @CardUsed({GandalfOfTheSecretFire.class, Shock.class})
        @DisplayName("Its controller may choose Gandalf's suspend exile over the Rod")
        void choosesSuspendExileOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new GandalfOfTheSecretFire());
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            Shock shock = new Shock();
            harness.setHand(player1, List.of(shock));
            harness.addMana(player1, ManaColor.RED, 1);

            harness.castInstant(player1, 0, player2.getId());
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    opponentsRodLabel(), "Exile it with 3 time counters");
            harness.handleListChoice(player1, "Exile it with 3 time counters");

            harness.assertLife(player2, 18);
            assertThat(gd.exiledCardsWithCounter(CounterType.TIME)).containsEntry(shock.getId(), 3);
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
        }

        @Test
        @CardUsed({FeatherTheRedeemed.class, GiantGrowth.class, GrizzlyBears.class})
        @DisplayName("Its controller may choose Feather's exile over the Rod, and the card returns at the next end step")
        void choosesFeatherOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new FeatherTheRedeemed());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            GiantGrowth growth = new GiantGrowth();
            harness.setHand(player1, List.of(growth));
            harness.addMana(player1, ManaColor.GREEN, 1);

            harness.castInstant(player1, 0, bears.getId());
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    opponentsRodLabel(), "Exile it and return it to hand at the next end step");
            harness.handleListChoice(player1, "Exile it and return it to hand at the next end step");

            assertThat(gd.findExiledCard(growth.getId())).isNotNull();
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();

            harness.passUntil(TurnStep.END_STEP);
            resolveAllTriggers();

            assertThat(gd.playerHands.get(player1.getId())).contains(growth);
        }

        @Test
        @CardUsed({FeatherTheRedeemed.class, GiantGrowth.class, GrizzlyBears.class})
        @DisplayName("Choosing the Rod over Feather's exile keeps the card in exile past the next end step")
        void choosesRodOverFeather() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new FeatherTheRedeemed());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            GiantGrowth growth = new GiantGrowth();
            harness.setHand(player1, List.of(growth));
            harness.addMana(player1, ManaColor.GREEN, 1);

            harness.castInstant(player1, 0, bears.getId());
            resolveAllTriggers();
            harness.handleListChoice(player1, opponentsRodLabel());

            harness.passUntil(TurnStep.END_STEP);
            resolveAllTriggers();

            assertThat(gd.getCardsExiledByPermanent(rod.getId()))
                    .extracting(Card::getId).containsExactly(growth.getId());
            assertThat(gd.playerHands.get(player1.getId())).doesNotContain(growth);
        }

        @Test
        @CardUsed({VirulentSwipe.class, GrizzlyBears.class})
        @DisplayName("Its controller may choose rebound over the Rod")
        void choosesReboundOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            VirulentSwipe swipe = new VirulentSwipe();
            harness.setHand(player1, List.of(swipe));
            harness.addMana(player1, ManaColor.BLACK, 1);

            harness.castInstant(player1, 0, bears.getId());
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    opponentsRodLabel(), "Exile it with rebound");
            harness.handleListChoice(player1, "Exile it with rebound");

            assertThat(gd.findExiledCard(swipe.getId())).isNotNull();
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
        }

        @Test
        @CardUsed({ThinkTwice.class})
        @DisplayName("Its controller may choose flashback's exile over the Rod")
        void choosesFlashbackExileOverRod() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            ThinkTwice thinkTwice = new ThinkTwice();
            harness.setGraveyard(player1, List.of(thinkTwice));
            harness.setLibrary(player1, List.of(new Opt(), new Opt()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.castFlashback(player1, 0);
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(opponentsRodLabel(), "Exile it");
            harness.handleListChoice(player1, "Exile it");

            assertThat(gd.findExiledCard(thinkTwice.getId())).isNotNull();
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
            harness.assertNotInGraveyard(player1, "Think Twice");
        }

        @Test
        @CardUsed({GoliathDaydreamer.class, DarkRitual.class})
        @DisplayName("A Rod that left the battlefield offers a plain exile against the other replacement")
        void rodThatLeftOffersPlainExile() {
            Permanent rod = harness.addToBattlefieldAndReturn(player2, new RodOfAbsorption());
            harness.addToBattlefield(player1, new GoliathDaydreamer());
            DarkRitual ritual = new DarkRitual();
            harness.setHand(player1, List.of(ritual));
            harness.addMana(player1, ManaColor.BLACK, 1);

            harness.castInstant(player1, 0);
            harness.passBothPriorities();
            harness.passBothPriorities();
            gd.playerBattlefields.get(player2.getId()).remove(rod);
            resolveAllTriggers();

            assertThat(replacementOptions()).containsExactlyInAnyOrder(
                    "Exile it", "Exile it with a dream counter");
            harness.handleListChoice(player1, "Exile it");

            assertThat(gd.findExiledCard(ritual.getId())).isNotNull();
            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).doesNotContainKey(ritual.getId());
        }

        private DarkRitual castDarkRitual() {
            DarkRitual ritual = new DarkRitual();
            harness.setHand(player1, List.of(ritual));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.castInstant(player1, 0);
            resolveAllTriggers();
            return ritual;
        }
    }

    private List<String> replacementOptions() {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        return choice.options();
    }

    private String opponentsRodLabel() {
        return "Exile it with Rod of Absorption controlled by " + gd.playerIdToName.get(player2.getId());
    }
}
