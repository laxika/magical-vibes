package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.s.SigardaHostOfHerons;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.h.HeightenedAwareness;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.cards.f.FranticScapegoat;
import com.github.laxika.magicalvibes.cards.a.AuthorityOfTheConsuls;
import com.github.laxika.magicalvibes.cards.a.ArchelosLagoonMystic;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.DarksteelMyr;
import com.github.laxika.magicalvibes.cards.d.DelverOfSecrets;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.cards.r.RealityIsMineToControl;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.cards.a.Archnemesis;
import com.github.laxika.magicalvibes.cards.m.MaddeningHex;
import com.github.laxika.magicalvibes.model.amount.VotesFor;
import com.github.laxika.magicalvibes.model.amount.NthChosenPower;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.VoteResult;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.effect.VoteEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentPower;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.RulesEventRecorder;
import com.github.laxika.magicalvibes.model.effect.MillAsEntersEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Each head primitive records what it did on the resolving entry's scratchpad, and a later step reads it in the order
 * written (CR 608.2c): "if you do" ({@link HappenedThisWay}), "that many" ({@link AmountThisWay}) and "those
 * permanents" / "that player" ({@code Subjects.thisWay} / {@code Subjects.playersThisWay}). Every case composes the
 * primitives the way a real card's text reads, without the card's own fused effect.
 */
@CardUsed({Archnemesis.class, MaddeningHex.class, GrizzlyBears.class, HillGiant.class, Forest.class, GloriousAnthem.class, DarksteelMyr.class,
        BonecrusherGiant.class, DelverOfSecrets.class, RestInPeace.class, SigardaHostOfHerons.class, RealityIsMineToControl.class,
        ArchelosLagoonMystic.class, AuthorityOfTheConsuls.class, FranticScapegoat.class, RenataCalledToTheHunt.class,
        CorpsejackMenace.class, HardenedScales.class, HeightenedAwareness.class, LightningBolt.class})
class StepResultsTest extends BaseCardTest {

