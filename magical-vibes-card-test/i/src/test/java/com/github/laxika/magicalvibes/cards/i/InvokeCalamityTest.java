package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.g.GoblinKing;
import com.github.laxika.magicalvibes.cards.f.Fling;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.a.AugmenterPugilist;
import com.github.laxika.magicalvibes.cards.b.BlasphemousAct;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.d.DayOfJudgment;
import com.github.laxika.magicalvibes.cards.d.Decimate;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Tidings;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({InvokeCalamity.class, Shock.class, Divination.class, Opt.class, Mountain.class,
        BlasphemousAct.class, GiantGrowth.class})
class InvokeCalamityTest extends BaseCardTest {

    private static final String WEAR = "Wear — Destroy target artifact";
    private static final String TEAR = "Tear — Destroy target enchantment";
    private static final String FUSE = "Fuse — Wear and then Tear";

    @Nested
    @DisplayName("Offers")
    class Offers {

        @Test
        @DisplayName("Offers the instant and sorcery cards in your hand and graveyard whose mana value fits")
        void offersInstantsAndSorceriesFromHandAndGraveyardWithinTheLimit() {
            Shock shock = new Shock();
            Opt opt = new Opt();
            harness.setHand(player1, List.of(new InvokeCalamity(), shock, new BlasphemousAct(), new Mountain()));
            harness.setGraveyard(player1, List.of(opt));
            addInvokeCalamityMana();

            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            assertThat(offeredCardIds()).containsExactlyInAnyOrder(shock.getId(), opt.getId());
        }

        @Test
        @DisplayName("Doesn't offer the cards of another player's hand or graveyard")
        void doesNotOfferAnotherPlayersCards() {
            harness.setHand(player2, List.of(new Shock()));
            harness.setGraveyard(player2, List.of(new Opt()));
            Shock shock = new Shock();
            harness.setGraveyard(player1, List.of(shock));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            assertThat(offeredCardIds()).containsExactly(shock.getId());
        }

        @Test
        @DisplayName("Casting a hand spell withdraws the round's other offers, the graveyard ones included")
        void castingOneWithdrawsTheOtherOffers() {
            Shock shock = new Shock();
            Opt opt = new Opt();
            harness.setHand(player1, List.of(new InvokeCalamity(), shock));
            harness.setGraveyard(player1, List.of(opt));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(shock);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(offeredCardIds()).containsExactly(opt.getId());
        }

        @Test
        @DisplayName("After a spell is cast, the next is offered only within the mana value it left")
        @CardUsed({DayOfJudgment.class})
        void secondSpellMustFitWhatTheFirstLeft() {
            Divination divination = new Divination();
            DayOfJudgment dayOfJudgment = new DayOfJudgment();
            Opt opt = new Opt();
            harness.setGraveyard(player1, List.of(divination, dayOfJudgment, opt));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            assertThat(offeredCardIds()).contains(dayOfJudgment.getId());
            castOffered(divination);

            assertThat(offeredCardIds()).containsExactly(opt.getId());
        }

        @Test
        @DisplayName("No more than two spells are cast")
        void castsAtMostTwoSpells() {
            Opt first = new Opt();
            Opt second = new Opt();
            Opt third = new Opt();
            harness.setGraveyard(player1, List.of(first, second, third));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(first);
            castOffered(second);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                    .containsExactly(first.getId(), second.getId());
        }

        @Test
        @DisplayName("A creature the first spell's cost leaves with lethal damage may still be sacrificed for the second")
        @CardUsed({Fling.class, GoblinKing.class, RagingGoblin.class})
        void stateBasedActionsWaitUntilBothSpellsAreCast() {
            Permanent king = harness.addToBattlefieldAndReturn(player1, new GoblinKing());
            Permanent goblin = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
            goblin.setMarkedDamage(1);
            Fling first = new Fling();
            Fling second = new Fling();
            harness.setGraveyard(player1, List.of(first, second));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castFling(first, king);

            // CR 704.4: the 1/1 with 1 damage is ignored while Invoke Calamity resolves.
            harness.assertOnBattlefield(player1, "Raging Goblin");
            castFling(second, goblin);

            assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                    .containsExactly(first.getId(), second.getId());
        }

        private void castFling(Fling fling, Permanent sacrificed) {
            castOffered(fling);
            while (gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice choice) {
                harness.handlePermanentChosen(player1, choice.validIds().contains(sacrificed.getId())
                        && !choice.validIds().contains(player2.getId()) ? sacrificed.getId() : player2.getId());
            }
        }

