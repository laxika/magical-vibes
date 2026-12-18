package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.cards.i.IcefallRegent;
import com.github.laxika.magicalvibes.cards.a.AvatarOfMight;
import com.github.laxika.magicalvibes.cards.b.BitterTriumph;
import com.github.laxika.magicalvibes.cards.b.BogslithersEmbrace;
import com.github.laxika.magicalvibes.cards.b.BoneShards;
import com.github.laxika.magicalvibes.cards.b.BorrowedGrace;
import com.github.laxika.magicalvibes.cards.c.CollectiveBrutality;
import com.github.laxika.magicalvibes.cards.c.CollectiveEffort;
import com.github.laxika.magicalvibes.cards.e.EatenAlive;
import com.github.laxika.magicalvibes.cards.f.FeedTheCycle;
import com.github.laxika.magicalvibes.cards.f.FinalPayment;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.l.LightningAxe;
import com.github.laxika.magicalvibes.cards.m.MinionMissile;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulsOfTheLost;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.d.Decompose;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HazoretsUndyingFury.class, AvatarOfMight.class, BorrowedGrace.class, CollectiveBrutality.class,
        CollectiveEffort.class, Forest.class, GloriousAnthem.class, GrizzlyBears.class, HollowOne.class, Plains.class, Shock.class,
        InvasionOfZendikar.class, BoneShards.class, MinionMissile.class, SoulsOfTheLost.class,
        FinalPayment.class, BitterTriumph.class, EatenAlive.class, LightningAxe.class, BogslithersEmbrace.class, FeedTheCycle.class,
        ThaliaGuardianOfThraben.class})
class HazoretsUndyingFuryTest extends BaseCardTest {

    @Nested
    @CardUsed({HazoretsUndyingFury.class, AvatarOfMight.class, BorrowedGrace.class, CollectiveBrutality.class,
            CollectiveEffort.class, Forest.class, GloriousAnthem.class, GrizzlyBears.class, HollowOne.class, Shock.class,
            InvasionOfZendikar.class, BoneShards.class, MinionMissile.class, SoulsOfTheLost.class,
        FinalPayment.class, BitterTriumph.class, EatenAlive.class, LightningAxe.class, BogslithersEmbrace.class, FeedTheCycle.class,
        ThaliaGuardianOfThraben.class})
    @DisplayName("Shuffle, exile the top four, may cast spells with mana value 5 or less")
    class ExileAndCast {

        @Test
        @DisplayName("Exiles exactly the top four cards of the library")
        void exilesTopFourCards() {
            // All lands: nothing castable, so no cast interaction — clean count assertion.
            cast(List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));

            assertThat(gd.exiledCards).hasSize(4);
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("Offers only exiled spells with mana value 5 or less; lands and pricier spells stay exiled")
        void onlyOffersSpellsManaValueFiveOrLess() {
            Shock shock = new Shock();               // instant, MV 1
            GrizzlyBears bears = new GrizzlyBears();  // creature, MV 2
            AvatarOfMight avatar = new AvatarOfMight(); // creature, MV 8
            Forest forest = new Forest();            // land, not a spell

            cast(List.of(shock, bears, avatar, forest));

            PendingInteraction.ImprovisationCapstoneCastChoice interaction =
                    (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
            assertThat(interaction.validCardIds()).contains(shock.getId(), bears.getId());
            assertThat(interaction.validCardIds()).doesNotContain(avatar.getId(), forest.getId());
        }

        @Test
        @DisplayName("Choosing an exiled spell casts it without paying its mana cost")
        void castsChosenSpellWithoutPaying() {
            Shock shock = new Shock();
            harness.addToBattlefield(player2, new GrizzlyBears());

            cast(List.of(shock));

            harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
            UUID bearId = harness.getPermanentId(player2, "Grizzly Bears");
            harness.handlePermanentChosen(player1, bearId);

            assertThat(gd.stack.stream().anyMatch(e -> e.getCard().getName().equals("Shock"))).isTrue();
        }

        @Test
        @DisplayName("Chooses a targeted modal spell mode before casting it for free")
        void choosesModalSpellModeAndTargetBeforeFreeCast() {
            CollectiveBrutality brutality = new CollectiveBrutality();
            harness.setHand(player2, List.of(new Shock()));

            cast(List.of(brutality));

            harness.handleMultipleCardsChosen(player1, List.of(brutality.getId()));
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

            harness.handleListChoice(player1,
                    "Target opponent reveals their hand. You choose an instant or sorcery card from it. "
                            + "That player discards that card");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.passBothPriorities();

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.RevealedHandChoice.class);
            harness.handleCardChosen(player1, 0);

            harness.assertInGraveyard(player2, "Shock");
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A battle card with mana value 5 or less is offered: it is a spell like any other permanent card")
        void offersABattleSpell() {
            InvasionOfZendikar invasion = new InvasionOfZendikar(); // battle, MV 4

            cast(List.of(invasion, new Forest()));

            PendingInteraction.ImprovisationCapstoneCastChoice interaction =
                    (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
            assertThat(interaction.validCardIds()).containsExactly(invasion.getId());
        }

        @Test
        @DisplayName("With no castable spells among the exiled cards, resolution finishes without a cast choice")
        void noCastableSpellsFinishesWithoutInteraction() {
            cast(List.of(new Forest(), new Forest()));

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.exiledCards).hasSize(2);
        }

        @Test
        void mayDeclineAllSpellsAndLeaveThemExiled() {
            HollowOne hollowOne = new HollowOne();
            cast(List.of(hollowOne));

            harness.handleMultipleCardsChosen(player1, List.of());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.findExiledCard(hollowOne.getId())).isNotNull();
            harness.assertNotOnBattlefield(player1, "Hollow One");
        }