    @BeforeEach
    void setUpTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private StackEntry resolve(Player controller, UUID targetId, UUID sourcePermanentId, CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), controller.getId(), "Step results",
                List.of(effects), targetId, sourcePermanentId);
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    private final CardPredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
    private final CardPredicate landCard = new CardTypePredicate(CardType.LAND);

    /** Resolves {@code effects} as a triggered ability of player 1 that targets the graveyard card {@code cardId}. */
    private StackEntry resolveTargetingGraveyardCard(UUID cardId, CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Step results",
                List.of(effects), null, (UUID) null);
        entry.setTargetCardIds(List.of(cardId));
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    /** Resolves {@code effects} as a triggered ability of {@code source}, a card that is not on the battlefield. */
    private StackEntry resolveFor(Card source, CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(source, player1.getId(), "Step results", List.of(effects), null,
                (UUID) null);
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    private static CardEffect ifDone(StepKind kind, CardEffect then) {
        return new ConditionalEffect(new HappenedThisWay(kind), then);
    }

    @Nested
    @DisplayName("Draw")
    class Draw {

        @Test
        @DisplayName("Baral, Chief of Compliance: \"you may draw a card. If you do, discard a card\" discards after a draw")
        void discardsAfterADraw() {
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null, new DrawCardEffect(1),
                    ifDone(StepKind.DRAW, new DiscardEffect(1, Subjects.you(), true)));

            assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).amount()).isEqualTo(1);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        }

        @Test
        @DisplayName("A draw from an empty library draws nothing, so its \"if you do\" step does nothing")
        void nothingDrawnFromAnEmptyLibrary() {
            harness.setLibrary(player1, List.of());
            harness.setHand(player1, List.of(new GrizzlyBears()));

            StackEntry entry = resolve(player1, null, null, new DrawCardEffect(1),
                    ifDone(StepKind.DRAW, new DiscardEffect(1, Subjects.you(), true)));

            assertThat(entry.getResolutionResults().outcome(StepKind.DRAW)).isEqualTo(StepOutcome.NONE);
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
        }

        @Test
        @DisplayName("The Royal Scions: \"draw four cards. When you do\" needs all four drawn (fewer don't count)")
        void fewerCardsThanWrittenDoNotCount() {
            harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

            resolve(player1, null, null, new DrawCardEffect(4),
                    new ConditionalEffect(HappenedThisWay.atLeast(StepKind.DRAW, 4), new GainLifeEffect(5)));

            assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("The Royal Scions: four cards drawn meet \"draw four cards. When you do\"")
        void theWrittenNumberCounts() {
            harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

            resolve(player1, null, null, new DrawCardEffect(4),
                    new ConditionalEffect(HappenedThisWay.atLeast(StepKind.DRAW, 4), new GainLifeEffect(5)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(25);
        }
    }

    @Nested
    @DisplayName("Discard")
    class Discard {

        @Test
        @DisplayName("Mishra's Command: \"they draw a card for each card discarded this way\" counts the chosen discard")
        void drawsForEachCardDiscardedAfterTheChoice() {
            harness.setHand(player1, List.of(new GrizzlyBears(), new HillGiant()));
            harness.setLibrary(player1, List.of(new Forest(), new Forest()));

            StackEntry entry = resolve(player1, null, null, new DiscardEffect(1, Subjects.you(), false),
                    new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)));
            harness.handleCardChosen(player1, 0);

            assertThat(entry.getResolutionResults().outcome(StepKind.DISCARD).amount()).isEqualTo(1);
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                    .containsExactlyInAnyOrder("Hill Giant", "Forest");
        }

        @Test
        @DisplayName("Pack Guardian: \"discard a land card\" offers only the land cards in hand")
        void filteredDiscardOffersOnlyMatchingCards() {
            harness.setHand(player1, List.of(new GrizzlyBears(), new Forest(), new HillGiant()));

            resolve(player1, null, null,
                    DiscardEffect.matching(1, Subjects.you(), new CardTypePredicate(CardType.LAND)));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class).validIndices())
                    .containsExactly(1);
        }

        @Test
        @DisplayName("Recruit: \"if you discarded a nonland card\" reads the card the discard step discarded")
        void discardedCardIsJudgedByItsType() {
            harness.setHand(player1, List.of(new Forest(), new GrizzlyBears()));

            resolve(player1, null, null, new DiscardEffect(1, Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD,
                            new CardTypePredicate(CardType.CREATURE)), new GainLifeEffect(3)));
            harness.handleCardChosen(player1, 1);

            harness.assertLife(player1, 23);
        }

        @Test
        @DisplayName("A discarded land card is not a creature card discarded this way")
        void discardedLandIsNotACreatureCard() {
            harness.setHand(player1, List.of(new Forest(), new GrizzlyBears()));

            resolve(player1, null, null, new DiscardEffect(1, Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD,
                            new CardTypePredicate(CardType.CREATURE)), new GainLifeEffect(3)));
            harness.handleCardChosen(player1, 0);

            harness.assertLife(player1, 20);
        }

        @Test
        @DisplayName("Rowdy Crew: a land and a creature discarded this way don't share a card type")
        void discardedLandAndCreatureShareNoCardType() {
            harness.setHand(player1, List.of(new Forest(), new GrizzlyBears()));

            resolve(player1, null, null, new DiscardEffect(2, Subjects.you(), true),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.DISCARD,
                            HappenedThisWay.SharedTypes.A_CARD_TYPE), new GainLifeEffect(3)));

            assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
            harness.assertLife(player1, 20);
        }

        @Test
        @DisplayName("Rowdy Crew: an artifact creature and a creature discarded this way share a card type")
        void discardedArtifactCreatureAndCreatureShareACardType() {
            harness.setHand(player1, List.of(new DarksteelMyr(), new GrizzlyBears()));

            resolve(player1, null, null, new DiscardEffect(2, Subjects.you(), true),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.DISCARD,
                            HappenedThisWay.SharedTypes.A_CARD_TYPE), new GainLifeEffect(3)));

            harness.assertLife(player1, 23);
        }

        @Test
        @DisplayName("Discarding from an empty hand discards nothing, so nothing is drawn for it")
        void emptyHandDrawsNothing() {
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null, new DiscardEffect(2, Subjects.you(), true),
                    new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)));

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Mill")
    class Mill {

        @Test
        @DisplayName("Saprazzan Breaker: \"mill a card. If a land card was milled this way\" reads the milled card")
        void millRecordsTheMilledCard() {
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null, new MillEffect(1, Subjects.you()),
                    ifDone(StepKind.MILL, new GainLifeEffect(1)));

            StepOutcome milled = entry.getResolutionResults().outcome(StepKind.MILL);
            assertThat(milled.amount()).isEqualTo(1);
            assertThat(milled.playerIds()).containsExactly(player1.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Demonic Covenant: two creature cards milled this way share all their card types")
        void milledCreaturesShareAllCardTypes() {
            harness.setLibrary(player1, List.of(new GrizzlyBears(), new HillGiant()));

            resolve(player1, null, null, new MillEffect(2, Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.MILL,
                            HappenedThisWay.SharedTypes.ALL_CARD_TYPES), new GainLifeEffect(3)));

            harness.assertLife(player1, 23);
        }

        @Test
        @DisplayName("Demonic Covenant: an artifact creature and a creature share a card type but not all of them")
        void artifactCreatureAndCreatureDontShareAllCardTypes() {
            harness.setLibrary(player1, List.of(new DarksteelMyr(), new GrizzlyBears()));

            resolve(player1, null, null, new MillEffect(2, Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.MILL,
                            HappenedThisWay.SharedTypes.ALL_CARD_TYPES), new GainLifeEffect(3)),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.MILL,
                            HappenedThisWay.SharedTypes.A_CARD_TYPE), new GainLifeEffect(1)));

            harness.assertLife(player1, 21);
        }

        @Test
        @DisplayName("A single card milled this way is no two cards sharing their card types")
        void oneMilledCardSharesWithNoOther() {
            harness.setLibrary(player1, List.of(new GrizzlyBears()));

            resolve(player1, null, null, new MillEffect(2, Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.twoSharing(StepKind.MILL,
                            HappenedThisWay.SharedTypes.A_CARD_TYPE), new GainLifeEffect(3)));

            harness.assertLife(player1, 20);
        }

        @Test
        @DisplayName("Milling more cards than the library holds mills as many as possible (CR 701.17b)")
        void millsAsManyAsPossible() {
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null, new MillEffect(3, Subjects.you()),
                    new GainLifeEffect(new AmountThisWay(StepKind.MILL)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }
    }

    @Nested
    @DisplayName("Exile")
    class Exile {

        @Test
        @DisplayName("Exile: \"exile target creature. You gain life\" records the exiled creature and its controller")
        void recordsTheExiledCreatureAndItsController() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            StackEntry entry = resolve(player1, bears.getId(), null, new ExileTargetPermanentEffect(),
                    new GainLifeEffect(2, Subjects.playersThisWay(StepKind.EXILE)));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(bears.getId());
            assertThat(gd.getLife(player2.getId())).isEqualTo(22);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("Misfortune Teller: \"exile target card from a graveyard. If it was a creature card\" reads the card")
        void graveyardExileRecordsTheCardAndItsOwner() {
            Card bears = new GrizzlyBears();
            gd.playerGraveyards.get(player2.getId()).add(bears);

            StackEntry entry = resolveTargetingGraveyardCard(bears.getId(),
                    ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, creatureCard), new GainLifeEffect(3)),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, landCard), new GainLifeEffect(5)));

            StepOutcome exiled = entry.getResolutionResults().outcome(StepKind.EXILE);
            assertThat(exiled.objectIds()).containsExactly(bears.getId());
            assertThat(exiled.playerIds()).containsExactly(player2.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        }

        @Test
        @DisplayName("Klothys, God of Destiny: a land card exiled from a graveyard isn't a creature card exiled this way")
        void exiledLandIsNotACreatureCard() {
            Card forest = new Forest();
            gd.playerGraveyards.get(player2.getId()).add(forest);

            resolveTargetingGraveyardCard(forest.getId(),
                    ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, creatureCard), new GainLifeEffect(3)),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, landCard), new GainLifeEffect(5)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(25);
        }

        @Test
        @DisplayName("Rooting Kavu: \"exile it. If you do\" happens when the source's card is exiled from its graveyard")
        void sourceCardExiledFromItsGraveyard() {
            Card kavu = new GrizzlyBears();
            gd.playerGraveyards.get(player1.getId()).add(kavu);

            StackEntry entry = resolveFor(kavu, ExileCardsEffect.cards(Subjects.sourceCard()),
                    ifDone(StepKind.EXILE, new GainLifeEffect(2)));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(kavu.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("A source card that already left its graveyard is not exiled this way, so \"if you do\" does nothing")
        void sourceCardGoneFromItsGraveyard() {
            Card kavu = new GrizzlyBears();

            StackEntry entry = resolveFor(kavu, ExileCardsEffect.cards(Subjects.sourceCard()),
                    ifDone(StepKind.EXILE, new GainLifeEffect(2)));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE)).isEqualTo(StepOutcome.NONE);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("Bioplasm: the top card of a library exiled this way gives its power, toughness and mana value")
        void libraryExileGivesTheCardsStats() {
            harness.setLibrary(player1, List.of(new HillGiant()));

            StackEntry entry = resolve(player1, null, null, new ExileTopCardOfOwnLibraryEffect(false),
                    new GainLifeEffect(AmountThisWay.exiledPower()),
                    new GainLifeEffect(AmountThisWay.exiledToughness()),
                    new LoseLifeEffect(AmountThisWay.exiledManaValue(), Subjects.eachOpponent()));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).playerIds()).containsExactly(player1.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(26);
            assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        }

        @Test
        @DisplayName("Daxos of Meletis: \"that player\" exiles their top card; its owner is recorded and only you may cast it")
        void anotherPlayersLibraryExileRecordsTheOwnerAndGrantsTheController() {
            Card giant = new HillGiant();
            harness.setLibrary(player2, List.of(giant));

            StackEntry entry = resolve(player1, player2.getId(), null,
                    new ExileTopCardMayPlayThisTurnEffect(1, false).fromLibraryOf(Subjects.triggeringPlayer())
                            .mayOnlyCast().withAnyManaType(),
                    new GainLifeEffect(AmountThisWay.exiledManaValue(), Subjects.you()));

            StepOutcome exiled = entry.getResolutionResults().outcome(StepKind.EXILE);
            assertThat(exiled.objectIds()).containsExactly(giant.getId());
            assertThat(exiled.playerIds()).containsExactly(player2.getId());
            assertThat(ExilePlayPermissions.holder(gd, giant.getId())).isEqualTo(player1.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        }

        @Test
        @DisplayName("A land card exiled by a \"you may cast that card\" step gets no permission and gives no life")
        void castOnlyLibraryExileGivesALandNoPermission() {
            Card forest = new Forest();
            harness.setLibrary(player2, List.of(forest));

            resolve(player1, player2.getId(), null,
                    new ExileTopCardMayPlayThisTurnEffect(1, false).fromLibraryOf(Subjects.triggeringPlayer())
                            .mayOnlyCast(),
                    new GainLifeEffect(AmountThisWay.exiledManaValue(), Subjects.you()));

            assertThat(gd.findExiledCard(forest.getId())).isNotNull();
            assertThat(gd.exilePlayPermission(forest.getId())).isEmpty();
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("Jaya, Fiery Negotiator: \"choose one of them\" ends the exile step on the choice, and a later step runs after it")
        void chooseOneOfThemEndsTheStepOnTheChoice() {
            Card giant = new HillGiant();
            Card forest = new Forest();
            harness.setLibrary(player1, List.of(giant, forest));

            StackEntry entry = resolve(player1, null, null,
                    new ExileTopCardMayPlayThisTurnEffect(2, false).choosingOne(),
                    new GainLifeEffect(new AmountThisWay(StepKind.EXILE), Subjects.you()));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(giant.getId(), forest.getId());
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CardPick.class);
            assertThat(ExilePlayPermissions.holders(gd)).isEmpty();
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);

            harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));

            assertThat(ExilePlayPermissions.holders(gd)).containsOnlyKeys(forest.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Chandra, Hope's Beacon: a cast filter permits an Adventure card whose Adventure matches, and no other card")
        void castFilterPermitsAMatchingAdventure() {
            Card giant = new BonecrusherGiant();
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setLibrary(player1, List.of(giant, bears, forest));
            CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                    new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));

            resolve(player1, null, null,
                    new ExileTopCardMayPlayThisTurnEffect(3, false).mayOnlyCast(instantOrSorcery));

            assertThat(ExilePlayPermissions.holders(gd)).containsOnlyKeys(giant.getId());
            assertThat(gd.exilePlayPermission(giant.getId()).orElseThrow().spellFilter()).isEqualTo(instantOrSorcery);
        }

        @Test
        @DisplayName("Scrib Nibblers: target player's top card exiled this way is judged as a land card by its owner's step")
        void targetPlayersLibraryExileIsJudgedByType() {
            Card forest = new Forest();
            harness.setLibrary(player2, List.of(forest));

            StackEntry entry = resolve(player1, player2.getId(), null,
                    ExileTopCardOfOwnLibraryEffect.of(Subjects.targetPlayer()),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.EXILE, landCard), new GainLifeEffect(1)));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).playerIds())
                    .containsExactly(player2.getId());
            assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Swords to Plowshares: an exiled creature's power is its power as it last existed on the battlefield")
        void exiledPermanentGivesItsLastKnownPower() {
            harness.addToBattlefield(player2, new GloriousAnthem());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            resolve(player1, bears.getId(), null, new ExileTargetPermanentEffect(),
                    new GainLifeEffect(AmountThisWay.exiledPower(), Subjects.playersThisWay(StepKind.EXILE)));

            assertThat(gd.getLife(player2.getId())).isEqualTo(23);
        }

        @Test
        @DisplayName("A graveyard card chosen at the exile prompt is the step's result, and the rider runs once after it")
        void ownGraveyardExileChosenAtAPromptIsTheStepResult() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(bears, forest, giant));

            StackEntry entry = resolve(player1, null, null,
                    ExileCardsEffect.fromOwnGraveyard(1, creatureCard),
                    ifDone(StepKind.EXILE, new GainLifeEffect(1)));

            var choice = gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
            assertThat(choice.validIndices()).containsExactlyInAnyOrder(0, 2);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
            harness.handleGraveyardCardChosen(player1, 2);

            StepOutcome exiled = entry.getResolutionResults().outcome(StepKind.EXILE);
            assertThat(exiled.objectIds()).containsExactly(giant.getId());
            assertThat(exiled.playerIds()).containsExactly(player1.getId());
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears, forest);
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        }

        @Test
        @DisplayName("Entrails Feaster: a card chosen from any graveyard is the step's result; declining exiles nothing this way")
        void anyGraveyardExileChosenAtResolutionIsTheStepResult() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player2, List.of(forest, bears));

            StackEntry entry = resolve(player1, null, null,
                    ExileCardsEffect.chosen(ChooseCardEffect.upTo(
                            Subjects.cardsInGraveyards(Subjects.eachPlayer(), creatureCard), 1, "a creature card")),
                    ifDone(StepKind.EXILE, new GainLifeEffect(1)));

            var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice).isNotNull();
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
            harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

            StepOutcome exiled = entry.getResolutionResults().outcome(StepKind.EXILE);
            assertThat(exiled.objectIds()).containsExactly(bears.getId());
            assertThat(exiled.playerIds()).containsExactly(player2.getId());
            assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);

            Card giant = new HillGiant();
            harness.setGraveyard(player2, List.of(forest, giant));
            resolve(player1, null, null,
                    ExileCardsEffect.chosen(ChooseCardEffect.upTo(
                            Subjects.cardsInGraveyards(Subjects.eachPlayer(), creatureCard), 1, "a creature card")),
                    ifDone(StepKind.EXILE, new GainLifeEffect(1)));
            harness.handleMultipleCardsChosen(player1, List.of());

            assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(forest, giant);
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        }

        @Test
        @DisplayName("A lone matching graveyard card is exiled without a prompt; with none, nothing is exiled this way")
        void ownGraveyardExileOfALoneMatchOrNone() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(forest, bears));

            StackEntry entry = resolve(player1, null, null,
                    ExileCardsEffect.fromOwnGraveyard(1, creatureCard),
                    ifDone(StepKind.EXILE, new GainLifeEffect(1)));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(bears.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);

            resolve(player1, null, null,
                    ExileCardsEffect.fromOwnGraveyard(1, creatureCard),
                    ifDone(StepKind.EXILE, new GainLifeEffect(1)));

            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(forest);
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Each later pick of a multi-card graveyard exile offers only the matching cards still there")
        void multiCardOwnGraveyardExileKeepsItsFilter() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            Card third = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(first, forest, second, third));

            StackEntry entry = resolve(player1, null, null,
                    ExileCardsEffect.fromOwnGraveyard(2, creatureCard),
                    new GainLifeEffect(new AmountThisWay(StepKind.EXILE), Subjects.you()));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class).validIndices())
                    .containsExactlyInAnyOrder(0, 2, 3);
            harness.handleGraveyardCardChosen(player1, 0);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class).validIndices())
                    .containsExactlyInAnyOrder(1, 2);
            harness.handleGraveyardCardChosen(player1, 1);

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds())
                    .containsExactly(first.getId(), second.getId());
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(forest, third);
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("A library exile's permission lasts its duration, face down and paid for with life as it says")
        void libraryExilePermissionKeepsItsDurationFaceDownAndLifePayment() {
            Card giant = new HillGiant();
            harness.setLibrary(player2, List.of(giant));

            StackEntry entry = resolve(player1, player2.getId(), null,
                    new ExileTopCardMayPlayThisTurnEffect(1, false).fromLibraryOf(Subjects.triggeringPlayer())
                            .exiledFaceDown().payingLifeEqualToManaValue().until(Duration.PERMANENT));

            assertThat(entry.getResolutionResults().outcome(StepKind.EXILE).objectIds()).containsExactly(giant.getId());
            assertThat(gd.findExiledCard(giant.getId()).faceDown()).isTrue();
            assertThat(ExilePlayPermissions.holder(gd, giant.getId())).isEqualTo(player1.getId());
            assertThat(ExilePlayPermissions.duration(gd, giant.getId())).isEqualTo(Duration.PERMANENT);
            assertThat(ExilePlayPermissions.forLifeCardIds(gd)).contains(giant.getId());
        }

        @Test
        @DisplayName("Malboro: each opponent exiles the top three cards of their library, all of them this step's result")
        void eachOpponentExilesSeveralLibraryCards() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            Card third = new Forest();
            Card kept = new Forest();
            harness.setLibrary(player2, List.of(first, second, third, kept));

            StackEntry entry = resolve(player1, null, null,
                    ExileTopCardOfOwnLibraryEffect.of(Subjects.eachOpponent(), 3));

            StepOutcome exiled = entry.getResolutionResults().outcome(StepKind.EXILE);
            assertThat(exiled.objectIds()).containsExactly(first.getId(), second.getId(), third.getId());
            assertThat(gd.playerDecks.get(player2.getId())).containsExactly(kept);
            assertThat(gd.exilePlayPermission(first.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Destroy")
    class Destroy {

        @Test
        @DisplayName("Break the Spell: \"destroy target enchantment. If ... was destroyed this way, draw a card\"")
        void drawsWhenTheTargetIsDestroyed() {
            Permanent anthem = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, anthem.getId(), null, new DestroyTargetPermanentEffect(),
                    ifDone(StepKind.DESTROY, new DrawCardEffect(1)));

            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        }

        @Test
        @DisplayName("An indestructible target is not destroyed this way, so nothing is drawn")
        void indestructibleTargetIsNotDestroyed() {
            Permanent myr = harness.addToBattlefieldAndReturn(player1, new DarksteelMyr());
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, myr.getId(), null, new DestroyTargetPermanentEffect(),
                    ifDone(StepKind.DESTROY, new DrawCardEffect(1)));

            assertThat(entry.getResolutionResults().outcome(StepKind.DESTROY).happened()).isFalse();
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("Kaervek's Purge: \"if that creature dies this way\" reads the destroyed target's power as it last existed")
        void diedTargetDealsItsLastKnownPower() {
            harness.addToBattlefield(player2, new GloriousAnthem());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            resolve(player1, bears.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY),
                            DealDamageEffect.to(Subjects.controllerOf(Subjects.target()),
                                    new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.POWER))));

            harness.assertInGraveyard(player2, "Grizzly Bears");
            assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        }

        @Test
        @DisplayName("A target a replacement exiles instead was destroyed this way but didn't die (CR 700.4)")
        void exiledInsteadWasDestroyedButDidNotDie() {
            harness.addToBattlefield(player1, new RestInPeace());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            resolve(player1, bears.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.destroyed(), new GainLifeEffect(1)),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY), new GainLifeEffect(10)));

            assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getName).contains("Grizzly Bears");
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("An indestructible target doesn't die this way")
        void indestructibleTargetDoesNotDie() {
            Permanent myr = harness.addToBattlefieldAndReturn(player2, new DarksteelMyr());

            resolve(player1, myr.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY), new GainLifeEffect(10)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("A destroyed token dies this way: it is put into a graveyard before it ceases to exist")
        void destroyedTokenDies() {
            GrizzlyBears tokenCard = new GrizzlyBears();
            tokenCard.setToken(true);
            Permanent token = harness.addToBattlefieldAndReturn(player2, tokenCard);

            resolve(player1, token.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY), new GainLifeEffect(10)));

            assertThat(gqs.findPermanentById(gd, token.getId())).isNull();
            assertThat(gd.getLife(player1.getId())).isEqualTo(30);
        }

        @Test
        @DisplayName("Cinder Cloud: \"if a white creature dies this way\" judges the creature as it last existed")
        void diedFilterJudgesTheLastKnownCreature() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, bears.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY,
                            new PermanentHasSubtypePredicate(CardSubtype.GIANT)), new GainLifeEffect(10)));
            resolve(player1, giant.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY,
                            new PermanentHasSubtypePredicate(CardSubtype.GIANT)), new GainLifeEffect(1)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Only a destroy or sacrifice step's permanents die this way")
        void diedIsOnlyReadFromARemovalStep() {
            assertThatThrownBy(() -> HappenedThisWay.died(StepKind.EXILE))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Impose Hierarchy: a target player count after the destroy step reads the destroyed creature's last-known controller")
        void targetPlayerCountReadsTheDestroyedTargetsController() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setHand(player2, List.of(new GrizzlyBears(), new Forest(), new HillGiant()));
            harness.setHand(player1, List.of(new GrizzlyBears()));

            resolve(player1, bears.getId(), null, new DestroyTargetPermanentEffect(),
                    new GainLifeEffect(new MatchingCardsInHand(CountScope.TARGET_PLAYER, creatureCard)));

            harness.assertInGraveyard(player2, "Grizzly Bears");
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Break the Spell: \"if a permanent you controlled was destroyed this way\" reads the controller the destroy step recorded")
        void destroyStepRecordsTheControllerItHad() {
            Permanent yours = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent theirs = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, theirs.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.DESTROY, PlayerRelation.SELF),
                            new GainLifeEffect(10)));
            resolve(player1, yours.getId(), null, new DestroyTargetPermanentEffect(),
                    new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.DESTROY, PlayerRelation.SELF),
                            new GainLifeEffect(1)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }
    }

    @Nested
    @DisplayName("Sacrifice")
    class Sacrifice {

        @Test
        @DisplayName("Victimize: \"sacrifice a creature. If you do, ...\" reads the sacrifice")
        void readsTheSacrifice() {
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    ifDone(StepKind.SACRIFICE, new DrawCardEffect(1)));

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).playerIds())
                    .containsExactly(player1.getId());
            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        }

        @Test
        @DisplayName("Bound: \"where X is the number of colors that creature was\" reads the sacrificed creature as it last existed")
        void readsTheSacrificedCreaturesColors() {
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setLife(player1, 10);

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    new GainLifeEffect(AmountThisWay.sacrificedColors()));

            harness.assertLife(player1, 11);
            assertThatThrownBy(() -> new AmountThisWay(StepKind.EXILE, AmountThisWay.Stat.COLORS))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("With no creature to sacrifice, the \"if you do\" step does nothing")
        void nothingToSacrifice() {
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    ifDone(StepKind.SACRIFICE, new DrawCardEffect(1)));

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A lone eligible creature is sacrificed without a prompt and its last-known power and mana value are read")
        void autoPickRecordsLastKnownStats() {
            harness.addToBattlefield(player1, new GloriousAnthem());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            int lifeBefore = gd.getLife(player1.getId());

            StackEntry entry = resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    new GainLifeEffect(AmountThisWay.sacrificedPower()),
                    new LoseLifeEffect(AmountThisWay.sacrificedManaValue(), Subjects.you()));

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).objectIds())
                    .containsExactly(giant.getId());
            // Hill Giant is 4/4 under Glorious Anthem as it is sacrificed; its mana value is 4.
            harness.assertLife(player1, lifeBefore + 4 - 4);
            assertThat(entry.getResolutionResults().departures()).singleElement()
                    .satisfies(departure -> {
                        assertThat(departure.lastKnownPower()).isEqualTo(4);
                        assertThat(departure.lastKnownToughness()).isEqualTo(4);
                        assertThat(departure.lastKnownManaValue()).isEqualTo(4);
                    });
        }

        @Test
        @DisplayName("The creature chosen at the sacrifice prompt gives \"that creature's toughness\"")
        void promptAnswerRecordsTheChosenCreature() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            int lifeBefore = gd.getLife(player1.getId());

            StackEntry entry = resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    new GainLifeEffect(AmountThisWay.sacrificedToughness()));
            harness.handlePermanentChosen(player1, giant.getId());

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).objectIds())
                    .containsExactly(giant.getId());
            harness.assertLife(player1, lifeBefore + 3);
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Each player chooses, then all sacrifice together, and the step records every sacrificed creature")
        void eachPlayerChoosesThenSacrificesTogether() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            int lifeBefore = gd.getLife(player1.getId());

            StackEntry entry = resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()),
                    new GainLifeEffect(AmountThisWay.sacrificedPower()));
            harness.handlePermanentChosen(player1, giant.getId());

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).objectIds())
                    .containsExactlyInAnyOrder(giant.getId(), opposingBears.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).playerIds())
                    .containsExactlyInAnyOrder(player1.getId(), player2.getId());
            harness.assertLife(player1, lifeBefore + 3 + 2);
        }

        @Test
        @DisplayName("The active player chooses first, and nothing is sacrificed until the other player has chosen too")
        void choicesBeforeTheOneSacrifice() {
            Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new HillGiant());
            Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefield(player2, new HillGiant());
            harness.forceActivePlayer(player1);

            StackEntry entry = resolve(player2, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()));
            harness.handlePermanentChosen(player1, mine.getId());
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            harness.handlePermanentChosen(player2, theirs.getId());

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).objectIds())
                    .containsExactlyInAnyOrder(mine.getId(), theirs.getId());
            harness.assertNotOnBattlefield(player1, "Grizzly Bears");
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("\"Each player sacrifices half the creatures they control\" counts for each player as they choose")
        void countOfEachPlayersOwn() {
            List<Permanent> mine = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                mine.add(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()));
            }
            Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addToBattlefield(player2, new HillGiant());
            harness.forceActivePlayer(player1);

            resolve(player1, null, null, new SacrificePermanentsEffect(
                    new Divided(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER), 2),
                    new PermanentIsCreaturePredicate(), Subjects.eachPlayer(), true));
            harness.handleMultiplePermanentsChosen(player1, List.of(mine.get(0).getId(), mine.get(1).getId()));
            harness.handlePermanentChosen(player2, theirs.getId());

            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(mine.get(2), mine.get(3));
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            harness.assertOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("A chosen creature exiled instead of put into the graveyard was still sacrificed, with its power as it left")
        void exiledInsteadWasStillSacrificed() {
            harness.addToBattlefield(player1, new GloriousAnthem());
            harness.addToBattlefield(player2, new RestInPeace());
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            harness.setLibrary(player1, List.of(new Forest()));
            int lifeBefore = gd.getLife(player1.getId());

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    ifDone(StepKind.SACRIFICE, new DrawCardEffect(1)),
                    new GainLifeEffect(AmountThisWay.sacrificedPower()));
            harness.handlePermanentChosen(player1, giant.getId());

            harness.assertNotOnBattlefield(player1, "Hill Giant");
            harness.assertNotInGraveyard(player1, "Hill Giant");
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            harness.assertLife(player1, lifeBefore + 4);
        }

        @Test
        @DisplayName("A player an opponent's effect can't make sacrifice isn't asked, and \"if they do\" is false")
        void protectedPlayerSacrificesNothing() {
            harness.addToBattlefield(player2, new SigardaHostOfHerons());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, player2.getId(), null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayer()),
                    ifDone(StepKind.SACRIFICE, new DrawCardEffect(1)));

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("\"If you sacrifice a Bear this way\" judges the sacrificed creature as it last existed")
        void filteredConditionReadsTheSacrificedCreature() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.toA(StepKind.SACRIFICE,
                            new PermanentHasSubtypePredicate(CardSubtype.BEAR)), new DrawCardEffect(1)));

            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        }

        @Test
        @DisplayName("A sacrificed creature that isn't a Bear fails \"if you sacrifice a Bear this way\"")
        void filteredConditionFailsForAnotherType() {
            harness.addToBattlefield(player1, new HillGiant());
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    new ConditionalEffect(HappenedThisWay.toA(StepKind.SACRIFICE,
                            new PermanentHasSubtypePredicate(CardSubtype.BEAR)), new DrawCardEffect(1)));

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A \"when you do\" reflexive ability reads the sacrificed creature's power")
        void reflexiveAbilityReadsTheSacrifice() {
            harness.addToBattlefield(player1, new HillGiant());
            int lifeBefore = gd.getLife(player1.getId());

            resolve(player1, null, null,
                    new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                    ifDone(StepKind.SACRIFICE, new QueueReflexiveAbilityEffect(
                            new GainLifeEffect(AmountThisWay.sacrificedPower()))));
            harness.passBothPriorities();

            harness.assertLife(player1, lifeBefore + 3);
        }

        @Test
        @DisplayName("Reprocess: \"sacrifice any number of ... Draw a card for each permanent sacrificed this way\" counts the chosen ones")
        void anyNumberRecordsTheChosenPermanents() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

            StackEntry entry = resolve(player1, null, null,
                    SacrificePermanentsEffect.anyNumber(new PermanentIsCreaturePredicate(), Subjects.you()),
                    new DrawCardEffect(new AmountThisWay(StepKind.SACRIFICE)));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(bears.getId(), giant.getId());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).objectIds())
                    .containsExactlyInAnyOrder(bears.getId(), giant.getId());
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("\"Any number\" includes none: a lone candidate is still asked about, and keeping it sacrifices nothing")
        void anyNumberMayChooseNone() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null,
                    SacrificePermanentsEffect.anyNumber(new PermanentIsCreaturePredicate(), Subjects.you()),
                    new DrawCardEffect(new AmountThisWay(StepKind.SACRIFICE)));
            harness.handleMultiplePermanentsChosen(player1, List.of());

            assertThat(entry.getResolutionResults().outcome(StepKind.SACRIFICE).happened()).isFalse();
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Manifest")
    class Manifest {

        @Test
        @DisplayName("Formless Nurturing: \"manifest the top card of your library, then put a +1/+1 counter on it\"")
        void countersGoOnTheManifestedPermanent() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null,
                    PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested(),
                    new PutCountersEffect(Subjects.thisWay(StepKind.MANIFEST),
                            CounterType.PLUS_ONE_PLUS_ONE));

            UUID manifestedId = entry.getResolutionResults().outcome(StepKind.MANIFEST).objectIds().getFirst();
            Permanent manifested = gqs.findPermanentById(gd, manifestedId);
            assertThat(manifested.isFaceDown()).isTrue();
            assertThat(manifested.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).playerIds())
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("With an empty library nothing is manifested this way, so no counter is put on anything")
        void emptyLibraryManifestsNothing() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setLibrary(player1, List.of());

            StackEntry entry = resolve(player1, null, null,
                    PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested(),
                    new PutCountersEffect(Subjects.thisWay(StepKind.MANIFEST),
                            CounterType.PLUS_ONE_PLUS_ONE));

            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).happened()).isFalse();
            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Unwanted Remake: \"its controller manifests dread\" after the destroy step is the destroyed creature's controller")
        void destroyedCreaturesControllerManifestsDread() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Card kept = new HillGiant();
            Card milled = new Forest();
            harness.setLibrary(player2, List.of(kept, milled));

            resolve(player1, bears.getId(), null, new DestroyTargetPermanentEffect(),
                    ManifestDreadEffect.by(Subjects.controllerOf(Subjects.target())));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class).playerId())
                    .isEqualTo(player2.getId());
            harness.handleMultipleCardsChosen(player2, List.of(kept.getId()));

            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .anyMatch(permanent -> permanent.isFaceDown() && permanent.getCard().getId().equals(kept.getId()));
            assertThat(gd.playerGraveyards.get(player2.getId())).contains(milled);
        }

        @Test
        @DisplayName("Cards put onto the battlefield manifested or cloaked are the manifest step's permanents")
        void puttingCardsFaceDownIsAManifestStep() {
            Card manifested = new GrizzlyBears();
            Card cloaked = new HillGiant();
            harness.setHand(player1, List.of(manifested));
            harness.setHand(player2, List.of(cloaked));

            StackEntry manifesting = resolve(player1, null, null, new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsInYourHand(null)).manifested());
            StackEntry cloaking = resolve(player2, null, null, new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsInYourHand(null)).cloaked());

            for (StackEntry entry : List.of(manifesting, cloaking)) {
                Permanent permanent = gd.playerBattlefields.get(entry.getControllerId()).getFirst();
                assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).objectIds())
                        .containsExactly(permanent.getId());
                assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).playerIds())
                        .containsExactly(entry.getControllerId());
            }
        }

        @Test
        @DisplayName("After one player manifested dread, another with an empty library manifests and mills nothing")
        void playerWithAnEmptyLibraryAfterAnotherManifestsNothing() {
            Card first = new GrizzlyBears();
            Card second = new Forest();
            harness.setLibrary(player1, List.of(first, second));
            harness.setLibrary(player2, List.of());

            StackEntry entry = resolve(player1, null, null, ManifestDreadEffect.by(Subjects.eachPlayer()));
            harness.handleMultipleCardsChosen(player1, List.of(first.getId()));

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(second);
            assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
            assertThat(entry.getResolutionResults().outcome(StepKind.PUT_INTO_GRAVEYARD).objectIds()).isEmpty();
        }

        @Test
        @DisplayName("Cards from a hand manifested together all wait there until how each one enters is chosen")
        void manifestedTogetherWaitForEachOthersChoice() {
            harness.addToBattlefield(player1, new ArchelosLagoonMystic());
            harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
            harness.setHand(player1, List.of(new GrizzlyBears(), new HillGiant()));

            StackEntry entry = resolve(player1, null, null, new PutCardsOntoBattlefieldEffect(
                    Subjects.cardsInYourHand(null)).manifested());
            harness.handleListChoice(player1, "Tapped");
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
            harness.handleListChoice(player1, "Untapped");

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isManifested)
                    .extracting(Permanent::isTapped).containsExactly(true, false);
            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).objectIds()).hasSize(2);
        }

        @Test
        @DisplayName("A batch enters once every card's counter order is chosen: both are the step's, and they enter as one event")
        void batchEntersOnceEveryCounterOrderIsChosen() {
            harness.addToBattlefieldAndReturn(player1, new FranticScapegoat()).setSuspected(true);
            harness.addToBattlefield(player1, new RenataCalledToTheHunt());
            harness.addToBattlefield(player1, new HardenedScales());
            harness.addToBattlefield(player1, new CorpsejackMenace());
            harness.setHand(player1, List.of(new GrizzlyBears(), new HillGiant()));

            StackEntry entry = resolve(player1, null, null,
                    new PutCardsOntoBattlefieldEffect(Subjects.cardsInYourHand(null)));
            for (int answered = 0; answered < 2; answered++) {
                assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
                PendingInteraction.ColorChoice order = gd.interaction
                        .activeInteraction(PendingInteraction.ColorChoice.class);
                assertThat(order.context()).isInstanceOf(ChoiceContext.EntryCounterReplacementOrder.class);
                harness.handleListChoice(player1, order.options().getFirst());
            }

            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).objectIds()).containsExactly(
                    findPermanent(player1, "Grizzly Bears").getId(), findPermanent(player1, "Hill Giant").getId());
            assertThat(gd.stack).singleElement()
                    .satisfies(trigger -> assertThat(trigger.getCard()).isInstanceOf(FranticScapegoat.class));
        }

        @Test
        @DisplayName("Discarding a hand as one card enters doesn't discard the card entering from it at the same time")
        void discardAsOneEntersLeavesTheCardEnteringWithIt() {
            Card bears = new GrizzlyBears();
            Card bolt = new LightningBolt();
            harness.setHand(player1, List.of(new HeightenedAwareness(), bolt, bears));

            resolve(player1, null, null, new PutCardsOntoBattlefieldEffect(Subjects.cardsInYourHand(null)));

            harness.assertOnBattlefield(player1, "Heightened Awareness");
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bolt);
        }

        @Test
        @DisplayName("A mill as one card enters skips the card entering from the library at the same time")
        void millAsOneEntersSkipsTheCardEnteringWithIt() {
            Card miller = new GrizzlyBears();
            miller.addStaticEffect(new MillAsEntersEffect(2, false));
            Card giant = new HillGiant();
            Card first = new Forest();
            Card second = new LightningBolt();
            Card third = new Forest();
            harness.setLibrary(player1, List.of(miller, giant, first, second, third));

            resolve(player1, null, null, new PutCardsOntoBattlefieldEffect(Subjects.cardsInYourLibrary(creatureCard)));

            harness.assertOnBattlefield(player1, "Grizzly Bears");
            harness.assertOnBattlefield(player1, "Hill Giant");
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
            assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        }

        @Test
        @DisplayName("A commander entering from a hand together with another creature only enters the battlefield")
        void commanderEntersFromHandTogetherWithAnotherCreature() {
            Card commander = new HillGiant();
            gd.playerCommanders.put(player1.getId(), new ArrayList<>(List.of(commander)));
            harness.setHand(player1, List.of(new CorpsejackMenace(), commander));

            assertOnlyEnters(commander, Zone.HAND, Subjects.cardsInYourHand(creatureCard));

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("A commander entering from a library together with another creature only enters the battlefield")
        void commanderEntersFromLibraryTogetherWithAnotherCreature() {
            Card commander = new HillGiant();
            harness.setLibrary(player1, List.of(new CorpsejackMenace(), commander));
            gd.playerCommanders.put(player1.getId(), new ArrayList<>(List.of(commander)));

            assertOnlyEnters(commander, Zone.LIBRARY, Subjects.cardsInYourLibrary(creatureCard));

            assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        }

        /** Puts {@code cards} onto the battlefield and checks that {@code commander} makes that one move, unasked. */
        private void assertOnlyEnters(Card commander, Zone from, CardSubject cards) {
            RulesEventRecorder recorder = harness.getRulesEventRecorder();
            recorder.clear();

            resolve(player1, null, null, new PutCardsOntoBattlefieldEffect(cards));

            assertThat(gd.heldMoves).isEmpty();
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            harness.assertOnBattlefield(player1, "Corpsejack Menace");
            harness.assertOnBattlefield(player1, "Hill Giant");
            assertThat(recorder.zoneChanges()).filteredOn(event -> event.card().getId().equals(commander.getId()))
                    .singleElement()
                    .satisfies(event -> {
                        assertThat(event.from()).isEqualTo(from);
                        assertThat(event.to()).isEqualTo(Zone.BATTLEFIELD);
                    });
        }

        @Test
        @DisplayName("Each player a manifest dread's subject names manifests dread in turn")
        void eachNamedPlayerManifestsDreadInTurn() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            harness.setLibrary(player1, List.of(first, new Forest()));
            harness.setLibrary(player2, List.of(second, new Forest()));

            resolve(player1, null, null, ManifestDreadEffect.by(Subjects.eachPlayer()));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class).playerId())
                    .isEqualTo(player1.getId());
            harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
            assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class).playerId())
                    .isEqualTo(player2.getId());
            harness.handleMultipleCardsChosen(player2, List.of(second.getId()));

            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .anyMatch(permanent -> permanent.isFaceDown() && permanent.getCard().getId().equals(first.getId()));
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .anyMatch(permanent -> permanent.isFaceDown() && permanent.getCard().getId().equals(second.getId()));
        }
    }

    @Nested
    @DisplayName("Transform")
    class Transform {

        @Test
        @DisplayName("Cyclonus, Cybertronian Fighter: \"convert it. If you do\" happens after the source transformed")
        void ifYouDoFollowsTheTransform() {
            Permanent delver = harness.addToBattlefieldAndReturn(player1, new DelverOfSecrets());

            StackEntry entry = resolve(player1, null, delver.getId(),
                    new TransformSelfEffect(),
                    new ConditionalEffect(HappenedThisWay.transformed(), new GainLifeEffect(3)));

            assertThat(delver.isTransformed()).isTrue();
            assertThat(gd.getLife(player1.getId())).isEqualTo(23);
            assertThat(entry.getResolutionResults().outcome(StepKind.TRANSFORM).objectIds())
                    .containsExactly(delver.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.TRANSFORM).playerIds())
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("A source with no other face doesn't transform, so its \"if you do\" step does nothing")
        void noBackFaceMeansNothingTransformed() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            StackEntry entry = resolve(player1, null, bears.getId(),
                    new TransformSelfEffect(),
                    new ConditionalEffect(HappenedThisWay.transformed(), new GainLifeEffect(3)));

            assertThat(entry.getResolutionResults().outcome(StepKind.TRANSFORM).happened()).isFalse();
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }
    }

    @Nested
    @DisplayName("Return")
    class Return {

        @Test
        @DisplayName("Recoil: \"return target permanent to its owner's hand. Then that player discards a card\"")
        void thatPlayerIsTheOwner() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            StackEntry entry = resolve(player1, bears.getId(), null, ReturnToHandEffect.target(),
                    new DiscardEffect(1, Subjects.playersThisWay(StepKind.RETURN), true));

            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).playerIds())
                    .containsExactly(player2.getId());
            assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getName)
                    .containsExactly("Grizzly Bears");
        }

        @Test
        @DisplayName("A permanent chosen at the return prompt is the step's result, and \"if you do\" runs after the choice")
        void chosenReturnEndsTheStepOnTheChoice() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new HillGiant());
            harness.setLife(player1, 10);

            StackEntry entry = resolve(player1, null, null,
                    ReturnToHandEffect.oneChosenBy(Subjects.you(),
                            new PermanentIsCreaturePredicate(), "a creature you control"),
                    ifDone(StepKind.RETURN, new GainLifeEffect(3)));
            harness.assertLife(player1, 10);
            harness.handlePermanentChosen(player1, bears.getId());

            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).objectIds())
                    .containsExactly(bears.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).playerIds())
                    .containsExactly(player1.getId());
            harness.assertInHand(player1, "Grizzly Bears");
            harness.assertLife(player1, 13);
        }

        @Test
        @DisplayName("A mandatory return with one candidate takes it without asking, and \"if you do\" sees it returned")
        void loneCandidateIsReturnedUnasked() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.setLife(player1, 10);

            resolve(player1, null, null,
                    ReturnToHandEffect.oneChosenBy(Subjects.you(),
                            new PermanentIsCreaturePredicate(), "a creature you control"),
                    ifDone(StepKind.RETURN, new GainLifeEffect(3)));

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            harness.assertInHand(player1, "Grizzly Bears");
            harness.assertLife(player1, 13);
        }

        @Test
        @DisplayName("A return of up to one asks even with one candidate, which may be declined")
        void upToOneAsksAboutALoneCandidate() {
            harness.addToBattlefield(player1, new GrizzlyBears());

            resolve(player1, null, null, ReturnToHandEffect.chosen(ChoosePermanentsEffect.upTo(1,
                    Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()),
                    "up to one creature to return")));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
            harness.handleMultiplePermanentsChosen(player1, List.of());
            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("With nothing to choose, nothing is returned this way and \"if you do\" does nothing")
        void nothingToReturnIsNoReturn() {
            harness.setLife(player1, 10);

            StackEntry entry = resolve(player1, null, null,
                    ReturnToHandEffect.oneChosenBy(Subjects.you(),
                            new PermanentIsCreaturePredicate(), "a creature you control"),
                    ifDone(StepKind.RETURN, new GainLifeEffect(3)));

            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN)).isEqualTo(StepOutcome.NONE);
            harness.assertLife(player1, 10);
        }

        @Test
        @DisplayName("\"If a Bear was returned this way\" judges the returned permanent as it last existed")
        void returnedPermanentIsJudgedAsItLastExisted() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            harness.setLife(player1, 10);
            CardEffect gainIfBear = new ConditionalEffect(
                    HappenedThisWay.toA(StepKind.RETURN, new PermanentHasSubtypePredicate(CardSubtype.BEAR)),
                    new GainLifeEffect(3));
            CardEffect returnCreature = ReturnToHandEffect.oneChosenBy(Subjects.you(),
                            new PermanentIsCreaturePredicate(), "a creature you control");

            resolve(player1, null, null, returnCreature, gainIfBear);
            harness.handlePermanentChosen(player1, giant.getId());
            harness.assertLife(player1, 10);

            resolve(player1, null, null, returnCreature, gainIfBear);
            harness.assertLife(player1, 13);
        }

        @Test
        @DisplayName("\"Return one of them\": the controller chooses only among the permanents the subject names")
        void choosingOneOfOffersOnlyTheSubjectsPermanents() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            harness.addToBattlefield(player2, new HillGiant());

            resolve(player1, null, null, ReturnToHandEffect.oneOf(
                    Subjects.ownedBy(Subjects.you(), new PermanentIsCreaturePredicate()), "a creature you own"));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .containsExactlyInAnyOrder(bears.getId(), giant.getId());
            harness.handlePermanentChosen(player1, bears.getId());
            harness.assertInHand(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Paradoxical Outcome: \"draw a card for each card returned to your hand this way\" counts only your own cards")
        void countsOnlyTheCardsReturnedToYourHand() {
            Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opponents = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.setLibrary(player1, List.of(new Forest(), new Forest()));

            StackEntry entry = resolve(player1, opponents.getId(), null, ReturnToHandEffect.target(),
                    new DrawCardEffect(AmountThisWay.cardsReturnedToYourHand()));

            assertThat(entry.getResolutionResults().outcome(StepKind.RETURN).amount()).isEqualTo(1);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();

            resolve(player1, own.getId(), null, ReturnToHandEffect.target(),
                    new DrawCardEffect(AmountThisWay.cardsReturnedToYourHand()));

            assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                    .containsExactlyInAnyOrder("Grizzly Bears", "Forest");
        }

        @Test
        @DisplayName("Not every step's count can be narrowed to your own, a return step's only as a count")
        void returnedToYourHandIsACountOfAReturnStep() {
            assertThatThrownBy(() -> new AmountThisWay(StepKind.RETURN, AmountThisWay.Stat.TOUGHNESS, null, true))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new AmountThisWay(StepKind.TRANSFORM, AmountThisWay.Stat.AMOUNT, null, true))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Create token")
    class CreateToken {

        @Test
        @DisplayName("Turntimber Ranger: \"create a 2/2 green Wolf creature token. If you do, put a +1/+1 counter\"")
        void putsACounterAfterTheToken() {
            Permanent ranger = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            StackEntry entry = resolve(player1, null, ranger.getId(),
                    new CreateTokenEffect("Wolf", 2, 2, CardColor.GREEN, List.of(CardSubtype.WOLF), Set.of(), Set.of()),
                    ifDone(StepKind.CREATE_TOKEN, PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));

            assertThat(entry.getResolutionResults().outcome(StepKind.CREATE_TOKEN).amount()).isEqualTo(1);
            assertThat(ranger.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Excise the Imperfect: \"its controller incubates X\" creates the token with X counters for the exiled permanent's controller")
        void xCounterTokenIsCreatedForThePlayerItsControllerNames() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            CreateTokenEffect incubator = new CreateTokenEffect("Incubator", 0, 0, null, List.of(), Set.of(),
                    Set.of(CardType.ARTIFACT));

            resolve(player1, giant.getId(), null, new ExileTargetPermanentEffect(),
                    new CreateXTokenWithXCountersEffect(incubator.forController(Subjects.controllerOf(Subjects.target())),
                            new TargetManaValue(), CounterType.PLUS_ONE_PLUS_ONE, true));

            assertThat(findPermanents(player1, "Incubator")).isEmpty();
            assertThat(findPermanent(player2, "Incubator").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                    .isEqualTo(4);
        }

        @Test
        @DisplayName("X counters put on after creation also go on the token of the player the token controller names")
        void xCountersPutAfterCreationFollowTheTokenController() {
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            CreateTokenEffect construct = new CreateTokenEffect("Construct", 0, 0, null, List.of(), Set.of(),
                    Set.of(CardType.ARTIFACT));

            resolve(player1, bears.getId(), null,
                    new CreateXTokenWithXCountersEffect(construct.forController(Subjects.controllerOf(Subjects.target())),
                            new Fixed(3), CounterType.PLUS_ONE_PLUS_ONE));

            assertThat(findPermanents(player1, "Construct")).isEmpty();
            assertThat(findPermanent(player2, "Construct").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                    .isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("Deal damage")
    class DealDamage {

        @Test
        @DisplayName("Syphon Soul: \"2 damage to each other player. You gain life equal to the damage dealt this way\"")
        void gainsTheDamageDealt() {
            resolve(player1, null, null, DealDamageEffect.to(Subjects.eachOpponent(), 2),
                    new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

            assertThat(gd.getLife(player2.getId())).isEqualTo(18);
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Provoke the Trolls: \"if a creature is dealt damage this way, it gets +5/+0\"")
        void boostsTheCreatureDealtDamage() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            StackEntry entry = resolve(player1, giant.getId(), null,
                    DealDamageEffect.toAnyTarget(new Fixed(1)),
                    BoostEffect.of(Subjects.thisWay(StepKind.DEAL_DAMAGE), 5, 0));

            assertThat(entry.getResolutionResults().outcome(StepKind.DEAL_DAMAGE).objectIds())
                    .containsExactly(giant.getId());
            assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(8);
        }

        @Test
        @DisplayName("Damage to a player is no creature dealt damage this way: the boost names nothing")
        void playerDamageNamesNoCreature() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, player2.getId(), null, DealDamageEffect.toAnyTarget(new Fixed(3)),
                    BoostEffect.of(Subjects.thisWay(StepKind.DEAL_DAMAGE), 5, 0));

            assertThat(gd.getLife(player2.getId())).isEqualTo(17);
            assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(3);
        }

        @Test
        @DisplayName("The Black Arrow: \"if a Dragon is dealt damage this way, destroy it\" spares a creature of another type")
        void filteredSubjectNamesOnlyMatchingPermanents() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, giant.getId(), null, DealDamageEffect.toAnyTarget(new Fixed(1)),
                    new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.DEAL_DAMAGE,
                            new PermanentHasSubtypePredicate(CardSubtype.DRAGON))));

            harness.assertOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("A filtered step result names the matching permanent dealt damage: a Giant dealt damage this way is destroyed")
        void filteredSubjectNamesTheMatchingPermanent() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, giant.getId(), null, DealDamageEffect.toAnyTarget(new Fixed(1)),
                    new DestroyTargetPermanentEffect(Subjects.thisWay(StepKind.DEAL_DAMAGE,
                            new PermanentHasSubtypePredicate(CardSubtype.GIANT))));

            harness.assertNotOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("Marauding Raptor: \"if a Dinosaur is dealt damage this way\" holds only for a matching permanent")
        void happenedToAMatchingPermanent() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, giant.getId(), null, DealDamageEffect.toAnyTarget(new Fixed(1)),
                    new ConditionalEffect(HappenedThisWay.toA(StepKind.DEAL_DAMAGE,
                            new PermanentHasSubtypePredicate(CardSubtype.GIANT)), new GainLifeEffect(2)),
                    new ConditionalEffect(HappenedThisWay.toA(StepKind.DEAL_DAMAGE,
                            new PermanentHasSubtypePredicate(CardSubtype.DRAGON)), new GainLifeEffect(5)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Damage to target permanent begins its own step: \"that much\" reads only its damage, not an earlier step's")
        void targetPermanentDamageBeginsItsOwnStep() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            StackEntry entry = resolve(player1, giant.getId(), null,
                    DealDamageEffect.to(Subjects.eachOpponent(), 2),
                    DealDamageEffect.toTargetPermanent(1),
                    new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE)));

            assertThat(entry.getResolutionResults().outcome(StepKind.DEAL_DAMAGE).objectIds())
                    .containsExactly(giant.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Damage to each matching permanent begins its own step: \"that much\" reads only its damage")
        void eachMatchingDamageBeginsItsOwnStep() {
            assertSetDamageBeginsItsOwnStep(null, DealDamageEffect.toEach(
                    Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()), 1));
        }

        @Test
        @DisplayName("Damage to the defending player's creatures begins its own step: \"that much\" reads only its damage")
        void defendingPlayerCreatureDamageBeginsItsOwnStep() {
            assertSetDamageBeginsItsOwnStep(player2.getId(), DealDamageEffect.toEach(
                    Subjects.controlledBy(Subjects.defendingPlayer(), new PermanentIsCreaturePredicate()), 1));
        }

        @Test
        @DisplayName("Damage to each target begins its own step: \"that much\" reads only its damage")
        void eachTargetDamageBeginsItsOwnStep() {
            assertSetDamageBeginsItsOwnStep(Boolean.TRUE, DealDamageEffect.toEachTarget(new Fixed(1)));
        }

        @Test
        @DisplayName("Mass damage begins its own step: \"that much\" reads only its damage")
        void massDamageBeginsItsOwnStep() {
            assertSetDamageBeginsItsOwnStep(null, DealDamageEffect.toEachCreature(1));
        }

        /**
         * Resolves 2 damage to each opponent, then {@code setDamage} (1 to the Hill Giant), then "you gain life equal to
         * the damage dealt this way". {@code target} is the entry's target: a player id (also the defending player the
         * entry records), {@code Boolean.TRUE} for the Giant, or null.
         */
        private void assertSetDamageBeginsItsOwnStep(Object target, CardEffect setDamage) {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            UUID targetId = target instanceof UUID id ? id : Boolean.TRUE.equals(target) ? giant.getId() : null;

            StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Step results",
                    List.of(DealDamageEffect.to(Subjects.eachOpponent(), 2), setDamage,
                            new GainLifeEffect(new AmountThisWay(StepKind.DEAL_DAMAGE))), targetId, (UUID) null);
            if (target instanceof UUID playerId) {
                entry.setDefendingPlayerId(playerId);
            }
            gd.stack.add(entry);
            harness.passBothPriorities();

            assertThat(giant.getMarkedDamage()).isEqualTo(1);
            assertThat(entry.getResolutionResults().outcome(StepKind.DEAL_DAMAGE).objectIds())
                    .containsExactly(giant.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Damage to a player is no permanent dealt damage this way: a filtered condition fails")
        void playerDamageFailsAFilteredCondition() {
            resolve(player1, player2.getId(), null, DealDamageEffect.toAnyTarget(new Fixed(1)),
                    new ConditionalEffect(HappenedThisWay.toA(StepKind.DEAL_DAMAGE,
                            new PermanentIsCreaturePredicate()), new GainLifeEffect(2)));

            assertThat(gd.getLife(player2.getId())).isEqualTo(19);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }
    }

    @Nested
    @DisplayName("Gain and lose life")
    class Life {

        @Test
        @DisplayName("Gonti's Machinations: \"each opponent loses 3 life. You gain life equal to the life lost this way\"")
        void gainsTheLifeLost() {
            StackEntry entry = resolve(player1, null, null, new LoseLifeEffect(3, Subjects.eachOpponent()),
                    new GainLifeEffect(new AmountThisWay(StepKind.LOSE_LIFE)));

            assertThat(entry.getResolutionResults().outcome(StepKind.LOSE_LIFE).playerIds())
                    .containsExactly(player2.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(23);
            assertThat(entry.getResolutionResults().outcome(StepKind.GAIN_LIFE).amount()).isEqualTo(3);
        }

        @Test
        @DisplayName("Gaining 0 life is no life gained this way")
        void zeroLifeGainedDidNotHappen() {
            harness.setLibrary(player1, List.of(new Forest()));

            resolve(player1, null, null, new GainLifeEffect(0),
                    ifDone(StepKind.GAIN_LIFE, new DrawCardEffect(1)));

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Counters")
    class Counters {

        @Test
        @DisplayName("Counters on target(group) go only on that group's target, not on every target of the entry")
        void targetGroupReadsOnlyItsGroup() {
            Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent boosted = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Step results",
                    List.of(new PutCountersEffect(Subjects.target(1), CounterType.PLUS_ONE_PLUS_ONE, 2)),
                    null, List.of(other.getId(), boosted.getId()));
            gd.stack.add(entry);
            harness.passBothPriorities();

            assertThat(boosted.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Putting counters on target creature records how many and on which creature")
        void putCountersRecordsThem() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            StackEntry entry = resolve(player1, bears.getId(), null,
                    new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2),
                    new GainLifeEffect(new AmountThisWay(StepKind.PUT_COUNTERS)));

            assertThat(entry.getResolutionResults().outcome(StepKind.PUT_COUNTERS).objectIds())
                    .containsExactly(bears.getId());
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Living Artifact: \"remove a vitality counter from it. If you do, you gain 1 life\"")
        void gainsOnlyWhenACounterCameOff() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.VITALITY, 1);
            CardEffect remove = RemoveCountersEffect.fromTarget(CounterType.VITALITY, 1);

            resolve(player1, bears.getId(), null, remove, ifDone(StepKind.REMOVE_COUNTERS, new GainLifeEffect(1)));
            resolve(player1, bears.getId(), null, remove, ifDone(StepKind.REMOVE_COUNTERS, new GainLifeEffect(1)));

            assertThat(bears.getCounterCount(CounterType.VITALITY)).isZero();
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Removing a counter of the kind chosen among several records that removal, not the step before the choice")
        void aChosenKindsRemovalIsTheStep() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            bears.setCounterCount(CounterType.CHARGE, 1);

            resolve(player1, bears.getId(), null, RemoveCountersEffect.fromTarget(),
                    new GainLifeEffect(new AmountThisWay(StepKind.REMOVE_COUNTERS)));
            String charge = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options().stream()
                    .filter(option -> option.contains("charge")).findFirst().orElseThrow();
            harness.handleListChoice(player1, charge);

            assertThat(bears.getCounterCount(CounterType.CHARGE)).isZero();
            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }

        @Test
        @DisplayName("Removing several counters of one kind from target permanent records how many came off")
        void removingSeveralFromATargetIsTheStep() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.LORE, 3);

            resolve(player1, bears.getId(), null, RemoveCountersEffect.fromTarget(CounterType.LORE, 2),
                    new GainLifeEffect(new AmountThisWay(StepKind.REMOVE_COUNTERS)));

            assertThat(bears.getCounterCount(CounterType.LORE)).isEqualTo(1);
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("Removing counters from each matching permanent records how many came off in all")
        void removingFromEachMatchingPermanentIsTheStep() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            bears.setCounterCount(CounterType.TIME, 3);
            forest.setCounterCount(CounterType.TIME, 1);

            resolve(player1, null, null, new RemoveCountersEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                            new PermanentHasCountersPredicate(CounterType.TIME)), CounterType.TIME, 2),
                    new GainLifeEffect(new AmountThisWay(StepKind.REMOVE_COUNTERS)));

            assertThat(bears.getCounterCount(CounterType.TIME)).isEqualTo(1);
            assertThat(forest.getCounterCount(CounterType.TIME)).isZero();
            assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        }

        @Test
        @DisplayName("Removing a counter from each creature you control records how many came off")
        void removingFromEachOwnCreatureIsTheStep() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent otherBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            otherBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

            resolve(player1, null, null, new RemoveCountersEffect(Subjects.controlledBy(Subjects.you(),
                            new PermanentIsCreaturePredicate()), CounterType.PLUS_ONE_PLUS_ONE, 1),
                    new GainLifeEffect(new AmountThisWay(StepKind.REMOVE_COUNTERS)));

            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(otherBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }
    }

    @Nested
    @DisplayName("Choices kept in the order each player made them")
    class OrderedChoices {

        @Test
        @DisplayName("\"Each player chooses one or two creatures ... counters on the first equal to the second's power\"")
        void eachPutsCountersOnTheirFirstEqualToTheirSecondsPower() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            Permanent opponentGiant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

            resolve(player1, null, null,
                    ChoosePermanentsEffect.eachChoosesBetween(Subjects.eachPlayer(), 1, 2,
                            Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                            "one or two creatures"),
                    new PutCountersEffect(Subjects.nthChosenByEach(1), CounterType.PLUS_ONE_PLUS_ONE,
                            new NthChosenPower(2)).placedByEachController().evaluatedForEach());
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));
            harness.handleMultiplePermanentsChosen(player2, List.of(opponentGiant.getId(), opponentBears.getId()));

            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
            assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(opponentGiant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(opponentBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("The second creature's power is read as it last existed once it has left the battlefield")
        void aDepartedSecondChoiceCountsItsLastKnownPower() {
            Permanent anthem = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());

            resolve(player1, null, anthem.getId(),
                    ChoosePermanentsEffect.eachChoosesBetween(Subjects.you(), 1, 2,
                            Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()),
                            "one or two creatures"),
                    new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE)),
                    PutCountersEffect.onSelf(CounterType.CHARGE, new NthChosenPower(2)));
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId(), giant.getId()));

            assertThat(gqs.findPermanentById(gd, giant.getId())).isNull();
            assertThat(anthem.getCounterCount(CounterType.CHARGE)).isEqualTo(4);
        }
    }

    @Nested
    @DisplayName("Vote")
    class Votes {

        private StackEntry vote(String first, String second, CardEffect... readers) {
            List<CardEffect> effects = new java.util.ArrayList<>();
            effects.add(VoteEffect.startingWithYou("Yes", "No"));
            effects.addAll(List.of(readers));
            StackEntry entry = resolve(player1, null, null, effects.toArray(CardEffect[]::new));
            harness.handleListChoice(player1, first);
            harness.handleListChoice(player2, second);
            return entry;
        }

        @Test
        @DisplayName("A vote records each vote, who cast it and for what, in voting order")
        void recordsEachVote() {
            StackEntry entry = vote("Yes", "No");

            StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.VOTE);
            assertThat(outcome.amount()).isEqualTo(2);
            assertThat(outcome.votes()).containsExactly(new StepOutcome.Vote(player1.getId(), "Yes"),
                    new StepOutcome.Vote(player2.getId(), "No"));
            assertThat(outcome.playerIds()).containsExactly(player1.getId(), player2.getId());
        }

        @Test
        @DisplayName("\"For each yes vote\" counts the votes for that option")
        void countsTheVotesForAnOption() {
            vote("Yes", "Yes", new GainLifeEffect(new VotesFor("Yes")), new LoseLifeEffect(new VotesFor("No"),
                    Subjects.you()));

            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("A 1-1 vote is tied: \"more votes\" fails for both, \"more votes or tied\" holds")
        void aSplitVoteIsTied() {
            vote("Yes", "No",
                    new ConditionalEffect(VoteResult.moreVotes("Yes"), new GainLifeEffect(1)),
                    new ConditionalEffect(VoteResult.moreVotes("No"), new GainLifeEffect(2)),
                    new ConditionalEffect(VoteResult.moreVotesOrTied("No"), new GainLifeEffect(4)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        }

        @Test
        @DisplayName("An option with every vote gets more votes; the other neither gets more nor ties, nor has any")
        void aUnanimousVoteIsNotTied() {
            vote("Yes", "Yes",
                    new ConditionalEffect(VoteResult.moreVotes("Yes"), new GainLifeEffect(1)),
                    new ConditionalEffect(VoteResult.moreVotesOrTied("No"), new GainLifeEffect(2)),
                    new ConditionalEffect(VoteResult.anyVotes("No"), new GainLifeEffect(4)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        }
    }

    @Nested
    @DisplayName("Abandon")
    class Abandon {

        @Test
        @DisplayName("Reality Is Mine to Control: \"you may abandon this scheme. If you do\" reads the abandon, which a face-down scheme can't do")
        void readsTheAbandon() {
            RealityIsMineToControl scheme = new RealityIsMineToControl();
            gd.playerCommandZones.get(player1.getId()).add(scheme);
            harness.setLife(player1, 10);

            StackEntry entry = resolveFor(scheme, new SacrificeSelfEffect(),
                    ifDone(StepKind.ABANDON, new GainLifeEffect(3)));

            assertThat(entry.getResolutionResults().outcome(StepKind.ABANDON).objectIds())
                    .containsExactly(scheme.getId());
            assertThat(gd.faceDownCommandZoneCards).contains(scheme.getId());
            harness.assertLife(player1, 13);

            resolveFor(scheme, new SacrificeSelfEffect(), ifDone(StepKind.ABANDON, new GainLifeEffect(3)));

            harness.assertLife(player1, 13);
        }
    }

    @Nested
    @DisplayName("A reflexive ability about what the resolution named")
    class ReflexiveAbout {

        @Test
        @DisplayName("Thorin, Mountain-king: \"that creature deals damage equal to its power\": the ability is about the named creature, which isn't its source")
        void namedPermanentIsTheTriggeringPermanent() {
            Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
            int lifeBefore = gd.getLife(player1.getId());

            resolve(player1, giant.getId(), null,
                    QueueReflexiveAbilityEffect.eachAbout(new GainLifeEffect(new TriggeringPermanentPower()),
                            Subjects.target()));

            assertThat(gd.stack.getLast().getTriggeringPermanentId()).isEqualTo(giant.getId());
            assertThat(gd.stack.getLast().getSourcePermanentId()).isNotEqualTo(giant.getId());
            harness.passBothPriorities();
            harness.assertLife(player1, lifeBefore + 3);
        }

        @Test
        @DisplayName("With no permanent named, the ability is not put on the stack")
        void noNamedPermanentNoAbility() {
            resolve(player1, null, null,
                    QueueReflexiveAbilityEffect.eachAbout(new GainLifeEffect(1), Subjects.thisWay(StepKind.CHOOSE)));

            assertThat(gd.stack).isEmpty();
            harness.assertLife(player1, 20);
        }

        @Test
        @DisplayName("Strax, Sontaran Nurse: \"that player\" is the player the random choice chose, the ability's triggering player")
        void chosenPlayerIsThatPlayer() {
            resolve(player1, null, null, new ChoosePlayerAtRandomEffect(Subjects.eachOpponent()),
                    QueueReflexiveAbilityEffect.aboutPlayer(new GainLifeEffect(1),
                            Subjects.playersThisWay(StepKind.CHOOSE)));

            assertThat(gd.stack.getLast().getTriggeringPlayerId()).isEqualTo(player2.getId());
        }
    }

    @Nested
    @DisplayName("A player chosen at random that the attachments could be attached to")
    class RandomPlayerThatCanHost {

        @Test
        @DisplayName("Only a player the Aura could enchant is chosen: an \"enchant opponent\" Aura never picks its controller")
        void onlyPlayersTheAuraCouldEnchant() {
            Permanent curse = harness.addToBattlefieldAndReturn(player1, new Archnemesis());
            curse.setAttachedTo(player2.getId());

            for (int i = 0; i < 10; i++) {
                StackEntry entry = resolve(player1, null, curse.getId(),
                        new ChoosePlayerAtRandomEffect(Subjects.eachPlayer()).thatCanHost(Subjects.source()));

                assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds())
                        .containsExactly(player2.getId());
            }
        }

        @Test
        @DisplayName("With no player the attachment could be attached to, nobody is chosen and the attach does nothing")
        void nobodyWhenNoneCouldHost() {
            Permanent curse = harness.addToBattlefieldAndReturn(player1, new Archnemesis());
            curse.setAttachedTo(player2.getId());

            StackEntry entry = resolve(player1, null, curse.getId(),
                    new ChoosePlayerAtRandomEffect(Subjects.except(Subjects.eachOpponent(), Subjects.enchantedPlayer()))
                            .thatCanHost(Subjects.source()),
                    AttachSourceEquipmentToTargetCreatureEffect.toPlayer(Subjects.source(),
                            Subjects.playersThisWay(StepKind.CHOOSE)));

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE)).isEqualTo(StepOutcome.NONE);
            assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
        }

        @Test
        @DisplayName("A permanent that is no Aura can be attached to no player, so nobody is chosen")
        void nobodyForANonAura() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            StackEntry entry = resolve(player1, null, bears.getId(),
                    new ChoosePlayerAtRandomEffect(Subjects.eachPlayer()).thatCanHost(Subjects.source()));

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE)).isEqualTo(StepOutcome.NONE);
        }

        @Test
        @DisplayName("The chosen player is the one the attach verb attaches the Aura to")
        void attachesToTheChosenPlayer() {
            Permanent curse = harness.addToBattlefieldAndReturn(player1, new MaddeningHex());
            curse.setAttachedTo(player1.getId());

            resolve(player1, null, curse.getId(),
                    new ChoosePlayerAtRandomEffect(Subjects.except(Subjects.eachPlayer(), Subjects.enchantedPlayer()))
                            .thatCanHost(Subjects.source()),
                    AttachSourceEquipmentToTargetCreatureEffect.toPlayer(Subjects.source(),
                            Subjects.playersThisWay(StepKind.CHOOSE)));

            assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
        }
    }

    @Nested
    @DisplayName("Reading rules")
    class Reading {

        @Test
        @DisplayName("\"If you don't\" is the negation: it applies when the earlier step did nothing")
        void ifYouDont() {
            harness.setLibrary(player1, List.of());

            resolve(player1, null, null, new DrawCardEffect(1),
                    new ConditionalEffect(new NotCondition(HappenedThisWay.drew()), new GainLifeEffect(2)));

            assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        }

        @Test
        @DisplayName("A later step of the same kind replaces the earlier step's result, even when it did nothing")
        void aLaterStepReplacesTheEarlierResult() {
            harness.setLibrary(player1, List.of(new Forest()));

            StackEntry entry = resolve(player1, null, null, new DrawCardEffect(1), new DrawCardEffect(1),
                    ifDone(StepKind.DRAW, new GainLifeEffect(5)));

            assertThat(entry.getResolutionResults().outcome(StepKind.DRAW)).isEqualTo(StepOutcome.NONE);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        @Test
        @DisplayName("A subject that duplicates an existing step-result subject is refused")
        void duplicateSubjectsAreRefused() {
            assertThatThrownBy(() -> Subjects.thisWay(StepKind.CREATE_TOKEN))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("createdThisResolution");
            assertThatThrownBy(() -> Subjects.thisWay(StepKind.DESTROY))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> Subjects.playersThisWay(StepKind.DEAL_DAMAGE))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("playersDealtDamageThisResolution");
        }
    }

    @Nested
    @DisplayName("Conjure")
    class Conjure {

        private CardEffect conjureBearsThenIfManaValueAtMost(int manaValue) {
            return SequenceEffect.of(
                    ConjureCardsEffect.named("LEB", "200", ConjureDestination.intoHand()),
                    new ConditionalEffect(HappenedThisWay.toACard(StepKind.CONJURE,
                            new CardMaxManaValuePredicate(manaValue)), new GainLifeEffect(3)));
        }

        @Test
        @DisplayName("Viconia, Disciple of Rebirth: \"if it has mana value 3 or less\" reads the card conjured into the hand")
        void conjuredCardIsJudgedByItsManaValue() {
            resolve(player1, null, null, conjureBearsThenIfManaValueAtMost(2));

            harness.assertInHand(player1, "Grizzly Bears");
            harness.assertLife(player1, 23);
        }

        @Test
        @DisplayName("A conjured card of a greater mana value doesn't meet the conjure step's card filter")
        void conjuredCardOfAGreaterManaValueDoesNotMatch() {
            resolve(player1, null, null, conjureBearsThenIfManaValueAtMost(1));

            harness.assertInHand(player1, "Grizzly Bears");
            harness.assertLife(player1, 20);
        }
    }
}
