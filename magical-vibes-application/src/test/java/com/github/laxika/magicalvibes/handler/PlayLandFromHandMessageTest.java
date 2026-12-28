package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.a.AetherStorm;
import com.github.laxika.magicalvibes.cards.b.BalaGedRecovery;
import com.github.laxika.magicalvibes.cards.b.BrightclimbPathway;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GladeOfThePumpSpells;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JwariDisruption;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Omniscience;
import com.github.laxika.magicalvibes.cards.s.SenTriplets;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StompingGround;
import com.github.laxika.magicalvibes.cards.v.VastwoodFortification;
import com.github.laxika.magicalvibes.cards.z.ZoeticCavern;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A land card in a hand is played by the message the client sends for any card it clicks there: the one that begins a
 * cast. Playing it is a special action that uses no stack (CR 116.2a, 305.1).
 */
@CardUsed({AetherStorm.class, BalaGedRecovery.class, BrightclimbPathway.class, DogWalker.class, Forest.class,
        GladeOfThePumpSpells.class, GrizzlyBears.class, Island.class, JwariDisruption.class, KazanduMammoth.class,
        Mountain.class, Omniscience.class, SenTriplets.class, Shock.class,
        StompingGround.class, VastwoodFortification.class, ZoeticCavern.class})
@DisplayName("Playing a land from a hand with the message that begins a cast")
class PlayLandFromHandMessageTest extends BeginCastMessageTestBase {