        @Test
        @DisplayName("A card discarded to pay the first spell's cost may be cast from the graveyard as the second")
        @CardUsed({CatharticReunion.class})
        void cardDiscardedForTheFirstSpellMayBeCastSecond() {
            CatharticReunion reunion = new CatharticReunion();
            Shock shock = new Shock();
            Mountain mountain = new Mountain();
            harness.setHand(player1, List.of(new InvokeCalamity(), reunion, shock, mountain));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            // The only two cards left in hand are the discards, named unasked, and Shock is offered next.
            castOffered(reunion);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                    .contains("Shock");
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, player2.getId());
            int lifeBefore = gd.getLife(player2.getId());
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
        }
    }

    @Nested
    @DisplayName("Casting")
    class Casting {

        @Test
        @DisplayName("Spells cast from the hand and the graveyard are exiled instead of going to the graveyard")
        void spellsCastFromHandAndGraveyardAreExiledAfterward() {
            Shock shock = new Shock();
            Divination divination = new Divination();
            InvokeCalamity invokeCalamity = new InvokeCalamity();
            harness.setHand(player1, List.of(invokeCalamity, shock));
            harness.setGraveyard(player1, List.of(divination));
            addInvokeCalamityMana();

            harness.castInstant(player1, 0);
            harness.passBothPriorities();
            castOffered(shock);
            harness.handlePermanentChosen(player1, player2.getId());
            castOffered(divination);

            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .containsExactlyInAnyOrder(shock, divination, invokeCalamity);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock, divination);
        }

        @Test
        @DisplayName("Two sorceries with total mana value exactly 6 can both be cast")
        void castsTwoSorceriesWithTotalManaValueSix() {
            Divination first = new Divination();
            Divination second = new Divination();
            InvokeCalamity calamity = new InvokeCalamity();
            harness.setGraveyard(player1, List.of(first, second));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain(), new Mountain()));
            harness.castFromHand(player1, calamity, "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(first);
            castOffered(second);
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(calamity, first, second);
        }

        @Test
        @DisplayName("A sorcery is cast while Invoke Calamity resolves on an opponent's turn")
        void castsASorceryOnAnOpponentsTurn() {
            Divination divination = new Divination();
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.END_STEP);
            harness.setHand(player1, List.of(new InvokeCalamity()));
            harness.setGraveyard(player1, List.of(divination));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain()));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(divination);

            assertThat(gd.stack.getLast().getCard()).isSameAs(divination);
        }

        @Test
        @DisplayName("Choosing no spells still exiles Invoke Calamity")
        void mayCastNothing() {
            Shock shock = new Shock();
            InvokeCalamity calamity = new InvokeCalamity();
            harness.setGraveyard(player1, List.of(shock));
            harness.castFromHand(player1, calamity, "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, false);

            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(calamity);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shock);
        }

        @Test
        @DisplayName("A graveyard spell with no legal target stays in the graveyard")
        void graveyardSpellWithNoLegalTargetStays() {
            GiantGrowth growth = new GiantGrowth();
            InvokeCalamity invokeCalamity = new InvokeCalamity();
            harness.setGraveyard(player1, List.of(growth));
            harness.castFromHand(player1, invokeCalamity, "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(growth);
            declineRemainingOffers();

            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(invokeCalamity);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(growth);
        }

        @Test
        @DisplayName("A hand spell with no legal target stays in the hand")
        void handSpellWithNoLegalTargetStays() {
            GiantGrowth growth = new GiantGrowth();
            InvokeCalamity calamity = new InvokeCalamity();
            harness.setHand(player1, List.of(calamity, growth));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();
            castOffered(growth);

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(growth);
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(calamity);
        }

        @Test
        @DisplayName("A graveyard spell's mandatory discard cost is paid as it is cast")
        @CardUsed({CatharticReunion.class})
        void graveyardSpellPaysItsDiscardCost() {
            CatharticReunion reunion = new CatharticReunion();
            Mountain first = new Mountain();
            Mountain second = new Mountain();
            harness.setHand(player1, List.of(new InvokeCalamity(), first, second));
            harness.setGraveyard(player1, List.of(reunion));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();
            castOffered(reunion);

            // The only two cards in hand are the discards, named unasked.
            assertThat(gd.stack).anyMatch(entry -> entry.getCard() == reunion);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        }

        @Test
        @DisplayName("A spell with X in its mana cost is cast with X = 0")
        @CardUsed({Blaze.class})
        void xIsZero() {
            Blaze blaze = new Blaze();
            harness.setGraveyard(player1, List.of(blaze));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(blaze);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack.getLast().getXValue()).isZero();
        }

        @Test
        @DisplayName("An adventurer card in your hand may be cast as its instant Adventure")
        @CardUsed({BonecrusherGiant.class})
        void castsAnInstantAdventureFromHand() {
            BonecrusherGiant giant = new BonecrusherGiant();
            harness.setHand(player1, List.of(new InvokeCalamity(), giant));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(giant);
            harness.handlePermanentChosen(player1, player2.getId());
            int lifeBefore = gd.getLife(player2.getId());
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        }

        @Test
        @DisplayName("An adventurer card in your graveyard may be cast as its instant Adventure")
        @CardUsed({BonecrusherGiant.class})
        void castsAnInstantAdventureFromGraveyard() {
            BonecrusherGiant giant = new BonecrusherGiant();
            harness.setGraveyard(player1, List.of(giant));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(giant);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack.getLast().isCastWithAdventure()).isTrue();
            int lifeBefore = gd.getLife(player2.getId());
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        }

        @Test
        @DisplayName("A modal double-faced card in your hand may be cast as its instant back face")
        @CardUsed({FlamescrollCelebrant.class})
        void castsAnInstantBackFaceFromHand() {
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            harness.setHand(player1, List.of(new InvokeCalamity(), celebrant));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(celebrant);

            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Revel in Silence");
        }

        @Test
        @DisplayName("A back face cast from your hand resolves as that face, and the whole card is exiled")
        @CardUsed({FlamescrollCelebrant.class})
        void backFaceCastFromHandResolvesAndIsExiled() {
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            harness.setHand(player1, List.of(new InvokeCalamity(), celebrant));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();
            castOffered(celebrant);
            declineRemainingOffers();

            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Revel in Silence");
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId()))
                    .noneMatch(card -> card.getId().equals(celebrant.getId()));
            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .filteredOn(card -> card.getId().equals(celebrant.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Flamescroll Celebrant");
        }

        @Test
        @DisplayName("A targeted back face cast from your hand takes its target, and the whole card is exiled")
        @CardUsed({AugmenterPugilist.class, GrizzlyBears.class})
        void targetedBackFaceCastFromHand() {
            AugmenterPugilist pugilist = new AugmenterPugilist();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new InvokeCalamity(), pugilist));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(pugilist);
            harness.handlePermanentChosen(player1, bears.getId());

            StackEntry equation = gd.stack.getLast();
            assertThat(equation.getCard().getName()).isEqualTo("Echoing Equation");
            assertThat(equation.getTargetId()).isEqualTo(bears.getId());

            declineRemainingOffers();
            harness.passBothPriorities();

            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .filteredOn(card -> card.getId().equals(pugilist.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Augmenter Pugilist");
        }

        @Test
        @DisplayName("A back face from your hand with no legal target stays in the hand as the whole card")
        @CardUsed({AugmenterPugilist.class})
        void backFaceWithNoLegalTargetStaysInHandAsTheCard() {
            AugmenterPugilist pugilist = new AugmenterPugilist();
            harness.setHand(player1, List.of(new InvokeCalamity(), pugilist));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(pugilist);
            declineRemainingOffers();

            assertThat(gd.playerHands.get(player1.getId())).singleElement().isSameAs(pugilist);
        }

        @Test
        @DisplayName("A modal double-faced card in your graveyard may be cast as its instant back face")
        @CardUsed({FlamescrollCelebrant.class})
        void castsAnInstantBackFaceFromGraveyard() {
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            harness.setGraveyard(player1, List.of(celebrant));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(celebrant);

            StackEntry revel = gd.stack.getLast();
            assertThat(revel.getCard().getName()).isEqualTo("Revel in Silence");
            assertThat(revel.getCard().getId()).isEqualTo(celebrant.getId());
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(celebrant);
        }

        @Test
        @DisplayName("A back face cast from your graveyard resolves as that face, and the whole card is exiled")
        @CardUsed({FlamescrollCelebrant.class, GrizzlyBears.class})
        void backFaceCastFromGraveyardResolvesAndIsExiled() {
            FlamescrollCelebrant celebrant = new FlamescrollCelebrant();
            harness.setGraveyard(player1, List.of(celebrant));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(celebrant);
            declineRemainingOffers();

            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player1.getId()))
                    .noneMatch(card -> card.getId().equals(celebrant.getId()));
            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .filteredOn(card -> card.getId().equals(celebrant.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Flamescroll Celebrant");
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new GrizzlyBears()));
            harness.addMana(player2, ManaColor.GREEN, 2);
            assertThatThrownBy(() -> harness.castCreature(player2, 0)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("A targeted back face cast from your graveyard takes its target, and the whole card is exiled")
        @CardUsed({AugmenterPugilist.class, GrizzlyBears.class})
        void targetedBackFaceCastFromGraveyard() {
            AugmenterPugilist pugilist = new AugmenterPugilist();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setGraveyard(player1, List.of(pugilist));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(pugilist);
            harness.handlePermanentChosen(player1, bears.getId());

            StackEntry equation = gd.stack.getLast();
            assertThat(equation.getCard().getName()).isEqualTo("Echoing Equation");
            assertThat(equation.getTargetId()).isEqualTo(bears.getId());

            declineRemainingOffers();
            harness.passBothPriorities();

            assertThat(gd.getPlayerExiledCards(player1.getId()))
                    .filteredOn(card -> card.getId().equals(pugilist.getId()))
                    .extracting(Card::getName)
                    .containsExactly("Augmenter Pugilist");
        }

        @Test
        @DisplayName("A creature card is not offered")
        @CardUsed({GrizzlyBears.class})
        void creatureCardIsNotOffered() {
            harness.setHand(player1, List.of(new InvokeCalamity(), new GrizzlyBears()));
            harness.setGraveyard(player1, List.of(new GrizzlyBears()));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            assertThat(gd.pendingMayAbilities).isEmpty();
        }
    }

    @Nested
    @DisplayName("A graveyard cast that fails doesn't use up a spell")
    class FailedGraveyardCast {

        @Test
        @DisplayName("A spell with no legal target leaves the round's other offers and both spells")
        void noLegalTargetKeepsTheOtherOffers() {
            Opt opt = new Opt();
            Shock shock = new Shock();
            GiantGrowth growth = new GiantGrowth();
            harness.setGraveyard(player1, List.of(opt, shock, growth));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(growth);
            assertThat(offeredCardIds()).containsExactlyInAnyOrder(opt.getId(), shock.getId());
            castOffered(shock);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(offeredCardIds()).containsExactlyInAnyOrder(opt.getId(), growth.getId());
        }

        @Test
        @DisplayName("A spell whose additional cost can't be paid leaves the round's other offers and both spells")
        @CardUsed({CatharticReunion.class})
        void unpayableAdditionalCostKeepsTheOtherOffers() {
            Opt opt = new Opt();
            Shock shock = new Shock();
            CatharticReunion reunion = new CatharticReunion();
            harness.setHand(player1, List.of(new InvokeCalamity()));
            harness.setGraveyard(player1, List.of(opt, shock, reunion));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(reunion);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(reunion);
            assertThat(offeredCardIds()).containsExactlyInAnyOrder(opt.getId(), shock.getId());
            castOffered(shock);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(offeredCardIds()).contains(opt.getId());
        }

        @Test
        @DisplayName("A spell whose target is gone as it is chosen leaves the round's other offers and both spells")
        void targetNoLongerValidKeepsTheOtherOffers() {
            Opt opt = new Opt();
            Shock shock = new Shock();
            harness.setGraveyard(player1, List.of(opt, shock));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(shock);
            gd.playerBattlefields.get(player2.getId()).remove(bears);
            harness.handlePermanentChosen(player1, bears.getId());
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
            assertThat(gd.proposedCastOfferRounds).doesNotContainKey(shock.getId());
            assertThat(offeredCardIds()).containsExactly(opt.getId());
            castOffered(opt);

            assertThat(offeredCardIds()).containsExactly(shock.getId());
        }
    }

    @Nested
    @DisplayName("A hand cast that fails doesn't use up a spell")
    class FailedHandCast {

        @Test
        @DisplayName("A spell with no legal target leaves the round's other offers and both spells")
        void noLegalTargetKeepsTheOtherOffers() {
            GiantGrowth growth = new GiantGrowth();
            Shock shock = new Shock();
            Opt opt = new Opt();
            harness.setHand(player1, List.of(new InvokeCalamity(), growth, shock, opt));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(growth);
            assertThat(offeredCardIds()).containsExactlyInAnyOrder(shock.getId(), opt.getId());
            castOffered(shock);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(offeredCardIds()).contains(opt.getId());
        }

        @Test
        @DisplayName("A spell whose target is gone as it is chosen leaves the round's other offers and both spells")
        @CardUsed({Divination.class})
        void targetNoLongerValidKeepsTheOtherOffers() {
            Shock shock = new Shock();
            Opt opt = new Opt();
            Divination divination = new Divination();
            harness.setHand(player1, List.of(new InvokeCalamity(), shock, opt, divination));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(shock);
            gd.playerBattlefields.get(player2.getId()).remove(bears);
            harness.handlePermanentChosen(player1, bears.getId());
            assertThat(offeredCardIds()).containsExactlyInAnyOrder(opt.getId(), divination.getId());
            castOffered(opt);

            assertThat(offeredCardIds()).contains(divination.getId());
        }

        @Test
        @DisplayName("A spell whose target is gone as it is chosen stays in its owner's hand")
        void targetNoLongerValidStaysInHand() {
            Shock shock = new Shock();
            InvokeCalamity calamity = new InvokeCalamity();
            harness.setHand(player1, List.of(calamity, shock));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(shock);
            gd.playerBattlefields.get(player2.getId()).remove(bears);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(calamity);
            assertThat(gd.proposedCastOfferRounds).doesNotContainKey(shock.getId());
        }

        @Test
        @DisplayName("A spell that can't be given every target it takes stays in its owner's hand")
        @CardUsed({Decimate.class, Ornithopter.class})
        void missingTargetGroupStaysInHand() {
            Decimate decimate = new Decimate();
            InvokeCalamity calamity = new InvokeCalamity();
            harness.setHand(player1, List.of(calamity, decimate));
            harness.addToBattlefield(player2, new Ornithopter());
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(decimate);

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(decimate);
            assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(calamity);
            assertThat(gd.proposedCastOfferRounds).doesNotContainKey(decimate.getId());
        }
    }

    @Nested
    @DisplayName("Split cards")
    class SplitCards {

        @Test
        @DisplayName("A split card counts only the half cast against the total")
        @CardUsed({FireIce.class})
        void splitCardCountsTheHalfCast() {
            FireIce fireIce = new FireIce();
            Divination divination = new Divination();
            harness.setGraveyard(player1, List.of(fireIce, divination));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain()));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(divination);

            assertThat(offeredCardIds()).containsExactly(fireIce.getId());
        }

        @Test
        @DisplayName("A graveyard split card is cast only as a half that fits what is left")
        @CardUsed({WearTear.class, Tidings.class, AngelicChorus.class})
        void graveyardSplitCardCastsOnlyAHalfThatFits() {
            WearTear wearTear = new WearTear();
            Tidings tidings = new Tidings();
            harness.addToBattlefield(player2, new AngelicChorus());
            UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
            harness.setGraveyard(player1, List.of(wearTear, tidings));
            harness.setLibrary(player1, List.of(new Mountain(), new Mountain(), new Mountain(), new Mountain()));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(tidings);
            castOffered(wearTear);

            // Tear is the only half that fits, so it is cast without a choice of half.
            harness.handlePermanentChosen(player1, chorusId);

            StackEntry tear = gd.stack.getLast();
            assertThat(tear.getCard().getName()).isEqualTo("Tear");
            assertThat(tear.getTargetId()).isEqualTo(chorusId);
            harness.passBothPriorities();
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Angelic Chorus");
            assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId)
                    .contains(wearTear.getId(), tidings.getId());
        }

        @Test
        @DisplayName("A split card with fuse in the graveyard is offered only its halves")
        @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
        void graveyardFuseCardOffersOnlyItsHalves() {
            WearTear wearTear = new WearTear();
            harness.addToBattlefield(player2, new FountainOfYouth());
            harness.addToBattlefield(player2, new AngelicChorus());
            harness.setGraveyard(player1, List.of(wearTear));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();

            castOffered(wearTear);

            assertThat(halfOptions()).containsExactly(WEAR, TEAR);
        }

        @Test
        @DisplayName("A split card with fuse in the hand can be cast fused, exiled after it resolves")
        @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
        void handFuseCardCanBeFused() {
            WearTear wearTear = new WearTear();
            harness.addToBattlefield(player2, new FountainOfYouth());
            harness.addToBattlefield(player2, new AngelicChorus());
            UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");
            UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
            harness.setHand(player1, List.of(new InvokeCalamity(), wearTear));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(wearTear);

            assertThat(halfOptions()).containsExactly(WEAR, TEAR, FUSE);
            harness.handleListChoice(player1, FUSE);
            harness.handlePermanentChosen(player1, fountainId);
            harness.handlePermanentChosen(player1, chorusId);
            assertThat(gd.stack.getLast().getTargetIds()).containsExactly(fountainId, chorusId);
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Fountain of Youth");
            harness.assertNotOnBattlefield(player2, "Angelic Chorus");
            assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).contains(wearTear.getId());
        }

        @Test
        @DisplayName("A split card cast second may cost only what the first spell left")
        @CardUsed({WearTear.class, Tidings.class, FountainOfYouth.class, AngelicChorus.class})
        void laterSplitCardMayCostOnlyWhatIsLeft() {
            WearTear wearTear = new WearTear();
            Tidings tidings = new Tidings();
            harness.addToBattlefield(player2, new FountainOfYouth());
            Permanent chorus = harness.addToBattlefieldAndReturn(player2, new AngelicChorus());
            harness.setHand(player1, List.of(new InvokeCalamity(), wearTear));
            harness.setGraveyard(player1, List.of(tidings));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(tidings);
            castOffered(wearTear);
            // Only Tear fits what is left, so it is cast without a half question, asking only its target.
            harness.handlePermanentChosen(player1, chorus.getId());

            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Tear");
        }

        @Test
        @DisplayName("A spell declined spends nothing of the total")
        @CardUsed({WearTear.class, Tidings.class, FountainOfYouth.class, AngelicChorus.class})
        void declinedSpellSpendsNothing() {
            WearTear wearTear = new WearTear();
            Tidings tidings = new Tidings();
            harness.addToBattlefield(player2, new FountainOfYouth());
            harness.addToBattlefield(player2, new AngelicChorus());
            harness.setHand(player1, List.of(new InvokeCalamity(), wearTear));
            harness.setGraveyard(player1, List.of(tidings));
            addInvokeCalamityMana();
            harness.castInstant(player1, 0);
            harness.passBothPriorities();

            castOffered(wearTear);

            assertThat(halfOptions()).containsExactly(WEAR, TEAR, FUSE);
        }

        @Test
        @DisplayName("Fire cast from the graveyard may deal all its damage to one target")
        @CardUsed({FireIce.class})
        void fireDealsAllDamageToOneTarget() {
            FireIce fireIce = new FireIce();
            harness.setGraveyard(player1, List.of(fireIce));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(fireIce);
            int lifeBefore = gd.getLife(player2.getId());

            // Ice has no permanent to tap, so Fire is cast without a half question, its targets chosen with the
            // division (CR 601.2c, 601.2d).
            harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        }

        @Test
        @DisplayName("Fire cast from the graveyard may divide its damage between two targets")
        @CardUsed({FireIce.class})
        void fireDividesDamageBetweenTwoTargets() {
            FireIce fireIce = new FireIce();
            harness.setGraveyard(player1, List.of(fireIce));
            harness.castFromHand(player1, new InvokeCalamity(), "{1}{R}{R}{R}{R}");
            harness.passBothPriorities();
            castOffered(fireIce);
            int ownLifeBefore = gd.getLife(player1.getId());
            int opponentLifeBefore = gd.getLife(player2.getId());

            // Two targets for 2 damage: each is dealt 1, the only division (CR 601.2d).
            harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), player1.getId()));
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore - 1);
            assertThat(gd.getLife(player1.getId())).isEqualTo(ownLifeBefore - 1);
        }
    }

    /** The cards of the pending "cast it without paying its mana cost?" offers. */
    private List<UUID> offeredCardIds() {
        return gd.pendingMayAbilities.stream().map(PendingMayAbility::sourceCard).map(Card::getId).toList();
    }

    /** Declines the offers ahead of {@code card}'s, then accepts it. */
    private void castOffered(Card card) {
        assertThat(offeredCardIds()).contains(card.getId());
        while (!gd.pendingMayAbilities.getFirst().sourceCard().getId().equals(card.getId())) {
            harness.handleMayAbilityChosen(player1, false);
        }
        harness.handleMayAbilityChosen(player1, true);
    }

    private void declineRemainingOffers() {
        while (!gd.pendingMayAbilities.isEmpty()) {
            harness.handleMayAbilityChosen(player1, false);
        }
    }

    private List<String> halfOptions() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options();
    }

    private void addInvokeCalamityMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 4);
    }
}
