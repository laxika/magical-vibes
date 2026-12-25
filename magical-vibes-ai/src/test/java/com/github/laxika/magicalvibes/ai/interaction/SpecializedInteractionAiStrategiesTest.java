package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.PendingActivation;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ScrycastCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.effect.BidLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpecializedInteractionAiStrategiesTest {

    private UUID aiPlayerId;
    private GameData gameData;
    private AiGameActions actions;
    private AiInteractionContext context;

    @BeforeEach
    void setUp() {
        aiPlayerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "specialized-ai", aiPlayerId, "AI");
        gameData.playerHands.put(aiPlayerId, new ArrayList<>());
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>());
        gameData.playerDecks.put(aiPlayerId, new ArrayList<>());
        gameData.playerSideboards.put(aiPlayerId, new ArrayList<>());
        actions = mock(AiGameActions.class);
        // The engine judges a payment by what it is for; with no rules, by its kind alone.
        when(actions.manaSpendContext(any(), any(), any()))
                .thenAnswer(call -> ManaSpendContext.of(call.<ManaPaidFor>getArgument(2).purpose()));
        context = new AiInteractionContext(
                gameData,
                gameData.id,
                aiPlayerId,
                mock(GameQueryService.class),
                actions);
    }

    @Test
    @DisplayName("Scry answer casts with Scrycast only a card the scry offers")
    void scryCastsOnlyAnOfferedScrycastCard() throws Exception {
        Card scrycastCard = new Card();
        scrycastCard.addCastingOption(new ScrycastCast("{0}"));
        var notOffered = new PendingInteraction.Scry(aiPlayerId, List.of(scrycastCard), false, aiPlayerId, true);
        var offered = new PendingInteraction.Scry(aiPlayerId, List.of(scrycastCard), false, aiPlayerId, true,
                List.of(0));

        AiInteractionStrategies.forInteraction(notOffered).answer(notOffered, context);
        AiInteractionStrategies.forInteraction(offered).answer(offered, context);

        ArgumentCaptor<InteractionAnswer> answers = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(actions, org.mockito.Mockito.times(2)).answerInteraction(answers.capture());
        assertThat(answers.getAllValues()).containsExactly(
                new InteractionAnswer.ScryOrder(List.of(0), List.of(), null),
                new InteractionAnswer.ScryOrder(List.of(), List.of(), 0));
    }

    @Test
    void commandZoneChoiceSelectsOneOfferedCommander() throws Exception {
        UUID first = UUID.randomUUID();
        var interaction = new PendingInteraction.CommandZoneCardChoice(
                aiPlayerId, List.of(first, UUID.randomUUID()), "Choose a commander");

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void outsideGameExchangeSelectsOneOfferedCard() throws Exception {
        Card card = new Card();
        var interaction = new PendingInteraction.ExchangeOutsideGameCardChoice(
                aiPlayerId, List.of(card), null);

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of(card.getId())));
    }

    @Test
    void exileProcessingChoosesTwoCards() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var interaction = new PendingInteraction.TwoOpponentOwnedExiledCardsToGraveyardChoice(
                aiPlayerId, List.of(first, second, UUID.randomUUID()));
        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);
        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of(first, second)));
    }

    @Test
    void exileProcessingDeclinesWhenOnlyOneCardIsAvailable() throws Exception {
        var interaction = new PendingInteraction.TwoOpponentOwnedExiledCardsToGraveyardChoice(
                aiPlayerId, List.of(UUID.randomUUID()));
        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);
        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of()));
    }

    @Test
    void singleExileProcessingChoosesOneCard() throws Exception {
        UUID first = UUID.randomUUID();
        var interaction = new PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice(
                aiPlayerId, List.of(first, UUID.randomUUID()));
        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);
        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void exileProcessingCostChoosesOneCard() throws Exception {
        UUID first = UUID.randomUUID();
        var interaction = new PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice(
                aiPlayerId, List.of(first, UUID.randomUUID()));
        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);
        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void turtlesForeverSearchChoosesDifferentNamesAcrossBothSources() throws Exception {
        Card first = card("First", "{1}");
        Card duplicate = card("First", "{1}");
        Card second = card("Second", "{2}");
        Card third = card("Third", "{3}");
        Card fourth = card("Fourth", "{4}");
        Card fifth = card("Fifth", "{5}");
        var interaction = new PendingInteraction.TurtlesForeverSearchChoice(
                aiPlayerId, List.of(first, duplicate, second, third, fourth, fifth),
                List.of(first.getId(), duplicate.getId(), second.getId()),
                List.of(third.getId(), fourth.getId(), fifth.getId()));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId())));
    }

    @Test
    void turtlesForeverOpponentChoosesExactlyTwoOfferedCards() throws Exception {
        Card first = card("First", "{1}");
        Card second = card("Second", "{2}");
        var interaction = new PendingInteraction.TurtlesForeverOpponentChoice(
                aiPlayerId, UUID.randomUUID(),
                List.of(first, second, card("Third", "{3}"), card("Fourth", "{4}")));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.CardsChosen(
                List.of(first.getId(), second.getId())));
    }

    @Test
    void adNauseamDeclinesWhenTheNextCardWouldBeLethal() throws Exception {
        gameData.playerLifeTotals.put(aiPlayerId, 3);
        gameData.playerDecks.get(aiPlayerId).add(card("Lethal", "{3}"));

        new AdNauseamRepeatChoiceAiStrategy().answer(
                new PendingInteraction.AdNauseamRepeatChoice(aiPlayerId, "Ad Nauseam"), context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.MayAbilityChosen(false));
    }

    @Test
    @DisplayName("Chooses to search its library when asked whether to search")
    void maySearchLibraryChoiceSearches() throws Exception {
        var interaction = new PendingInteraction.MaySearchLibraryChoice(aiPlayerId,
                LibrarySearchParams.builder(aiPlayerId, List.of()).canFailToFind(true).build(),
                "Search your library for up to 1 basic land card.");

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.MayAbilityChosen(true));
    }

    @Test
    @DisplayName("Searches its library too when an and/or search asks for its zones")
    void andOrSearchZonesChoiceSearchesTheLibrary() throws Exception {
        var interaction = new PendingInteraction.AndOrSearchZonesChoice(
                new PendingInteraction.SearchLibraryAndOrGraveyardChoice(aiPlayerId, List.of(), Set.of(),
                        true, "creature card"),
                Set.of(Zone.GRAVEYARD));

        AiInteractionStrategies.forInteraction(interaction).answer(interaction, context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.MayAbilityChosen(true));
    }

    @Test
    void sylvanLibraryPutsBackEligibleCardsInsteadOfPayingLife() throws Exception {
        Card first = card("First", "{1}");
        Card second = card("Second", "{2}");
        gameData.playerHands.get(aiPlayerId).addAll(List.of(first, second));

        new SylvanLibraryChoiceAiStrategy().answer(
                new PendingInteraction.SylvanLibraryChoice(
                        aiPlayerId, List.of(first.getId(), second.getId()), 0, 2),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(
                        List.of(first.getId(), second.getId())));
    }

    @Test
    void libraryRevealRespectsZeroMaximum() throws Exception {
        UUID validCardId = UUID.randomUUID();

        new LibraryRevealChoiceAiStrategy().answer(
                new PendingInteraction.LibraryRevealChoice(
                        aiPlayerId, List.of(), List.of(validCardId), false, false,
                        false, false, false, 0, null, 0, "Choose up to zero cards."),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of()));
    }

    @Test
    @DisplayName("Library reveal keeps the chosen cards within a total mana value bound")
    void libraryRevealRespectsTotalManaValueBound() throws Exception {
        Card threeDrop = card("Three drop", "{2}{B}");
        Card twoDrop = card("Two drop", "{1}{G}");
        Card oneDrop = card("One drop", "{W}");
        Card fourDrop = card("Four drop", "{4}");

        new LibraryRevealChoiceAiStrategy().answer(
                revealChoice(List.of(threeDrop, twoDrop, oneDrop, fourDrop), 0, 4, 4, false),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(fourDrop.getId())));
    }

    @Test
    @DisplayName("Library reveal falls back to cheaper cards when the bound would leave it below the minimum")
    void libraryRevealReachesMinimumUnderTotalManaValueBound() throws Exception {
        Card fourDrop = card("Four drop", "{4}");
        Card twoDrop = card("Two drop", "{2}");
        Card otherTwoDrop = card("Other two drop", "{2}");

        new LibraryRevealChoiceAiStrategy().answer(
                revealChoice(List.of(fourDrop, twoDrop, otherTwoDrop), 2, 3, 4, false),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(twoDrop.getId(), otherTwoDrop.getId())));
    }

    @Test
    @DisplayName("Library reveal never chooses two cards with the same power when powers must differ")
    void libraryRevealRespectsDistinctPowers() throws Exception {
        Card firstTwoPower = card("First two power", "{1}");
        Card secondTwoPower = card("Second two power", "{1}");
        Card threePower = card("Three power", "{1}");
        when(context.gameQueryService().getEffectiveCardPower(gameData, firstTwoPower)).thenReturn(2);
        when(context.gameQueryService().getEffectiveCardPower(gameData, secondTwoPower)).thenReturn(2);
        when(context.gameQueryService().getEffectiveCardPower(gameData, threePower)).thenReturn(3);

        new LibraryRevealChoiceAiStrategy().answer(
                revealChoice(List.of(firstTwoPower, secondTwoPower, threePower), 0, 3, null, true),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(firstTwoPower.getId(), threePower.getId())));
    }

    @Test
    void multiZoneExileRespectsMaximum() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();

        new MultiZoneExileChoiceAiStrategy().answer(
                new PendingInteraction.MultiZoneExileChoice(
                        aiPlayerId, List.of(first, second, third), 2,
                        UUID.randomUUID(), aiPlayerId, "Plains"),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(first, second)));
    }

    @Test
    void brilliantUltimatumPileStrategiesProduceLegalAnswers() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();

        new BrilliantUltimatumPileSeparationChoiceAiStrategy().answer(
                new PendingInteraction.BrilliantUltimatumPileSeparationChoice(
                        aiPlayerId, List.of(first, second, third)),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void activatedAbilityGraveyardExileCostChoosesMaximumX() throws Exception {
        Card expensive = card("Expensive", "{5}");
        Card firstCheap = card("First cheap", "{1}");
        Card secondCheap = card("Second cheap", "{2}");

        new ActivatedAbilityGraveyardExileCostChoiceAiStrategy().answer(
                new PendingInteraction.ActivatedAbilityGraveyardExileCostChoice(
                        aiPlayerId, List.of(expensive, firstCheap, secondCheap),
                        "Choose cards to exile.", 0, 2, false),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(
                        List.of(firstCheap.getId(), secondCheap.getId())));
    }

    @Test
    void craftMaterialChoiceChoosesTheRequiredCards() throws Exception {
        Card first = card("First", "{1}");
        Card second = card("Second", "{2}");

        new CraftMaterialChoiceAiStrategy().answer(
                new PendingInteraction.CraftMaterialChoice(
                        aiPlayerId, List.of(first, second), 1, 1,
                        "Choose an artifact to exile."),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(first.getId())));
    }

    @Test
    @DisplayName("An activation's Phyrexian mana is paid with as little life as its floating mana allows")
    void phyrexianManaOfAnActivationIsPaidWithMana() throws Exception {
        gameData.pendingActivation = new PendingActivation(aiPlayerId,
                ActivationRequest.from(new ActivationSource.OnBattlefield(UUID.randomUUID())).build(), null);

        new XValueChoiceAiStrategy().answer(new PendingInteraction.XValueChoice(
                aiPlayerId, 1, 2, "How many?", "Test card", false, null), context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(1));
    }

    @Test
    void graveyardExileCostChoosesAnAffordableCardWhenTheAbilityPaysItsManaCost() throws Exception {
        UUID sourceId = UUID.randomUUID();
        Permanent source = mock(Permanent.class);
        when(source.getId()).thenReturn(sourceId);
        ActivatedAbility ability = new ActivatedAbility(
                false,
                null,
                List.of(ExileCardsFromGraveyardCost.one(CardType.CREATURE)
                        .with(ExileCardsFromGraveyardCost.OneCardRider.PAY_ITS_MANA_COST)),
                "Choose a creature and pay its mana cost.");
        when(context.gameQueryService().findPermanentById(gameData, sourceId)).thenReturn(source);
        when(actions.getEffectiveActivatedAbilities(gameData, source)).thenReturn(List.of(ability));

        Card affordable = card("Affordable", "{1}");
        affordable.setType(CardType.CREATURE);
        Card expensive = card("Expensive", "{5}");
        expensive.setType(CardType.CREATURE);
        gameData.playerGraveyards.put(aiPlayerId, new ArrayList<>(List.of(affordable, expensive)));
        ManaPool manaPool = new ManaPool();
        manaPool.add(ManaColor.COLORLESS);
        gameData.playerManaPools.put(aiPlayerId, manaPool);
        gameData.pendingActivation = new PendingActivation(aiPlayerId,
                ActivationRequest.from(new ActivationSource.OnBattlefield(sourceId)).build(), CostKey.ability(0));

        new GraveyardExileCostChoiceAiStrategy().answer(
                new PendingInteraction.GraveyardExileCostChoice(
                        aiPlayerId, List.of(0, 1), "Choose a creature to exile."),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.GraveyardCardChosen(0));
    }

    @Test
    void xValueChoiceReservesFixedManaComponents() throws Exception {
        ManaPool manaPool = new ManaPool();
        manaPool.add(ManaColor.RED, 4);
        gameData.playerManaPools.put(aiPlayerId, manaPool);

        new XValueChoiceAiStrategy().answer(
                new PendingInteraction.XValueChoice(
                        aiPlayerId, 7, "Choose X.", "Flameblast Dragon", true, "{X}{R}"),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(3));
    }

    @Test
    @DisplayName("X value choice counts mana spendable only on costs with {X}")
    void xValueChoiceUsesXCostOnlyMana() throws Exception {
        ManaPool manaPool = new ManaPool();
        new ManaRestriction.XCosts().applyTo(manaPool, ManaColor.COLORLESS, 4);
        gameData.playerManaPools.put(aiPlayerId, manaPool);

        new XValueChoiceAiStrategy().answer(
                new PendingInteraction.XValueChoice(
                        aiPlayerId, 7, "Choose X.", "Vigil for the Lost", true),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(4));
    }

    @Test
    @DisplayName("A life payment is capped at half the AI's life, not its whole life")
    void xValueChoiceLifePaymentKeepsHalfTheLife() throws Exception {
        gameData.playerLifeTotals.put(aiPlayerId, 15);

        new XValueChoiceAiStrategy().answer(
                PendingInteraction.XValueChoice.lifePayment(
                        aiPlayerId, 15, "Pay any amount of life.", "Plunge into Darkness"),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(7));
    }

    @Test
    @DisplayName("A cast's Phyrexian mana step left to the strategy pays the least it may with life")
    void phyrexianStepPaysTheLeastLife() throws Exception {
        gameData.playerLifeTotals.put(aiPlayerId, 20);

        new XValueChoiceAiStrategy().answer(new PendingInteraction.XValueChoice(aiPlayerId, 0, 2,
                GameText.plain("Choose."), GameText.plain("Dismember"), false, null, null, null, false, null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice(null,
                        com.github.laxika.magicalvibes.model.CastStep.PHYREXIAN, null, java.util.Map.of(),
                        List.of())), context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(0));
    }

    @Test
    @DisplayName("A division share gives an opponent's creature the damage left before it is destroyed")
    void divisionShareDestroysAnOpponentsCreature() throws Exception {
        Permanent wolf = divisionRecipient(UUID.randomUUID(), 3, 1);

        new XValueChoiceAiStrategy().answer(PendingInteraction.XValueChoice.forResolutionDivision(
                aiPlayerId, 5, GameText.plain("Choose a share."), GameText.plain("Source"), wolf.getId()), context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(2));
    }

    @Test
    @DisplayName("A division share gives the AI's own creature as little as it may")
    void divisionShareSparesTheAisOwnCreature() throws Exception {
        Permanent wolf = divisionRecipient(aiPlayerId, 2, 0);

        new XValueChoiceAiStrategy().answer(PendingInteraction.XValueChoice.forResolutionDivision(
                aiPlayerId, 5, GameText.plain("Choose a share."), GameText.plain("Source"), wolf.getId()), context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(0));
    }

    /** A creature controlled by {@code controllerId} with {@code toughness} and {@code damage} marked on it. */
    private Permanent divisionRecipient(UUID controllerId, int toughness, int damage) {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        Permanent creature = new Permanent(card);
        creature.setMarkedDamage(damage);
        GameQueryService queries = context.gameQueryService();
        when(queries.findPermanentById(gameData, creature.getId())).thenReturn(creature);
        when(queries.isCreature(gameData, creature)).thenReturn(true);
        when(queries.findPermanentController(gameData, creature.getId())).thenReturn(controllerId);
        when(queries.getEffectiveToughness(gameData, creature)).thenReturn(toughness);
        return creature;
    }

    @Test
    void turnFaceUpXValueChoiceReservesFixedManaComponents() throws Exception {
        ManaPool manaPool = new ManaPool();
        manaPool.add(ManaColor.WHITE, 4);
        gameData.playerManaPools.put(aiPlayerId, manaPool);

        new TurnFaceUpXValueChoiceAiStrategy().answer(
                new PendingInteraction.TurnFaceUpXValueChoice(
                        aiPlayerId, UUID.randomUUID(), "{X}{W}", 7,
                        "Choose X.", "Aurelia's Vindicator"),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(3));
    }

    @Test
    void exiledCreatureCopyChoiceChoosesAnEligibleCard() throws Exception {
        UUID first = UUID.randomUUID();

        new ExiledCreatureCopyChoiceAiStrategy().answer(
                new PendingInteraction.ExiledCreatureCopyChoice(
                        aiPlayerId, UUID.randomUUID(), List.of(first, UUID.randomUUID())),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void exileFromOpponentHandOrGraveyardChoosesHighestManaValue() throws Exception {
        UUID opponentId = UUID.randomUUID();
        Card handCard = card("Hand card", "{2}");
        Card graveyardCard = card("Graveyard card", "{5}");
        gameData.playerHands.put(opponentId, new ArrayList<>(List.of(handCard)));
        gameData.playerGraveyards.put(opponentId, new ArrayList<>(List.of(graveyardCard)));

        new ExileNonlandCardFromTargetHandOrGraveyardChoiceAiStrategy().answer(
                new PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice(
                        aiPlayerId, opponentId, List.of(handCard.getId(), graveyardCard.getId())),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(graveyardCard.getId())));
    }

    @Test
    void exiledCardMayPlayChoosesTheFirstEligibleCard() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        new ExiledCardMayPlayChoiceAiStrategy().answer(
                new PendingInteraction.ExiledCardMayPlayChoice(aiPlayerId, List.of(first, second)),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(first)));
    }

    @Test
    void libraryOrGraveyardSearchChoosesHighestValueCard() throws Exception {
        Card land = card("Land", "");
        land.setType(CardType.LAND);
        Card cheap = card("Cheap", "{1}");
        Card expensive = card("Expensive", "{5}");

        new SearchLibraryAndOrGraveyardChoiceAiStrategy().answer(
                new PendingInteraction.SearchLibraryAndOrGraveyardChoice(
                        aiPlayerId, List.of(land, cheap, expensive), Set.of(land.getId(), cheap.getId()),
                        true, "card"),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(expensive.getId())));
    }

    @Test
    @DisplayName("A life bid is passed with 0, whatever the prize")
    void lifeBidPassesTheBid() throws Exception {
        new LifeBidChoiceAiStrategy().answer(
                new PendingInteraction.LifeBidChoice(aiPlayerId, 3, 10, "Mages' Contest", UUID.randomUUID(), false,
                        BidLifeEffect.Prize.COUNTER_TARGET_SPELL, UUID.randomUUID()),
                context);

        assertThat(capturedAnswer()).isEqualTo(new InteractionAnswer.NumberChosen(0));
    }

    @Test
    void targetLibraryDestinationKeepsTheOfferedPosition() throws Exception {
        new TargetLibraryDestinationChoiceAiStrategy().answer(
                new PendingInteraction.TargetLibraryDestinationChoice(
                        aiPlayerId, UUID.randomUUID(), "Target", "Second from top"),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.ListChoiceMade("Second from top"));
    }

    @Test
    void handOrGraveyardChoiceChoosesTheHighestManaValueCard() throws Exception {
        Card handCard = card("Hand card", "{2}");
        Card graveyardCard = card("Graveyard card", "{5}");
        gameData.playerHands.get(aiPlayerId).add(handCard);
        gameData.playerGraveyards.get(aiPlayerId).add(graveyardCard);

        new PutCardFromHandOrGraveyardChoiceAiStrategy().answer(
                new PendingInteraction.PutCardFromHandOrGraveyardChoice(
                        aiPlayerId, List.of(handCard.getId(), graveyardCard.getId()), "card", "Source"),
                context);

        assertThat(capturedAnswer())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of(graveyardCard.getId())));
    }

    @Test
    void allNewSpecializedTypesAreRegistered() {
        assertThat(AiInteractionStrategies.registeredTypes()).contains(
                PendingInteraction.BrilliantUltimatumPileSeparationChoice.class,
                PendingInteraction.BrilliantUltimatumPileChoice.class,
                PendingInteraction.SylvanLibraryChoice.class,
                PendingInteraction.AdNauseamRepeatChoice.class,
                PendingInteraction.MaySearchLibraryChoice.class,
                PendingInteraction.AndOrSearchZonesChoice.class,
                PendingInteraction.ActivatedAbilityGraveyardExileCostChoice.class,
                PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice.class,
                PendingInteraction.ExiledCardMayPlayChoice.class,
                PendingInteraction.LifeBidChoice.class,
                PendingInteraction.TargetLibraryDestinationChoice.class,
                PendingInteraction.PutCardFromHandOrGraveyardChoice.class);
    }

    private PendingInteraction.LibraryRevealChoice revealChoice(List<Card> cards, int minCount, int maxCount,
                                                                Integer totalManaValueBound,
                                                                boolean requireDistinctPowers) {
        return new PendingInteraction.LibraryRevealChoice(
                aiPlayerId, cards, cards.stream().map(Card::getId).toList(), false, false,
                false, true, false, 0, null, maxCount, "Choose cards.", false, minCount,
                false, false, false, false, false, null, false, true, false, false, null, false,
                totalManaValueBound, requireDistinctPowers);
    }

    private InteractionAnswer capturedAnswer() throws Exception {
        ArgumentCaptor<InteractionAnswer> answer = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(actions).answerInteraction(answer.capture());
        return answer.getValue();
    }

    private static Card card(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost(manaCost);
        return card;
    }
}