        @Test
        void castsMultipleManaValueFiveSpellsWithoutATotalManaValueLimit() {
            HollowOne first = new HollowOne();
            HollowOne second = new HollowOne();
            cast(List.of(first, second));

            harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
            harness.passBothPriorities();
            harness.passBothPriorities();

            assertThat(countPermanents(player1, "Hollow One")).isEqualTo(2);
            assertThat(gd.findExiledCard(first.getId())).isNull();
            assertThat(gd.findExiledCard(second.getId())).isNull();
        }

        @Test
        @DisplayName("A free Collective Brutality may choose another mode, discarding a card for escalate")
        void mayPayEscalateToChooseAnotherModeOfAFreeSpell() {
            CollectiveBrutality brutality = new CollectiveBrutality();
            harness.setHand(player2, List.of(new Shock()));
            cast(List.of(brutality));
            harness.setHand(player1, List.of(new Forest()));

            harness.handleMultipleCardsChosen(player1, List.of(brutality.getId()));
            harness.handleListChoice(player1,
                    "Target opponent reveals their hand. You choose an instant or sorcery card from it. "
                            + "That player discards that card");

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
            PendingInteraction.ColorChoice modes =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(modes.options()).contains("Target opponent loses 2 life and you gain 2 life");

            harness.handleListChoice(player1, "Target opponent loses 2 life and you gain 2 life");
            harness.handlePermanentChosen(player1, player2.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            // Escalate is paid after targets are chosen: the Forest, the only card to discard, pays for the second
            // mode unasked.
            harness.assertInGraveyard(player1, "Forest");
            assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Collective Brutality"));

            int p1Life = gd.getLife(player1.getId());
            int p2Life = gd.getLife(player2.getId());
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);

            harness.assertInGraveyard(player2, "Shock");
            assertThat(gd.getLife(player2.getId())).isEqualTo(p2Life - 2);
            assertThat(gd.getLife(player1.getId())).isEqualTo(p1Life + 2);
        }

        @Test
        void paysEscalateManaFromPoolForAnotherModeOfAFreeSpell() {
            BorrowedGrace grace = new BorrowedGrace();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(grace));
            gd.playerManaPools.get(player1.getId()).clear();
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.handleMultipleCardsChosen(player1, List.of(grace.getId()));
            harness.handleListChoice(player1, "Creatures you control get +2/+0 until end of turn");
            harness.handleListChoice(player1, "Creatures you control get +0/+2 until end of turn");

            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
        }