    @Test
    @DisplayName("A basic land is put onto the battlefield without a question, and isn't cast")
    void basicLand() throws Exception {
        harness.setHand(player1, List.of(new GrizzlyBears(), new Forest()));

        click(player1, 1);

        assertLandPlayed(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A second land in a turn is refused with an error, and stays in the hand")
    void secondLandIsRefused() throws Exception {
        harness.setHand(player1, List.of(new Forest(), new Forest()));

        click(player1, 0);
        click(player1, 0);

        verify(connection).sendMessage(isA(ErrorMessage.class));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A modal double-faced land asks which of its faces is played, and plays the back face")
    void bothFacesAreLands() throws Exception {
        harness.setHand(player1, List.of(new BrightclimbPathway()));

        click(player1, 0);

        assertThat(harness.optionLabels(player1)).containsExactly("Play Brightclimb Pathway", "Play Grimclimb Pathway");
        harness.handleListChoice(player1, "Play Grimclimb Pathway");
        assertLandPlayed(player1, "Grimclimb Pathway");
    }

    @Test
    @DisplayName("The front face of a modal double-faced land can be chosen as well")
    void frontLandFace() throws Exception {
        harness.setHand(player1, List.of(new BrightclimbPathway()));

        click(player1, 0);
        harness.handleListChoice(player1, "Play Brightclimb Pathway");

        assertLandPlayed(player1, "Brightclimb Pathway");
    }

    @Test
    @DisplayName("A creature card with a land on its back asks whether it is cast or played; played, it isn't a spell")
    void spellOrLandPlaysTheLand() throws Exception {
        harness.setHand(player1, List.of(new KazanduMammoth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        click(player1, 0);

        assertThat(harness.optionLabels(player1)).containsExactly("Cast Kazandu Mammoth", "Play Kazandu Valley");
        harness.handleListChoice(player1, "Play Kazandu Valley");
        assertLandPlayed(player1, "Kazandu Valley");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("A creature card with a land on its back is cast when that is chosen, and the land play is kept")
    void spellOrLandCastsTheSpell() throws Exception {
        harness.setHand(player1, List.of(new KazanduMammoth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        click(player1, 0);
        harness.handleListChoice(player1, "Cast Kazandu Mammoth");

        assertNoError();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Kazandu Mammoth"));
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @Test
    @DisplayName("The spell is offered beside the land when untapped lands could pay for it")
    void untappedLandsCountForTheSpell() throws Exception {
        harness.setHand(player1, List.of(new KazanduMammoth()));
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Forest());
        }

        click(player1, 0);

        assertThat(harness.optionLabels(player1)).containsExactly("Cast Kazandu Mammoth", "Play Kazandu Valley");
    }

    @Test
    @DisplayName("Only the land is left when the spell can't be paid for, so it is played unasked")
    void unaffordableSpellLeavesTheLand() throws Exception {
        harness.setHand(player1, List.of(new KazanduMammoth()));

        click(player1, 0);

        assertLandPlayed(player1, "Kazandu Valley");
    }

    @Test
    @DisplayName("Only the land is left when creature spells can't be cast, so it is played unasked")
    void prohibitedSpellLeavesTheLand() throws Exception {
        harness.addToBattlefield(player2, new AetherStorm());
        harness.setHand(player1, List.of(new KazanduMammoth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        click(player1, 0);

        assertLandPlayed(player1, "Kazandu Valley");
    }

    @Test
    @DisplayName("Only the spell is left once the turn's land play is used up, so it is cast unasked")
    void usedLandPlayLeavesTheSpell() throws Exception {
        harness.setHand(player1, List.of(new Forest(), new KazanduMammoth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        click(player1, 0);
        click(player1, 0);

        assertNoError();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Kazandu Mammoth"));
    }

    @Test
    @DisplayName("A cast that names its mana cost rather than a free cast still offers the land, and pays for the spell")
    void namingTheManaCostOffersBoth() throws Exception {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new KazanduMammoth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        begin(player1, forCost(0, HandAlternativeCost.MANA_COST_ID));
        assertThat(harness.optionLabels(player1)).containsExactly("Cast Kazandu Mammoth", "Play Kazandu Valley");
        harness.handleListChoice(player1, "Cast Kazandu Mammoth");

        assertNoError();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A land isn't played unasked when its message names the mana cost of a spell that can't be paid")
    void namingAnUnpayableManaCostAsks() throws Exception {
        harness.setHand(player1, List.of(new KazanduMammoth()));

        begin(player1, forCost(0, HandAlternativeCost.MANA_COST_ID));

        assertNoError();
        assertThat(harness.optionLabels(player1)).containsExactly("Play Kazandu Valley");
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A land card with morph is played as a land when its message names no cost")
    void landWithMorphIsPlayed() throws Exception {
        harness.setHand(player1, List.of(new ZoeticCavern()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        click(player1, 0);

        assertLandPlayed(player1, "Zoetic Cavern");
        assertThat(findPermanent(player1, "Zoetic Cavern").isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("A land card with morph is cast face down when its message says so")
    void landWithMorphIsCastFaceDown() throws Exception {
        harness.setHand(player1, List.of(new ZoeticCavern()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        begin(player1, faceDown(0));

        assertNoError();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastFaceDown()).isTrue());
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A land that asks to pay life as it enters asks it, and enters untapped when it is paid")
    void landThatEntersWithAChoice() throws Exception {
        harness.setHand(player1, List.of(new StompingGround()));
        int life = gd.getLife(player1.getId());

        click(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertLandPlayed(player1, "Stomping Ground");
        assertThat(findPermanent(player1, "Stomping Ground").isTapped()).isFalse();
        assertThat(gd.getLife(player1.getId())).isEqualTo(life - 2);
    }

    @Test
    @DisplayName("A land with a mana cost its player can still make mana for asks for the payment, then is played")
    void landWithAManaCost() throws Exception {
        Permanent forest = null;
        for (int i = 0; i < 3; i++) {
            forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        }
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));

        click(player1, 0);
        assertThat(harness.optionLabels(player1)).containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY_FOR_LAND);
        assertThat(gd.interaction.activeInteraction()).extracting("prompt").asString()
                .endsWith("then pay, or don't play it.");
        for (int i = 0; i < 3; i++) {
            harness.tapPermanent(player1, i);
        }
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertNoError();
        assertThat(forest.isTapped()).isTrue();
        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A land in an opponent's hand revealed by Sen Triplets is played from there")
    void landFromAnotherPlayersHand() throws Exception {
        harness.addToBattlefield(player1, new SenTriplets());
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        mainPhaseOf(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Shock(), new BrightclimbPathway()));

        begin(player1, new BeginCastRequest(1, player2.getId(), null, null, null, null, null, null, null, null, null,
                null, null, null, null));
        harness.handleListChoice(player1, "Play Grimclimb Pathway");

        assertLandPlayed(player1, "Grimclimb Pathway");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A player controlling another plays a land from that player's hand for them")
    void landPlayedForAControlledPlayer() throws Exception {
        gd.controlPlayer("Test", null, player2.getId(), player1.getId(), Duration.PERMANENT, false);
        harness.setHand(player1, List.of(new BrightclimbPathway()));
        harness.setHand(player2, List.of(new Shock()));

        click(player2, 0);
        harness.handleListChoice(player2, "Play Brightclimb Pathway");

        assertLandPlayed(player1, "Brightclimb Pathway");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A land with a mana cost stays in the hand, its land play unused, when its player doesn't pay")
    void landWithAManaCostNotPaidFor() throws Exception {
        untapped(Forest::new, 3);
        harness.setHand(player1, List.of(new GladeOfThePumpSpells()));

        click(player1, 0);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY_FOR_LAND);

        assertNoError();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @Test
    @DisplayName("A creature card without morph can't be cast face down")
    void onlyMorphCardsAreCastFaceDown() throws Exception {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        begin(player1, faceDown(0));

        verify(connection).sendMessage(isA(ErrorMessage.class));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature card with morph cast face down costs {3} rather than its mana cost")
    void creatureCastFaceDown() throws Exception {
        harness.setHand(player1, List.of(new DogWalker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        begin(player1, faceDown(0));

        assertNoError();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastFaceDown()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A face-down cast its player can still make mana for asks for the payment")
    void faceDownCastAsksForPayment() throws Exception {
        untapped(Forest::new, 3);
        harness.setHand(player1, List.of(new ZoeticCavern()));

        begin(player1, faceDown(0));
        assertThat(harness.optionLabels(player1)).containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        for (int i = 0; i < 3; i++) {
            harness.tapPermanent(player1, i);
        }
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertNoError();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastFaceDown()).isTrue());
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    private CardView onlyCardInHand() {
        return harness.publishedGameState(player1).hand().getFirst();
    }

    @Test
    @DisplayName("A land with morph lists its face-down cast beside the land play while both are possible")
    void landWithMorphBothWays() {
        untapped(Forest::new, 3);
        harness.setHand(player1, List.of(new ZoeticCavern()));

        assertThat(onlyCardInHand().landOnlyFaceDown()).isFalse();
        assertThat(onlyCardInHand().alternativeCosts()).hasSize(1);
    }

    @Test
    @DisplayName("A land with morph its player can't pay {3} for lists only the land play")
    void landWithMorphOnlyPlayed() {
        untapped(Forest::new, 2);
        harness.setHand(player1, List.of(new ZoeticCavern()));

        assertThat(onlyCardInHand().landOnlyFaceDown()).isFalse();
        assertThat(onlyCardInHand().alternativeCosts()).isEmpty();
        assertThat(onlyCardInHand().hasAlternateCastingCost()).isFalse();
    }

    @Test
    @DisplayName("A land with morph says it can only be cast face down once the turn's land play is used up")
    void landWithMorphOnlyFaceDown() {
        untapped(Forest::new, 2);
        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);
        harness.setHand(player1, List.of(new ZoeticCavern()));

        assertThat(onlyCardInHand().landOnlyFaceDown()).isTrue();
        assertThat(onlyCardInHand().alternativeCosts()).hasSize(1);
    }

    private static Stream<Arguments> spellsWithALandBack() {
        return Stream.of(
                Arguments.of((Supplier<Card>) VastwoodFortification::new, (Supplier<Card>) Forest::new, 1),
                Arguments.of((Supplier<Card>) BalaGedRecovery::new, (Supplier<Card>) Forest::new, 3),
                Arguments.of((Supplier<Card>) JwariDisruption::new, (Supplier<Card>) Island::new, 2));
    }

    @ParameterizedTest(name = "spell {index}")
    @MethodSource("spellsWithALandBack")
    @DisplayName("A spell with a land on its back and no legal target isn't offered once the land play is used up")
    void spellWithoutATargetIsNotOffered(Supplier<Card> spell, Supplier<Card> land, int lands) {
        untapped(land, lands - 1);
        harness.setHand(player1, List.of(land.get()));
        harness.playLand(player1, 0);
        harness.setHand(player1, List.of(spell.get()));

        assertThat(marked(harness.publishedGameState(player1))).isEmpty();
    }

    @ParameterizedTest(name = "spell {index}")
    @MethodSource("spellsWithALandBack")
    @DisplayName("A spell with a land on its back and no legal target is played as the land without a question")
    void spellWithoutATargetIsPlayedAsTheLand(Supplier<Card> spell, Supplier<Card> land, int lands) throws Exception {
        untapped(land, lands);
        Card card = spell.get();
        harness.setHand(player1, List.of(card));

        assertThat(marked(harness.publishedGameState(player1))).containsExactly(0);
        click(player1, 0);

        assertLandPlayed(player1, card.getBackFaceCard().getName());
    }

    @Test
    @DisplayName("A spell with a land on its back asks for its target once it is chosen, never whether it is the land")
    void spellFaceAsksNoMode() throws Exception {
        untapped(Forest::new, 1);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new VastwoodFortification()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        click(player1, 0);
        assertThat(harness.optionLabels(player1)).containsExactly("Cast Vastwood Fortification", "Play Vastwood Thicket");
        harness.handleListChoice(player1, "Cast Vastwood Fortification");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bears.getId());

        assertNoError();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Vastwood Fortification"));
        harness.passBothPriorities();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private static Set<Integer> marked(GameStateMessage state) {
        Set<Integer> marked = new TreeSet<>(state.playableCardIndices());
        marked.addAll(state.potentialPlayableCardIndices());
        return marked;
    }

    private static List<Card> mixedHand() {
        return List.of(new Forest(), new BrightclimbPathway(), new KazanduMammoth(), new ZoeticCavern(),
                new StompingGround(), new GladeOfThePumpSpells(), new GrizzlyBears(), new Shock());
    }

    /**
     * Begins the card at {@code index} of player one's hand, face down when its view says it is no land play: the
     * published state marks the indices {@code playable}, and each of those begins without an error, while a land it
     * doesn't mark is refused.
     */
    private void assertAcceptedAsOffered(int index, List<Integer> playable) throws Exception {
        GameStateMessage state = harness.publishedGameState(player1);
        assertThat(marked(state)).containsExactlyElementsOf(playable);
        Card card = gd.playerHands.get(player1.getId()).get(index);

        begin(player1, state.hand().get(index).landOnlyFaceDown() ? faceDown(index) : BeginCastRequest.fromHand(index));

        if (playable.contains(index)) {
            assertNoError();
            assertThat(gd.interaction.isAwaitingInput() || !gd.playerHands.get(player1.getId()).contains(card))
                    .isTrue();
        } else if (card.hasType(CardType.LAND)) {
            verify(connection).sendMessage(isA(ErrorMessage.class));
            assertThat(gd.playerHands.get(player1.getId())).contains(card);
        }
    }

    private void untapped(Supplier<Card> land, int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, land.get());
        }
    }

    @ParameterizedTest(name = "card {0}")
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    @DisplayName("Before the turn's land play, each card marked playable in the hand begins and no other land does")
    void acceptedAsOfferedBeforeTheLandPlay(int index) throws Exception {
        untapped(Forest::new, 3);
        harness.setHand(player1, mixedHand());

        assertAcceptedAsOffered(index, List.of(0, 1, 2, 3, 4, 5, 6));
    }

    @ParameterizedTest(name = "card {0}")
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    @DisplayName("After the turn's land play, each card marked playable in the hand begins and no other land does")
    void acceptedAsOfferedAfterTheLandPlay(int index) throws Exception {
        untapped(Forest::new, 2);
        // Zoetic Cavern can still be cast face down.
        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);
        harness.setHand(player1, mixedHand());

        assertAcceptedAsOffered(index, List.of(2, 3, 6));
    }

    @ParameterizedTest(name = "card {0}")
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
    @DisplayName("On the opponent's turn, each card marked playable in the hand begins and no other land does")
    void acceptedAsOfferedOnTheOpponentsTurn(int index) throws Exception {
        untapped(Mountain::new, 3);
        harness.setHand(player1, mixedHand());
        mainPhaseOf(player2);
        harness.passPriority(player2);

        assertAcceptedAsOffered(index, List.of(7));
    }
}