        @Test
        @CardUsed({Decompose.class, Island.class})
        @DisplayName("A taxed free spell chooses its graveyard card targets before its tax is asked")
        void taxedFreeSpellChoosesItsGraveyardTargetsBeforeItsTax() {
            Decompose decompose = new Decompose();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            cast(List.of(decompose));

            harness.handleMultipleCardsChosen(player1, List.of(decompose.getId()));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
            harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(island));
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).anySatisfy(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(decompose.getId());
                assertThat(entry.getTargetCardIds()).containsExactly(bears.getId());
            });
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @CardUsed({Decompose.class, Island.class})
        @DisplayName("Declining a free spell's tax after its graveyard card targets leaves it uncast in exile")
        void decliningTheTaxAfterTheGraveyardTargetsLeavesTheSpellUncast() {
            Decompose decompose = new Decompose();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player1, new Island());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            cast(List.of(decompose));

            harness.handleMultipleCardsChosen(player1, List.of(decompose.getId()));
            harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(decompose.getId()));
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(decompose);
            assertThat(gd.playerGraveyards.get(player2.getId())).contains(bears);
        }

        @Test
        @CardUsed({Decompose.class, Island.class})
        @DisplayName("Declining a free spell's payment after its graveyard card targets logs that it isn't cast, not that it can't be")
        void decliningTheTaxAfterTheGraveyardTargetsLogsNoDeclinedCast() {
            Decompose decompose = new Decompose();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addToBattlefield(player1, new Island());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            cast(List.of(decompose));

            harness.handleMultipleCardsChosen(player1, List.of(decompose.getId()));
            harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                    .contains("Decompose isn't cast. It stays in exile.")
                    .noneMatch(line -> line.contains("declines") || line.contains("can't be"));
        }

        @Test
        @DisplayName("A free spell's cost increase is paid once, not again with its escalate mana")
        void paysCostIncreaseOnceWithEscalateManaOfAFreeSpell() {
            BorrowedGrace grace = new BorrowedGrace();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            cast(List.of(grace));
            gd.playerManaPools.get(player1.getId()).clear();
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.handleMultipleCardsChosen(player1, List.of(grace.getId()));
            harness.handleListChoice(player1, "Creatures you control get +2/+0 until end of turn");
            harness.handleListChoice(player1, "Creatures you control get +0/+2 until end of turn");

            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(4);
        }

        @Test
        void castsOneModeOfAFreeSpellWhenEscalateManaIsUnaffordable() {
            BorrowedGrace grace = new BorrowedGrace();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(grace));
            gd.playerManaPools.get(player1.getId()).clear();
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.handleMultipleCardsChosen(player1, List.of(grace.getId()));
            harness.handleListChoice(player1, "Creatures you control get +2/+0 until end of turn");

            assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Borrowed Grace"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
            harness.passBothPriorities();
            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        }

        @Test
        @DisplayName("A free Collective Effort taps a creature for escalate after its targets are chosen")
        void tapsCreaturesForEscalateAfterChoosingTargetsOfAFreeSpell() {
            CollectiveEffort effort = new CollectiveEffort();
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent anthem = harness.addToBattlefieldAndReturn(player2, new GloriousAnthem());
            cast(List.of(effort));

            harness.handleMultipleCardsChosen(player1, List.of(effort.getId()));
            harness.handleListChoice(player1, "Destroy target enchantment");
            harness.handleListChoice(player1, "Put a +1/+1 counter on each creature target player controls");
            harness.handlePermanentChosen(player1, anthem.getId());
            harness.handlePermanentChosen(player1, player1.getId());

            // The only untapped creature pays escalate for the second mode unasked.
            assertThat(bears.isTapped()).isTrue();

            harness.passBothPriorities();
            harness.assertInGraveyard(player2, "Glorious Anthem");
            assertThat(bears.getPlusOnePlusOneCounters()).isEqualTo(1);
        }

        @Test
        void cannotChooseMoreModesThanEscalatePaymentsAvailable() {
            CollectiveBrutality brutality = new CollectiveBrutality();
            harness.setHand(player2, List.of(new Shock()));
            cast(List.of(brutality));

            harness.handleMultipleCardsChosen(player1, List.of(brutality.getId()));
            harness.handleListChoice(player1, "Target opponent loses 2 life and you gain 2 life");

            // An empty hand can't pay escalate, so the single mode is cast straight away.
            assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.ColorChoice.class);
            harness.handlePermanentChosen(player1, player2.getId());
            assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Collective Brutality"));
        }

        @Test
        @DisplayName("A free Eaten Alive asks whether to sacrifice a creature or pay {3}{B} before its target, then pays the sacrifice chosen")
        void freeEatenAliveOffersBothAlternatives() {
            EatenAlive eaten = new EatenAlive();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(eaten));
            harness.addMana(player1, ManaColor.BLACK, 4);

            harness.handleMultipleCardsChosen(player1, List.of(eaten.getId()));

            PendingInteraction.ColorChoice choice =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(choice.options()).containsExactly("Sacrifice a creature", "Pay {3}{B}");
            harness.handleListChoice(player1, "Sacrifice a creature");
            harness.handlePermanentChosen(player1, target.getId());
            harness.handlePermanentChosen(player1, fodder.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == eaten);
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("A free Lightning Axe asks whether to discard or pay {5} before its target, then pays the mana chosen from the pool")
        void freeLightningAxePaysTheChosenMana() {
            LightningAxe axe = new LightningAxe();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            cast(List.of(axe));
            Forest kept = new Forest();
            harness.setHand(player1, List.of(kept));
            harness.addMana(player1, ManaColor.RED, 5);

            harness.handleMultipleCardsChosen(player1, List.of(axe.getId()));

            PendingInteraction.ColorChoice choice =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(choice.options()).containsExactly("Discard a card", "Pay {5}");
            harness.handleListChoice(player1, "Pay {5}");
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == axe);
        }

        @Test
        @DisplayName("A free Bogslither's Embrace asks whether to blight or pay {3} before its target, then blights the creature chosen")
        void freeBogslithersEmbraceBlightsTheChosenCreature() {
            BogslithersEmbrace embrace = new BogslithersEmbrace();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent blighted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(embrace));
            harness.addMana(player1, ManaColor.BLACK, 3);

            harness.handleMultipleCardsChosen(player1, List.of(embrace.getId()));

            PendingInteraction.ColorChoice choice =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(choice.options()).containsExactly("Put counters on a creature you control", "Pay {3}");
            harness.handleListChoice(player1, "Put counters on a creature you control");
            harness.handlePermanentChosen(player1, target.getId());
            // The only creature its caster controls gets the counters unasked.

            assertThat(blighted.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == embrace);
        }

        @Test
        @DisplayName("A free Feed the Cycle pays {B} unasked: foraging has no free-cast prompt")
        void freeFeedTheCyclePaysItsManaAlternative() {
            FeedTheCycle feed = new FeedTheCycle();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            cast(List.of(feed));
            harness.addMana(player1, ManaColor.BLACK, 1);

            harness.handleMultipleCardsChosen(player1, List.of(feed.getId()));
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            assertThat(gd.stack).anyMatch(e -> e.getCard() == feed);
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("A free Bone Shards asks whether to discard or sacrifice before its target, then pays the sacrifice chosen")
        void freeBoneShardsPaysTheChosenSacrifice() {
            BoneShards shards = new BoneShards();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(shards));
            Forest kept = new Forest();
            harness.setHand(player1, List.of(kept));

            harness.handleMultipleCardsChosen(player1, List.of(shards.getId()));

            PendingInteraction.ColorChoice payment =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(payment.options()).containsExactly("Discard a card", "Sacrifice a creature");
            harness.handleListChoice(player1, "Sacrifice a creature");
            harness.handlePermanentChosen(player1, target.getId());
            harness.handlePermanentChosen(player1, fodder.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == shards);
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("A free Minion Missile with an empty hand sacrifices a creature for its additional cost")
        void freeMinionMissileSacrificesWithAnEmptyHand() {
            MinionMissile missile = new MinionMissile();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(missile));
            harness.setHand(player1, List.of());

            harness.handleMultipleCardsChosen(player1, List.of(missile.getId()));
            harness.handlePermanentChosen(player1, target.getId());

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
            harness.handlePermanentChosen(player1, fodder.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == missile);
        }

        @Test
        @DisplayName("A free Final Payment asks whether to pay 5 life or sacrifice before its target, then pays the sacrifice chosen")
        void freeFinalPaymentOffersBothAlternatives() {
            FinalPayment payment = new FinalPayment();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            cast(List.of(payment));

            harness.handleMultipleCardsChosen(player1, List.of(payment.getId()));

            PendingInteraction.ColorChoice choice =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(choice.options()).containsExactly("Pay 5 life", "Sacrifice a creature or enchantment");
            harness.handleListChoice(player1, "Sacrifice a creature or enchantment");
            harness.handlePermanentChosen(player1, target.getId());
            harness.handlePermanentChosen(player1, fodder.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
            harness.assertLife(player1, 20);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == payment);
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("A free Final Payment with nothing to sacrifice pays 5 life unasked")
        void freeFinalPaymentPaysLifeWithNothingToSacrifice() {
            FinalPayment payment = new FinalPayment();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            cast(List.of(payment));

            harness.handleMultipleCardsChosen(player1, List.of(payment.getId()));
            harness.handlePermanentChosen(player1, target.getId());

            harness.assertLife(player1, 15);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == payment);
        }

        @Test
        @DisplayName("A free Bitter Triumph asks whether to discard or pay 3 life before its target, then pays the life chosen")
        void freeBitterTriumphPaysTheChosenLife() {
            BitterTriumph triumph = new BitterTriumph();
            Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            cast(List.of(triumph));
            Forest kept = new Forest();
            harness.setHand(player1, List.of(kept));

            harness.handleMultipleCardsChosen(player1, List.of(triumph.getId()));

            PendingInteraction.ColorChoice choice =
                    (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
            assertThat(choice.options()).containsExactly("Discard a card", "Pay 3 life");
            harness.handleListChoice(player1, "Pay 3 life");
            harness.handlePermanentChosen(player1, target.getId());

            harness.assertLife(player1, 17);
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.stack).anyMatch(e -> e.getCard() == triumph);
        }

        @Test
        @DisplayName("A free Souls of the Lost with nothing to sacrifice discards a card for its additional cost")
        void freeSoulsOfTheLostDiscardsWithNothingToSacrifice() {
            SoulsOfTheLost souls = new SoulsOfTheLost();
            cast(List.of(souls));
            Forest discarded = new Forest();
            harness.setHand(player1, List.of(discarded));

            harness.handleMultipleCardsChosen(player1, List.of(souls.getId()));

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.stack).anyMatch(e -> e.getCard() == souls);
        }
    }

    @Nested
    @CardUsed({HazoretsUndyingFury.class, Forest.class, Plains.class, Shock.class})
    @DisplayName("Lands you control don't untap during your next untap step")
    class LandsDontUntap {

        @Test
        @DisplayName("Marks each of the controller's lands to skip their next untap")
        void marksControllerLands() {
            Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
            plains.tap();

            cast(List.of(new Forest(), new Forest()));
            harness.performUntapStep(player1);

            assertThat(plains.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Land lock is applied even while the free-cast choice is still pending")
        void landLockAppliedWithPendingCastChoice() {
            Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
            plains.tap();

            cast(List.of(new Shock()));

            assertThat(gd.interaction.activeInteraction())
                    .isInstanceOf(PendingInteraction.ImprovisationCapstoneCastChoice.class);
            assertThat(gd.nextUntapStepRestrictions(player1.getId())).hasSize(1);
        }

        @Test
        @DisplayName("Controller's lands stay tapped through their next untap step")
        void landsStayTappedNextUntapStep() {
            Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
            plains.tap();

            // Six lands so four are exiled and the library still has cards to draw when the turn
            // advances back around to player1 (drawing from an empty library would end the game).
            cast(List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));

            // player1's turn -> player2's untap -> player1's next untap
            advanceToNextTurn(player1);
            advanceToNextTurn(player2);

            assertThat(plains.isTapped()).isTrue();
        }

        @Test
        @DisplayName("Opponent's lands are unaffected")
        void opponentLandsUnaffected() {
            Permanent opponentPlains = harness.addToBattlefieldAndReturn(player2, new Plains());
            opponentPlains.tap();

            cast(List.of(new Forest(), new Forest()));
            harness.performUntapStep(player2);

            assertThat(opponentPlains.isTapped()).isFalse();
        }

        @Test
        void landsEnteringAfterResolutionAlsoStayTapped() {
            cast(List.of(new Forest()));
            Permanent laterLand = harness.addToBattlefieldAndReturn(player1, new Plains());
            laterLand.tap();

            harness.performUntapStep(player2);
            harness.performUntapStep(player1);

            assertThat(laterLand.isTapped()).isTrue();
        }

        @Test
        void landGivenToOpponentMayUntapDuringOpponentsStep() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
            land.tap();
            cast(List.of(new Forest()));
            gd.playerBattlefields.get(player1.getId()).remove(land);
            gd.playerBattlefields.get(player2.getId()).add(land);

            harness.performUntapStep(player2);

            assertThat(land.isTapped()).isFalse();
        }

        @Test
        void untapRestrictionExpiresAfterOneControllerUntapStep() {
            Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
            land.tap();
            cast(List.of(new Forest()));

            harness.performUntapStep(player1);
            assertThat(land.isTapped()).isTrue();
            harness.performUntapStep(player1);
            assertThat(land.isTapped()).isFalse();
        }
    }

    @Test
    @CardUsed({IcefallRegent.class})
    @DisplayName("An exiled spell that can't pay Icefall Regent's tax is logged once as not cast")
    void unpayableTaxIsLoggedOnce() {
        Permanent regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent());
        Shock shock = new Shock();

        cast(List.of(shock));
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .filteredOn(line -> line.contains("can't be cast") || line.contains("isn't cast")
                        || line.contains("declines"))
                .containsExactly("Shock isn't cast. It stays in exile.");
    }

    private void cast(List<Card> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new HazoretsUndyingFury()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        Player nextPlayer = currentActivePlayer == player1 ? player2 : player1;
        harness.passUntil(nextPlayer, TurnStep.UPKEEP);
    }
}
