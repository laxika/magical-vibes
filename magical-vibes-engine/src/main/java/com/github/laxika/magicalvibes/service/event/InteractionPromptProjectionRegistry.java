package com.github.laxika.magicalvibes.service.event;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingKnowledgePoolCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.networking.message.AttackTarget;
import com.github.laxika.magicalvibes.networking.message.AvailableAttackersMessage;
import com.github.laxika.magicalvibes.networking.message.AvailableBlockersMessage;
import com.github.laxika.magicalvibes.networking.message.CombatDamageAssignmentNotification;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.networking.message.SelectCardsToBottomMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.CastInProgressView;
import com.github.laxika.magicalvibes.networking.model.CombatDamageTargetView;
import com.github.laxika.magicalvibes.networking.model.InteractionShape;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;
import com.github.laxika.magicalvibes.service.input.ChoiceHandlerService;
import com.github.laxika.magicalvibes.service.spell.StoppedCastQuestion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Canonical projection of every promptable pending interaction to its existing wire message.
 *
 * <p>Strategies are exact-class keyed. There is deliberately no generic fallback: adding a
 * promptable {@link PendingInteraction} requires an explicit projection strategy, and duplicate
 * registrations fail construction. The authoritative pending interaction remains on
 * {@link GameData}; callers must verify its stable decision identity before projecting it.
 */
@Component
public class InteractionPromptProjectionRegistry {

    private static final String FACE_DOWN_CARD = "Face-down card";

    private final CardViewFactory cardViewFactory;
    private final GameQueryService gameQueryService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;
    private final Map<Class<? extends PendingInteraction>, RecipientProjectionStrategy<?>> strategies =
            new LinkedHashMap<>();

    public InteractionPromptProjectionRegistry(CardViewFactory cardViewFactory) {
        this(cardViewFactory, null);
    }

    @Autowired
    public InteractionPromptProjectionRegistry(CardViewFactory cardViewFactory,
                                                GameQueryService gameQueryService) {
        this.cardViewFactory = cardViewFactory;
        this.gameQueryService = gameQueryService;

        registerForRecipient(PendingInteraction.XValueChoice.class, this::projectXValueChoice);
        register(PendingInteraction.DrawFromLibraryPositionChoice.class,
                this::projectDrawFromLibraryPositionChoice);
        registerForRecipient(PendingInteraction.TurnFaceUpXValueChoice.class, this::projectTurnFaceUpXValueChoice);
        register(PendingInteraction.Scry.class, this::projectScry);
        register(PendingInteraction.LookedAtCardsDistribution.class, this::projectLookedAtCardsDistribution);
        register(PendingInteraction.PlanarCardChoice.class, this::projectPlanarCardChoice);
        register(PendingInteraction.PlanarDieChoice.class, this::projectPlanarDieChoice);
        registerForRecipient(PendingInteraction.SpellbookDraftChoice.class, this::projectSpellbookDraftChoice);
        register(PendingInteraction.SpellbookDraftToExileChoice.class,
                this::projectSpellbookDraftToExileChoice);
        register(PendingInteraction.RevealedMatchingHandCardChoice.class,
                this::projectRevealedMatchingHandCardChoice);
        register(PendingInteraction.StingingStudyCommanderChoice.class,
                this::projectStingingStudyCommanderChoice);
        register(PendingInteraction.LibraryReorder.class, this::projectLibraryReorder);
        register(PendingInteraction.TargetPlayerHandOrderChoice.class,
                this::projectTargetPlayerHandOrderChoice);
        registerForRecipient(PendingInteraction.MayAbilityChoice.class, this::projectMayAbilityChoice);
        register(PendingInteraction.KnowledgePoolCastChoice.class, this::projectKnowledgePoolCastChoice);
        register(PendingInteraction.ImprovisationCapstoneCastChoice.class,
                this::projectImprovisationCapstoneCastChoice);
        register(PendingInteraction.AminatousAuguryChoice.class,
                this::projectAminatousAuguryChoice);
        register(PendingInteraction.PlarggAndNassariOpponentChoice.class,
                this::projectPlarggAndNassariOpponentChoice);
        register(PendingInteraction.PlarggAndNassariCardChoice.class,
                this::projectPlarggAndNassariCardChoice);
        register(PendingInteraction.EyeOfTheStormCastChoice.class,
                this::projectEyeOfTheStormCastChoice);
        registerForRecipient(PendingInteraction.ExiledCreatureCopyChoice.class,
                this::projectExiledCreatureCopyChoice);
        register(PendingInteraction.ExiledCardMayPlayChoice.class, this::projectExiledCardMayPlayChoice);
        register(PendingInteraction.HeistCardChoice.class, this::projectHeistCardChoice);
        register(PendingInteraction.LudevicCopyChoice.class, this::projectLudevicCopyChoice);
        register(PendingInteraction.KohExiledCreatureChoice.class,
                this::projectKohExiledCreatureChoice);
        register(PendingInteraction.ExileInstantOrSorcerySpellCostChoice.class,
                this::projectExileInstantOrSorcerySpellCostChoice);
        register(PendingInteraction.PutCardExiledWithSourceIntoGraveyardCostChoice.class,
                this::projectPutCardExiledWithSourceIntoGraveyardCostChoice);
        register(PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice.class,
                this::projectPutOpponentOwnedExiledCardIntoGraveyardCostChoice);
        register(PendingInteraction.BrilliantUltimatumPileSeparationChoice.class,
                this::projectBrilliantUltimatumPileSeparationChoice);
        register(PendingInteraction.BrilliantUltimatumPileChoice.class,
                this::projectBrilliantUltimatumPileChoice);
        register(PendingInteraction.BrilliantUltimatumPlayChoice.class,
                this::projectBrilliantUltimatumPlayChoice);
        register(PendingInteraction.HostileNegotiationsFaceUpChoice.class,
                this::projectHostileNegotiationsFaceUpChoice);
        register(PendingInteraction.HostileNegotiationsOpponentPileChoice.class,
                this::projectHostileNegotiationsOpponentPileChoice);
        register(PendingInteraction.EachPlayerMayPutCardFromHandChoice.class,
                this::projectEachPlayerMayPutCardFromHandChoice);
        registerForRecipient(PendingInteraction.RevealAnyNumberOfCardsFromHandChoice.class,
                this::projectRevealAnyNumberOfCardsFromHandChoice);
        register(PendingInteraction.DoomsdayChoice.class, this::projectDoomsdayChoice);
        register(PendingInteraction.SearchLibraryAndOrGraveyardChoice.class,
                this::projectSearchLibraryAndOrGraveyardChoice);
        register(PendingInteraction.AndOrSearchZonesChoice.class, this::projectAndOrSearchZonesChoice);
        register(PendingInteraction.SearchLibraryToTopChoice.class,
                this::projectSearchLibraryToTopChoice);
        register(PendingInteraction.IntuitionSearchChoice.class, this::projectIntuitionSearchChoice);
        register(PendingInteraction.TurtlesForeverSearchChoice.class,
                this::projectTurtlesForeverSearchChoice);
        register(PendingInteraction.TurtlesForeverOpponentChoice.class,
                this::projectTurtlesForeverOpponentChoice);
        register(PendingInteraction.VerdantMasterySearchChoice.class,
                this::projectVerdantMasterySearchChoice);
        register(PendingInteraction.VerdantMasteryLandChoice.class,
                this::projectVerdantMasteryLandChoice);
        register(PendingInteraction.PermanentAuctionChoice.class, this::projectPermanentAuctionChoice);
        registerForRecipient(PendingInteraction.LifeBidChoice.class, this::projectLifeBidChoice);
        register(PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice.class,
                this::projectExileNonlandCardFromTargetHandOrGraveyardChoice);
        register(PendingInteraction.MultiZoneExileChoice.class, this::projectMultiZoneExileChoice);
        register(PendingInteraction.PutUpToCardsFromHandOntoBattlefieldChoice.class,
                this::projectPutUpToCardsFromHandOntoBattlefieldChoice);
        register(PendingInteraction.PutCardFromHandOrGraveyardChoice.class,
                this::projectPutCardFromHandOrGraveyardChoice);
        register(PendingInteraction.WerewhatOnEnterChoice.class,
                this::projectWerewhatOnEnterChoice);
        register(PendingInteraction.WerewhatBackFaceChoice.class,
                this::projectWerewhatBackFaceChoice);
        register(PendingInteraction.ArtifactPermanentOrGraveyardCardChoice.class,
                this::projectArtifactPermanentOrGraveyardCardChoice);
        register(PendingInteraction.BeholdChoice.class, this::projectBeholdChoice);
        register(PendingInteraction.PerpetualCreatureCardOrPermanentChoice.class,
                this::projectPerpetualCreatureCardOrPermanentChoice);
        register(PendingInteraction.AttachAurasChoice.class, this::projectAttachAurasChoice);
        register(PendingInteraction.ReturnAurasFromGraveyardChoice.class,
                this::projectReturnAurasFromGraveyardChoice);
        registerForRecipient(PendingInteraction.MultiPermanentChoice.class, this::projectMultiPermanentChoice);
        registerForRecipient(PendingInteraction.MultiGraveyardChoice.class, this::projectMultiGraveyardChoice);
        register(PendingInteraction.CommanderReplacementChoice.class, (game, choice) -> InteractionPromptMessage.acceptDecline(
                "Put " + choice.move().card().getName() + " into the command zone instead of your " + choice.move().destination().name().toLowerCase() + "?", true, null));
        register(PendingInteraction.CommanderReturnChoice.class, (game, choice) -> InteractionPromptMessage.acceptDecline(
                "Return " + choice.card().getName() + " from " + choice.fromZone().name().toLowerCase() + " to the command zone?", true, null));
        register(PendingInteraction.CommandZoneCardChoice.class, this::projectCommandZoneCardChoice);
        register(PendingInteraction.RemoveTimeCounterCostChoice.class,
                this::projectRemoveTimeCounterCostChoice);
        registerForRecipient(PendingInteraction.ColorChoice.class, this::projectColorChoice);
        register(PendingInteraction.RevealedHandChoice.class, this::projectRevealedHandChoice);
        register(PendingInteraction.RevealCardsDiscardChoice.class,
                this::projectRevealCardsDiscardChoice);
        register(PendingInteraction.AlternatingHandExileChoice.class,
                this::projectAlternatingHandExileChoice);
        register(PendingInteraction.GraveyardChoice.class, this::projectGraveyardChoice);
        register(PendingInteraction.GraveyardExileCostChoice.class,
                this::projectGraveyardExileCostChoice);
        register(PendingInteraction.ActivatedAbilityGraveyardExileCostChoice.class,
                this::projectActivatedAbilityGraveyardExileCostChoice);
        registerForRecipient(PendingInteraction.CraftMaterialChoice.class, this::projectCraftMaterialChoice);
        register(PendingInteraction.ActivatedAbilityGraveyardLibraryCostChoice.class,
                this::projectActivatedAbilityGraveyardLibraryCostChoice);
        register(PendingInteraction.HandCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), true));
        register(PendingInteraction.PerpetualCreatureCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.PerpetualStaticEffectCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), true));
        register(PendingInteraction.PerpetualHandOrGraveyardCardChoice.class,
                this::projectPerpetualHandOrGraveyardCardChoice);
        register(PendingInteraction.WordOfCommandCardChoice.class,
                this::projectWordOfCommandCardChoice);
        register(PendingInteraction.StrongholdGambitCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.MasterOfPredicamentsCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        registerForRecipient(PendingInteraction.TargetedHandCardChoice.class,
                (gameData, interaction, recipientId) -> projectHandChoice(interaction,
                        renderFor(interaction.prompt(), recipientId), interaction.declinable()));
        registerForRecipient(PendingInteraction.DiscardChoice.class,
                (gameData, interaction, recipientId) -> projectHandChoice(interaction,
                        renderFor(interaction.prompt(), recipientId), interaction.declinable()));
        register(PendingInteraction.ExileFromHandChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.ImprintFromHandChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.DiscardCostChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.PlanarAbilityHandCardChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.PerpetualPowerToughnessChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.PutCardsFromHandOnLibraryCardChoice.class,
                this::projectPutCardsFromHandOnLibraryCardChoice);
        register(PendingInteraction.PutCardsFromHandOnLibraryDestinationChoice.class,
                this::projectPutCardsFromHandOnLibraryDestinationChoice);
        register(PendingInteraction.TargetLibraryDestinationChoice.class,
                this::projectTargetLibraryDestinationChoice);
        register(PendingInteraction.CounteredSpellLibraryDestinationChoice.class,
                this::projectCounteredSpellLibraryDestinationChoice);
        register(PendingInteraction.LibrarySearchDestinationChoice.class,
                this::projectLibrarySearchDestinationChoice);
        register(PendingInteraction.SylvanLibraryChoice.class, this::projectSylvanLibraryChoice);
        register(PendingInteraction.LibraryRevealChoice.class, this::projectLibraryRevealChoice);
        registerForRecipient(PendingInteraction.SpellbookCardChoice.class, this::projectSpellbookCardChoice);
        register(PendingInteraction.ApplejackToyChoice.class, this::projectApplejackToyChoice);
        registerForRecipient(PendingInteraction.LibrarySearch.class, this::projectLibrarySearch);
        register(PendingInteraction.ExchangeOutsideGameCardChoice.class,
                this::projectExchangeOutsideGameCardChoice);
        register(PendingInteraction.ExchangeOutsideGameHandChoice.class,
                (gameData, interaction) -> projectHandChoice(interaction, interaction.prompt(), false));
        register(PendingInteraction.SuspendedCardTimeCounterChoice.class,
                this::projectSuspendedCardTimeCounterChoice);
        register(PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice.class,
                this::projectOpponentOwnedExiledCardToGraveyardChoice);
        register(PendingInteraction.TwoOpponentOwnedExiledCardsToGraveyardChoice.class,
                this::projectTwoOpponentOwnedExiledCardsToGraveyardChoice);
        registerForRecipient(PendingInteraction.PermanentChoice.class, this::projectPermanentChoice);
        register(PendingInteraction.AdNauseamRepeatChoice.class, this::projectAdNauseamRepeatChoice);
        register(PendingInteraction.MaySearchLibraryChoice.class, this::projectMaySearchLibraryChoice);
        register(PendingInteraction.ForbiddenRitualRepeatChoice.class, this::projectForbiddenRitualRepeatChoice);
        register(PendingInteraction.ExiledPermanentPutOntoBattlefieldChoice.class,
                this::projectExiledPermanentPutOntoBattlefieldChoice);
        register(PendingInteraction.LimDulsVaultRepeatChoice.class, this::projectLimDulsVaultRepeatChoice);
        register(PendingInteraction.LimDulsVaultOrderChoice.class, this::projectLimDulsVaultOrderChoice);
        register(PendingInteraction.AttackerDeclaration.class, this::projectAttackerDeclaration);
        register(PendingInteraction.BlockerDeclaration.class, this::projectBlockerDeclaration);
        registerForRecipient(PendingInteraction.CombatDamageAssignment.class,
                this::projectCombatDamageAssignment);
    }

    /**
     * Builds the prompt for one exact interaction kind, as {@code recipientId} reads it: the player the prompt is sent
     * to, which is the deciding player or that player's controller (CR 724.4). Text that names a face-down object names
     * it only to a recipient who may look at it (CR 708.5, 708.6). An empty result is the explicit
     * no-wire strategy used by Karn Scion library-reveal choices whose prompt is null. A card exiled face down that
     * the deciding player may not look at is offered by its hidden id (CR 400.7, 406.3), which
     * {@code GameService.handleInteractionAnswer} maps back.
     */
    public Optional<Object> project(
            GameData gameData, PendingInteraction interaction, UUID recipientId) {
        RecipientProjectionStrategy<PendingInteraction> strategy = strategyFor(interaction);
        Object projected = strategy.project(gameData, interaction, recipientId);
        // A card pick's bounds are what its answer is checked against: without the minimum the client lets a
        // mandatory pick be confirmed empty.
        if (projected instanceof InteractionPromptMessage message
                && message.shape() == InteractionShape.MULTI_CARD_PICK
                && interaction.legalOptions() instanceof InteractionOptions.MultiCardPick pick) {
            projected = message.withPickBounds(pick.minCount(), pick.maxCount());
        } else if (projected instanceof InteractionPromptMessage message
                && message.shape() == InteractionShape.MULTI_PERMANENT_PICK
                && interaction.legalOptions() instanceof InteractionOptions.MultiPermanentPick pick
                && pick.minCount() > 0) {
            projected = message.withPickBounds(pick.minCount(), pick.maxCount());
        }
        if (projected instanceof InteractionPromptMessage message && message.cardIds() != null) {
            projected = message.withCardIds(message.cardIds().stream()
                    .map(id -> FaceDownVisibility.exiledCardIdShownTo(gameData, id, interaction.decidingPlayerId()))
                    .toList());
        }
        if (projected instanceof InteractionPromptMessage message
                && interaction == gameData.interaction.activeInteraction()) {
            CastInProgressView cast = castInProgress(gameData, recipientId);
            if (cast != null) {
                projected = message.withCast(cast);
            }
        }
        return Optional.ofNullable(projected);
    }

    /**
     * The cast the active interaction asks a question of ({@link StoppedCastQuestion}), as {@code recipientId}, its
     * caster or the player controlling them, sees it: the spell as it is cast so far, or a nameless placeholder for a
     * card exiled face down they may not look at (CR 406.3); {@code null} when it asks none.
     */
    private CastInProgressView castInProgress(GameData gameData, UUID recipientId) {
        StoppedCastQuestion question = StoppedCastQuestion.of(gameData);
        if (question == null) {
            return null;
        }
        Card physical = question.physicalCard(gameData);
        CardView card = physical == null ? null
                : maySee(gameData, recipientId, physical) ? cardView(gameData, question.spell(gameData))
                : faceDownCardView(gameData, recipientId, physical);
        return new CastInProgressView(card, question.step(), question.cancellable());
    }

    /** Projects the mulligan bottoming decision used by initial delivery and reconnect replay. */
    public SelectCardsToBottomMessage projectCardsToBottom(int count) {
        return new SelectCardsToBottomMessage(count);
    }

    /** Exact interaction classes with one registered prompt strategy. */
    public Set<Class<? extends PendingInteraction>> registeredTypes() {
        return Set.copyOf(strategies.keySet());
    }

    /**
     * The number pick as {@code recipientId} reads it: its prompt and card name rendered for that player, so a
     * face-down object they name is named only to a recipient who may look at it (CR 708.5, 708.6).
     */
    private InteractionPromptMessage projectXValueChoice(
            GameData gameData, PendingInteraction.XValueChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.numberPick(
                renderFor(interaction.prompt(), recipientId), interaction.minValue(), interaction.maxValue(),
                renderFor(interaction.cardName(), recipientId), interaction.manaPayment());
    }

    /** {@code text} as {@code recipientId} reads it, or null for no text. */
    private static String renderFor(GameText text, UUID recipientId) {
        return text == null ? null : text.renderFor(recipientId);
    }

    private InteractionPromptMessage projectDrawFromLibraryPositionChoice(
            GameData gameData, PendingInteraction.DrawFromLibraryPositionChoice interaction) {
        return InteractionPromptMessage.numberPick(
                "Choose a position in your library to draw from (1 is the top card).",
                1, interaction.librarySize(), "Heart of a Duelist", false);
    }

    /** The X pick for turning a permanent face up, naming it only to a recipient who may look at it (CR 708.5). */
    private InteractionPromptMessage projectTurnFaceUpXValueChoice(
            GameData gameData, PendingInteraction.TurnFaceUpXValueChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.numberPick(renderFor(interaction.prompt(), recipientId), 0,
                interaction.maxValue(), renderFor(interaction.cardName(), recipientId), true);
    }

    private InteractionPromptMessage projectScry(
            GameData gameData, PendingInteraction.Scry interaction) {
        int count = interaction.cards().size();
        String prompt;
        if (interaction.toGraveyard()) {
            prompt = count == 1
                    ? "Surveil 1: Keep on top of your library or put into your graveyard."
                    : "Surveil " + count
                            + ": Put cards on top of your library or into your graveyard.";
        } else {
            boolean ownLibrary = interaction.playerId().equals(interaction.libraryOwnerId());
            String library = ownLibrary
                    ? "your library"
                    : gameData.playerIdToName.get(interaction.libraryOwnerId()) + "'s library";
            prompt = ownLibrary
                    ? count == 1
                            ? "Scry 1: Keep on top or put on the bottom of your library."
                            : "Scry " + count + ": Put cards on the top or bottom of your library."
                    : count == 1
                            ? "Keep on top or put on the bottom of " + library + "."
                            : "Put cards on the top or bottom of " + library + ".";
        }
        return InteractionPromptMessage.scryOrder(
                cardViews(gameData, interaction.cards()), prompt, interaction.toGraveyard(), interaction.scrycastCardIndices());
    }

    private InteractionPromptMessage projectLookedAtCardsDistribution(
            GameData gameData, PendingInteraction.LookedAtCardsDistribution interaction) {
        List<String> labels = new ArrayList<>();
        List<String> placements = new ArrayList<>();
        for (LookDestination destination : interaction.destinations()) {
            switch (destination) {
                case HAND -> {
                    labels.add("Hand");
                    placements.add("into your hand");
                }
                case TOP_OF_LIBRARY -> {
                    labels.add("Top of library");
                    placements.add("on top of your library");
                }
                case BOTTOM_OF_LIBRARY -> {
                    labels.add("Bottom of library");
                    placements.add("on the bottom of your library");
                }
                case GRAVEYARD -> {
                    labels.add("Graveyard");
                    placements.add("into your graveyard");
                }
                case EXILE -> {
                    labels.add("Exile");
                    placements.add("into exile");
                }
                default -> throw new IllegalStateException("Unsupported distribution destination: " + destination);
            }
        }
        StringBuilder prompt = new StringBuilder("Look at the top ").append(interaction.cards().size())
                .append(" cards of your library.");
        for (int i = 0; i < placements.size(); i++) {
            boolean last = i == placements.size() - 1;
            prompt.append(i == 0 ? " Put " : placements.size() > 2 ? ", " : " ")
                    .append(i > 0 && last ? "and " : "").append("one ").append(placements.get(i))
                    .append(last ? "." : "");
        }
        return InteractionPromptMessage.cardDistribution(cardViews(gameData, interaction.cards()), labels, prompt.toString());
    }

    private InteractionPromptMessage projectLibraryReorder(
            GameData gameData, PendingInteraction.LibraryReorder interaction) {
        return InteractionPromptMessage.cardOrder(
                cardViews(gameData, interaction.cards()), interaction.prompt());
    }

    private InteractionPromptMessage projectTargetPlayerHandOrderChoice(
            GameData gameData, PendingInteraction.TargetPlayerHandOrderChoice interaction) {
        return InteractionPromptMessage.cardOrder(
                cardViews(gameData, interaction.cards()), interaction.prompt());
    }

    private InteractionPromptMessage projectPlanarCardChoice(
            GameData gameData, PendingInteraction.PlanarCardChoice interaction) {
        Map<UUID, Card> cardsById = interaction.revealedCards().stream()
                .collect(Collectors.toMap(Card::getId, Function.identity(), (left, right) -> left));
        List<CardView> cardViews = interaction.validPlaneCardIds().stream()
                .map(cardsById::get)
                .map(card -> cardView(gameData, card))
                .toList();
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validPlaneCardIds()), cardViews, 1, interaction.prompt());
    }

    private InteractionPromptMessage projectPlanarDieChoice(
            GameData gameData, PendingInteraction.PlanarDieChoice interaction) {
        return InteractionPromptMessage.listPick(
                interaction.options(), "Choose one planar die roll to ignore.", false);
    }

    private InteractionPromptMessage projectSpellbookDraftChoice(
            GameData gameData, PendingInteraction.SpellbookDraftChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), 1,
                "Choose a card from " + interaction.sourceCardName().renderFor(recipientId) + "'s spellbook.");
    }

    private InteractionPromptMessage projectSpellbookDraftToExileChoice(
            GameData gameData, PendingInteraction.SpellbookDraftToExileChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), 1,
                "Choose a card from " + interaction.sourceCardName() + "'s spellbook.");
    }

    private InteractionPromptMessage projectRevealedMatchingHandCardChoice(
            GameData gameData, PendingInteraction.RevealedMatchingHandCardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), 1, interaction.prompt());
    }

    private InteractionPromptMessage projectStingingStudyCommanderChoice(
            GameData gameData, PendingInteraction.StingingStudyCommanderChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.commanders()), 1,
                "Choose a commander to determine X for Stinging Study.");
    }

    /**
     * The question as {@code recipientId} reads it: a face-down object it names is named only to a recipient who may
     * look at it (CR 708.5, 708.6).
     */
    private InteractionPromptMessage projectMayAbilityChoice(
            GameData gameData, PendingInteraction.MayAbilityChoice interaction, UUID recipientId) {
        boolean canPay = true;
        if (interaction.manaCost() != null) {
            ManaCost cost = new ManaCost(interaction.manaCost());
            ManaPool pool = gameData.playerManaPools.get(interaction.playerId());
            ManaPaidFor paidFor = gameData.pendingMayAbilities.isEmpty() ? new ManaPaidFor.ResolutionCost()
                    : MayAbilityHandlerService.paidFor(gameData, interaction.playerId(),
                    gameData.pendingMayAbilities.getFirst());
            canPay = MayAbilityHandlerService.mayCostPayable(cost, pool, ManaSpendRules.contextFor(manaSpendRules,
                    gameData, interaction.playerId(), pool, paidFor));
        }
        return InteractionPromptMessage.acceptDecline(
                interaction.description().renderFor(recipientId), canPay, interaction.manaCost());
    }

    private InteractionPromptMessage projectKnowledgePoolCastChoice(
            GameData gameData, PendingInteraction.KnowledgePoolCastChoice interaction) {
        List<CardView> cardViews = new ArrayList<>();
        PendingKnowledgePoolCast pendingCast =
                gameData.peekPendingInteraction(PendingKnowledgePoolCast.class);
        UUID sourcePermanentId = pendingCast != null ? pendingCast.sourcePermanentId() : null;
        if (sourcePermanentId != null) {
            // Shows the offered cards; the offer itself was read under the pool's copy effect.
            for (Card card : gameData.getCardsExiledByPermanent(sourcePermanentId)) {
                if (interaction.validCardIds().contains(card.getId())) {
                    cardViews.add(exiledCardView(gameData, interaction.decidingPlayerId(), card));
                }
            }
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, interaction.maxCount(),
                "Knowledge Pool — you may cast a nonland card without paying its mana cost.");
    }

    private InteractionPromptMessage projectImprovisationCapstoneCastChoice(
            GameData gameData, PendingInteraction.ImprovisationCapstoneCastChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                interaction.maxCount(),
                interaction.prompt());
    }

    private InteractionPromptMessage projectPlarggAndNassariOpponentChoice(
            GameData gameData, PendingInteraction.PlarggAndNassariOpponentChoice interaction) {
        return InteractionPromptMessage.multiPermanentPick(
                List.of(), new ArrayList<>(interaction.opponentIds()), 1,
                "Choose an opponent to choose a nonland card exiled with Plargg and Nassari.");
    }

    private InteractionPromptMessage projectPlarggAndNassariCardChoice(
            GameData gameData, PendingInteraction.PlarggAndNassariCardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()), 1,
                "Choose a nonland card exiled with Plargg and Nassari.");
    }

    private InteractionPromptMessage projectEyeOfTheStormCastChoice(
            GameData gameData, PendingInteraction.EyeOfTheStormCastChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCopyIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCopyIds()),
                interaction.validCopyIds().size(),
                interaction.mustCastAll()
                        ? "Choose the order in which to cast the copies without paying their mana costs."
                        : "Choose any number of Eye of the Storm copies to cast without paying their mana costs.");
    }

    /** The copy pick, naming its source as {@code recipientId} may see it (CR 708.5, 708.6). */
    private InteractionPromptMessage projectExiledCreatureCopyChoice(
            GameData gameData, PendingInteraction.ExiledCreatureCopyChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "Choose a creature card exiled with " + interaction.sourceName().renderFor(recipientId)
                        + " to copy.");
    }

    private InteractionPromptMessage projectExiledCardMayPlayChoice(
            GameData gameData, PendingInteraction.ExiledCardMayPlayChoice interaction) {
        String duration = Duration.UNTIL_END_OF_TURN.equals(interaction.duration())
                ? "until the end of this turn"
                : Duration.UNTIL_YOUR_NEXT_END_STEP.equals(interaction.duration())
                ? "until your next end step"
                : Duration.PERMANENT.equals(interaction.duration())
                ? "for as long as it remains exiled" : "until the end of your next turn";
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "Choose a card exiled this way to play " + duration + ".");
    }

    private InteractionPromptMessage projectHeistCardChoice(
            GameData gameData, PendingInteraction.HeistCardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.cards()),
                1,
                "Choose one nonland card to exile face down and cast for as long as it remains exiled.");
    }

    private InteractionPromptMessage projectLudevicCopyChoice(
            GameData gameData, PendingInteraction.LudevicCopyChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.cards()),
                1,
                "Choose a creature card exiled with Ludevic to copy.");
    }

    private InteractionPromptMessage projectKohExiledCreatureChoice(
            GameData gameData, PendingInteraction.KohExiledCreatureChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "Choose a creature card exiled with Koh to copy.");
    }

    private InteractionPromptMessage projectExileInstantOrSorcerySpellCostChoice(
            GameData gameData, PendingInteraction.ExileInstantOrSorcerySpellCostChoice interaction) {
        List<CardView> cards = gameData.stack.stream()
                .filter(entry -> interaction.validCardIds().contains(entry.getCard().getId()))
                .map(StackEntry::getCard)
                .map(card -> cardView(gameData, card))
                .toList();
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cards, 1,
                interaction.anySpell()
                        ? "Choose a spell you control to exile as an activation cost."
                        : "Choose an instant or sorcery spell you control to exile as an activation cost.");
    }

    private InteractionPromptMessage projectPutCardExiledWithSourceIntoGraveyardCostChoice(
            GameData gameData,
            PendingInteraction.PutCardExiledWithSourceIntoGraveyardCostChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "Choose a card exiled with this permanent to put into its owner's graveyard as an activation cost.");
    }

    private InteractionPromptMessage projectPutOpponentOwnedExiledCardIntoGraveyardCostChoice(
            GameData gameData,
            PendingInteraction.PutOpponentOwnedExiledCardIntoGraveyardCostChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "Choose a card an opponent owns from exile to put into that player's graveyard as an activation cost.");
    }

    private InteractionPromptMessage projectBrilliantUltimatumPileSeparationChoice(
            GameData gameData,
            PendingInteraction.BrilliantUltimatumPileSeparationChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                interaction.validCardIds().size(),
                "Separate the exiled cards into two piles. Select cards for Pile 1 "
                        + "(unselected form Pile 2).");
    }

    private InteractionPromptMessage projectBrilliantUltimatumPileChoice(
            GameData gameData, PendingInteraction.BrilliantUltimatumPileChoice interaction) {
        String pile1 = describeExiledPile(gameData, interaction.decidingPlayerId(), interaction.pile1CardIds());
        String pile2 = describeExiledPile(gameData, interaction.decidingPlayerId(), interaction.pile2CardIds());
        return InteractionPromptMessage.acceptDecline(
                "Choose a pile to play lands and cast spells from. Yes = Pile 1 ("
                        + pile1 + "), No = Pile 2 (" + pile2 + ").",
                true,
                null);
    }

    private InteractionPromptMessage projectBrilliantUltimatumPlayChoice(
            GameData gameData, PendingInteraction.BrilliantUltimatumPlayChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                interaction.maxCount(),
                "You may play lands and cast spells from this pile without paying their mana costs.");
    }

    private InteractionPromptMessage projectHostileNegotiationsFaceUpChoice(
            GameData gameData, PendingInteraction.HostileNegotiationsFaceUpChoice interaction) {
        return InteractionPromptMessage.acceptDecline(
                "Choose a pile to turn face up. Yes = Pile 1 ("
                        + describeCards(interaction.pile1Cards()) + "), No = Pile 2 ("
                        + describeCards(interaction.pile2Cards()) + ").",
                true, null);
    }

    private InteractionPromptMessage projectHostileNegotiationsOpponentPileChoice(
            GameData gameData, PendingInteraction.HostileNegotiationsOpponentPileChoice interaction) {
        String pile1 = interaction.pile1FaceUp()
                ? describeCards(interaction.pile1Cards())
                : "face down, " + interaction.pile1Cards().size() + " cards";
        String pile2 = interaction.pile1FaceUp()
                ? "face down, " + interaction.pile2Cards().size() + " cards"
                : describeCards(interaction.pile2Cards());
        return InteractionPromptMessage.acceptDecline(
                "Choose a pile to put into the controller's hand. Yes = Pile 1 ("
                        + pile1 + "), No = Pile 2 (" + pile2 + ").",
                true, null);
    }

    private InteractionPromptMessage projectEachPlayerMayPutCardFromHandChoice(
            GameData gameData, PendingInteraction.EachPlayerMayPutCardFromHandChoice interaction) {
        List<Card> hand = gameData.playerHands.get(interaction.playerId());
        List<CardView> cardViews = hand == null ? List.of() : hand.stream()
                .filter(card -> interaction.validCardIds().contains(card.getId()))
                .map(card -> cardView(gameData, card))
                .toList();
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews,
                interaction.anyNumber() && !interaction.repeatUntilNoOne()
                        ? interaction.validCardIds().size() : 1,
                interaction.anyNumber() && !interaction.repeatUntilNoOne()
                        ? "You may put any number of " + interaction.label()
                                + " cards from your hand onto the battlefield."
                        : "You may put an " + interaction.label()
                                + " card from your hand onto the battlefield.");
    }

    /**
     * The reveal as {@code recipientId} reads it: the permanent or card it is for is named only to a recipient who may
     * look at it (CR 708.5, 708.6).
     */
    private InteractionPromptMessage projectRevealAnyNumberOfCardsFromHandChoice(
            GameData gameData, PendingInteraction.RevealAnyNumberOfCardsFromHandChoice interaction,
            UUID recipientId) {
        String cardName = renderFor(interaction.cardName(), recipientId);
        List<Card> hand = gameData.playerHands.get(interaction.playerId());
        List<CardView> cardViews = hand == null ? List.of() : hand.stream()
                .filter(card -> interaction.validCardIds().contains(card.getId()))
                .map(card -> cardView(gameData, card))
                .toList();
        if (interaction.duplicateManaValueRevealContext() != null) {
            return InteractionPromptMessage.multiCardPick(
                    new ArrayList<>(interaction.validCardIds()), cardViews,
                    Math.min(interaction.duplicateManaValueRevealContext().maxCount(),
                            interaction.validCardIds().size()),
                    "Choose up to " + interaction.duplicateManaValueRevealContext().maxCount()
                            + " cards to reveal from your hand for " + cardName + ".");
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews,
                interaction.activatedAbilityContext() == null
                        ? interaction.validCardIds().size()
                        : interaction.activatedAbilityContext().cardCount(),
                (interaction.activatedAbilityContext() == null
                        ? "Choose any number of cards to reveal from your hand for "
                        : "Choose " + interaction.activatedAbilityContext().cardCount()
                                + " cards to reveal from your hand for ")
                        + cardName + ".");
    }

    private InteractionPromptMessage projectDoomsdayChoice(
            GameData gameData, PendingInteraction.DoomsdayChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                interaction.maxCount(),
                "Choose up to five cards from your library and graveyard to put on top of your "
                        + "library. The rest are exiled.");
    }

    private InteractionPromptMessage projectSearchLibraryAndOrGraveyardChoice(
            GameData gameData, PendingInteraction.SearchLibraryAndOrGraveyardChoice interaction) {
        boolean toBattlefield = interaction.destination() == LibrarySearchDestination.BATTLEFIELD;
        boolean hasGraveyard = interaction.pool().stream().map(Card::getId)
                .anyMatch(id -> !interaction.libraryCardIds().contains(id) && !interaction.handCardIds().contains(id)
                        && !interaction.outsideGameCardIds().contains(id) && !interaction.exileCardIds().contains(id));
        List<String> sources = new ArrayList<>();
        if (!interaction.libraryCardIds().isEmpty()) {
            sources.add("your library");
        }
        if (!interaction.handCardIds().isEmpty()) {
            sources.add("your hand");
        }
        if (hasGraveyard) {
            sources.add("your graveyard");
        }
        if (!interaction.outsideGameCardIds().isEmpty()) {
            sources.add("outside the game");
        }
        if (!interaction.exileCardIds().isEmpty()) {
            sources.add("face-up exile");
        }
        String source = sources.size() <= 2 ? String.join(" or ", sources)
                : String.join(", ", sources.subList(0, sources.size() - 1)) + ", or " + sources.getLast();
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                1,
                (interaction.optional() ? "You may choose a " : "Choose a ") + interaction.cardLabel() + " from "
                        + source + " to put " + (toBattlefield ? "onto the battlefield." : "into your hand."));
    }

    private InteractionPromptMessage projectAndOrSearchZonesChoice(
            GameData gameData, PendingInteraction.AndOrSearchZonesChoice interaction) {
        List<String> zones = new ArrayList<>();
        for (Zone zone : List.of(Zone.HAND, Zone.GRAVEYARD, Zone.OUTSIDE_GAME, Zone.EXILE)) {
            if (interaction.otherZones().contains(zone)) {
                zones.add(switch (zone) {
                    case HAND -> "your hand";
                    case GRAVEYARD -> "your graveyard";
                    case OUTSIDE_GAME -> "outside the game";
                    default -> "face-up exile";
                });
            }
        }
        String others = zones.size() <= 2 ? String.join(" and ", zones)
                : String.join(", ", zones.subList(0, zones.size() - 1)) + ", and " + zones.getLast();
        String label = interaction.search().cardLabel();
        String article = !label.isEmpty() && "aeiouAEIOU".indexOf(label.charAt(0)) >= 0 ? "an " : "a ";
        return InteractionPromptMessage.acceptDecline("Do you search your library for " + article + label
                + "? If you don't, you search only " + others + ".", true, null);
    }

    private InteractionPromptMessage projectSearchLibraryToTopChoice(
            GameData gameData, PendingInteraction.SearchLibraryToTopChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                interaction.maximumSelectionCount(),
                interaction.requiredCount() < 0
                        ? "Choose " + (interaction.maximumSelectionCount() < interaction.pool().size()
                                ? "up to " + interaction.maximumSelectionCount()
                                : "any number of") + " " + interaction.cardLabel()
                                + " cards to reveal and put on top of your library."
                        : "Choose " + interaction.minimumSelectionCount() + " cards to put on top of your library.");
    }

    private InteractionPromptMessage projectIntuitionSearchChoice(
            GameData gameData, PendingInteraction.IntuitionSearchChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                interaction.count(),
                "Search your library" + (interaction.graveyardCardIds().isEmpty() ? "" : " and graveyard")
                        + " for " + (interaction.upTo() ? "up to " : interaction.requireDifferentNames()
                        ? "exactly " : "") + interaction.count() + " cards"
                        + (interaction.requireDifferentNames() ? " with different names" : "")
                        + (interaction.requireDifferentNames() && !interaction.upTo() ? " (or none)" : "")
                        + " to reveal.");
    }

    private InteractionPromptMessage projectTurtlesForeverSearchChoice(
            GameData gameData, PendingInteraction.TurtlesForeverSearchChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                4,
                "Choose up to four legendary creature cards with different names from your library "
                        + "and outside the game to reveal.");
    }

    private InteractionPromptMessage projectTurtlesForeverOpponentChoice(
            GameData gameData, PendingInteraction.TurtlesForeverOpponentChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.cards()),
                2,
                "Choose two cards to put into "
                        + gameData.playerIdToName.get(interaction.controllerId())
                        + "'s hand. Shuffle the rest into their library.");
    }

    private InteractionPromptMessage projectVerdantMasterySearchChoice(
            GameData gameData, PendingInteraction.VerdantMasterySearchChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.pool()),
                Math.min(4, interaction.pool().size()),
                "Choose up to four basic land cards to reveal for Verdant Mastery.");
    }

    private InteractionPromptMessage projectVerdantMasteryLandChoice(
            GameData gameData, PendingInteraction.VerdantMasteryLandChoice interaction) {
        if (interaction.chooseForOpponent()) {
            return InteractionPromptMessage.multiCardPick(
                    new ArrayList<>(interaction.validCardIds()),
                    cardViews(gameData, interaction.cards()),
                    1,
                    "Choose one basic land card to put onto the battlefield tapped under an opponent's control.");
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.cards()),
                2,
                "Choose two basic land cards to put onto the battlefield tapped under your control.");
    }

    private InteractionPromptMessage projectPermanentAuctionChoice(
            GameData gameData, PendingInteraction.PermanentAuctionChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(),
                cardViews(gameData, interaction.pool()),
                1,
                "Choose one of the auctioned cards to put onto the battlefield tapped under "
                        + "your control.");
    }

    /**
     * A life bid, naming the prize as the recipient may see it: the creature (a face-down one by its description) or
     * the spell (a face-down one unnamed) the bidding is for, else the card.
     */
    private InteractionPromptMessage projectLifeBidChoice(
            GameData gameData, PendingInteraction.LifeBidChoice interaction, UUID recipientId) {
        String cardName = renderFor(interaction.cardName(), recipientId);
        if (interaction.openingBid()) {
            String prompt = "Choose the opening life bid for " + cardName
                    + " (0 through " + interaction.maxBid() + ").";
            return InteractionPromptMessage.numberPick(prompt, interaction.maxBid(), cardName);
        }
        GameText.Builder prompt = GameText.builder().text("Bid life ");
        switch (interaction.prize()) {
            case CONTROL_OF_TARGET -> {
                Permanent target = findPermanent(gameData, interaction.prizeTargetId());
                prompt.text("for control of ");
                if (target != null) {
                    prompt.ref(FaceDownVisibility.ref(gameData, target));
                } else {
                    prompt.text("the creature");
                }
            }
            case COUNTER_TARGET_SPELL -> {
                StackEntry target = gameData.stack.stream()
                        .filter(entry -> entry.isIdentifiedBy(interaction.prizeTargetId()))
                        .findFirst()
                        .orElse(null);
                prompt.text("to counter ");
                if (target != null) {
                    prompt.ref(FaceDownVisibility.ref(gameData, target));
                } else {
                    prompt.text("the spell");
                }
            }
            case CARDS -> prompt.text("for " + cardName);
        }
        String highBidderName =
                gameData.playerIdToName.getOrDefault(interaction.highBidderId(), "the high bidder");
        prompt.text(" (current high bid: " + interaction.highBid() + " by "
                + highBidderName + "). Enter more than " + interaction.highBid() + " to bid, or "
                + interaction.highBid() + " or less to pass.");
        return InteractionPromptMessage.numberPick(prompt.build().renderFor(recipientId), interaction.maxBid(),
                cardName);
    }

    private InteractionPromptMessage projectMultiZoneExileChoice(
            GameData gameData, PendingInteraction.MultiZoneExileChoice interaction) {
        UUID targetPlayerId = interaction.targetPlayerId();
        String prompt = "Choose any number of cards named \"" + interaction.cardName() + "\" to exile.";
        var searched = interaction.searchedZones();
        if (!searched.zones().isEmpty()) {
            // A search looks at every card in the searched zones, and at no other (CR 701.23a). Each card view is
            // paired with its id when it can be chosen and with null when it is only shown.
            List<CardView> searchedViews = new ArrayList<>();
            List<UUID> pickableIds = new ArrayList<>();
            List<List<Card>> shown = new ArrayList<>();
            if (searched.zones().contains(Zone.HAND)) {
                shown.add(gameData.playerHands.getOrDefault(targetPlayerId, List.of()));
            }
            if (searched.zones().contains(Zone.GRAVEYARD)) {
                shown.add(gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()));
            }
            if (searched.zones().contains(Zone.LIBRARY)) {
                List<Card> library = gameData.playerDecks.getOrDefault(targetPlayerId, List.of());
                shown.add(library.subList(0, Math.min(searched.libraryTopCards(), library.size())));
            }
            for (List<Card> zone : shown) {
                for (Card card : zone) {
                    searchedViews.add(cardView(gameData, card));
                    pickableIds.add(interaction.validCardIds().contains(card.getId()) ? card.getId() : null);
                }
            }
            return InteractionPromptMessage.multiCardPick(pickableIds, searchedViews, interaction.maxCount(), prompt);
        }
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(
                gameData, cardViews,
                gameData.playerHands.getOrDefault(targetPlayerId, List.of()),
                interaction.validCardIds());
        addMatchingCardViews(
                gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()),
                interaction.validCardIds());
        addMatchingCardViews(
                gameData, cardViews,
                gameData.playerDecks.getOrDefault(targetPlayerId, List.of()),
                interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, interaction.maxCount(), prompt);
    }

    private InteractionPromptMessage projectPutUpToCardsFromHandOntoBattlefieldChoice(
            GameData gameData, PendingInteraction.PutUpToCardsFromHandOntoBattlefieldChoice interaction) {
        List<Card> hand = gameData.playerHands.get(interaction.playerId());
        List<CardView> cardViews = hand == null ? List.of() : hand.stream()
                .filter(card -> interaction.validCardIds().contains(card.getId()))
                .map(card -> cardView(gameData, card))
                .toList();
        if (interaction.includeGraveyard()) {
            cardViews = new ArrayList<>(cardViews);
            addMatchingCardViews(gameData, cardViews,
                    gameData.playerGraveyards.getOrDefault(interaction.playerId(), List.of()),
                    interaction.validCardIds());
        }
        String zoneDescription = interaction.includeGraveyard()
                ? "from your hand and/or graveyard" : "from your hand";
        String tappedDescription = interaction.enterTapped() ? " tapped" : "";
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, interaction.maxCount(),
                "Choose up to " + interaction.maxCount()
                        + " permanent cards " + zoneDescription + " to put onto the battlefield"
                        + tappedDescription + ".");
    }

    private InteractionPromptMessage projectPutCardFromHandOrGraveyardChoice(
            GameData gameData, PendingInteraction.PutCardFromHandOrGraveyardChoice interaction) {
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(interaction.playerId(), List.of()),
                interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(interaction.playerId(), List.of()),
                interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1,
                "Choose up to one " + interaction.label()
                        + " card from your hand or graveyard to put onto the battlefield.");
    }

    private InteractionPromptMessage projectWerewhatBackFaceChoice(
            GameData gameData, PendingInteraction.WerewhatBackFaceChoice interaction) {
        return InteractionPromptMessage.listPick(
                interaction.options(), "Choose which face becomes Werewhat's back face.", false);
    }

    private InteractionPromptMessage projectWerewhatOnEnterChoice(
            GameData gameData, PendingInteraction.WerewhatOnEnterChoice interaction) {
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(interaction.playerId(), List.of()),
                interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(interaction.playerId(), List.of()),
                interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1,
                "Choose up to one creature card from your hand or graveyard to exile.");
    }

    private InteractionPromptMessage projectExileNonlandCardFromTargetHandOrGraveyardChoice(
            GameData gameData, PendingInteraction.ExileNonlandCardFromTargetHandOrGraveyardChoice interaction) {
        UUID targetPlayerId = interaction.targetPlayerId();
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(targetPlayerId, List.of()), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()), interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1,
                "Choose a card from that player's hand or graveyard to exile.");
    }

    private InteractionPromptMessage projectArtifactPermanentOrGraveyardCardChoice(
            GameData gameData, PendingInteraction.ArtifactPermanentOrGraveyardCardChoice interaction) {
        UUID playerId = interaction.playerId();
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .map(Permanent::getCard).toList(), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(playerId, List.of()), interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1, interaction.prompt());
    }

    private InteractionPromptMessage projectBeholdChoice(
            GameData gameData, PendingInteraction.BeholdChoice interaction) {
        UUID playerId = interaction.playerId();
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .map(Permanent::getCard).toList(), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(playerId, List.of()), interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1, interaction.prompt());
    }

    private InteractionPromptMessage projectPerpetualCreatureCardOrPermanentChoice(
            GameData gameData, PendingInteraction.PerpetualCreatureCardOrPermanentChoice interaction) {
        UUID playerId = interaction.playerId();
        List<CardView> cardViews = new ArrayList<>();
        addMatchingCardViews(gameData, cardViews,
                gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .map(Permanent::getCard).toList(), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(playerId, List.of()), interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1, 1, interaction.prompt());
    }

    private InteractionPromptMessage projectAttachAurasChoice(
            GameData gameData, PendingInteraction.AttachAurasChoice interaction) {
        UUID playerId = interaction.playerId();
        List<CardView> cardViews = new ArrayList<>();
        List<Card> battlefieldCards = new ArrayList<>();
        gameData.forEachPermanent((owner, permanent) -> battlefieldCards.add(permanent.getCard()));
        addMatchingCardViews(gameData, cardViews, battlefieldCards, interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerGraveyards.getOrDefault(playerId, List.of()), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerHands.getOrDefault(playerId, List.of()), interaction.validCardIds());
        addMatchingCardViews(gameData, cardViews,
                gameData.playerDecks.getOrDefault(playerId, List.of()), interaction.validCardIds());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, interaction.maxCount(),
                interaction.maxCount() == 1
                        ? "Choose " + (interaction.includeEquipment() ? "an Aura or Equipment" : "an Aura")
                        + " to attach to " + interaction.sourceName() + "."
                        : "Choose any number of "
                        + (interaction.includeEquipment() ? "Auras or Equipment" : "Auras")
                        + " to attach to " + interaction.sourceName() + ".");
    }

    private InteractionPromptMessage projectReturnAurasFromGraveyardChoice(
            GameData gameData, PendingInteraction.ReturnAurasFromGraveyardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), interaction.validCardIds().size(),
                "Choose any number of Auras to return attached to creatures you control.");
    }

    /**
     * The selection as {@code recipientId} reads it: its prompt rendered for that player, so a face-down object it
     * names is named only to a recipient who may look at it (CR 708.5, 708.6).
     */
    private InteractionPromptMessage projectMultiPermanentChoice(
            GameData gameData, PendingInteraction.MultiPermanentChoice interaction, UUID recipientId) {
        List<Card> cards = cardsByIds(gameData, interaction.validCardIds(), recipientId);
        return InteractionPromptMessage.multiPermanentPick(
                new ArrayList<>(interaction.validIds()), new ArrayList<>(interaction.validPlayerIds()),
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, cards),
                interaction.maxCount(), interaction.prompt().renderFor(recipientId));
    }

    /** The graveyard pick, its prompt rendered for {@code recipientId} (CR 708.5, 708.6). */
    private InteractionPromptMessage projectMultiGraveyardChoice(
            GameData gameData, PendingInteraction.MultiGraveyardChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(),
                interaction.cards().stream()
                        .map(card -> exiledCardView(gameData, interaction.decidingPlayerId(), card)).toList(),
                interaction.maxCount(),
                renderFor(interaction.prompt(), recipientId));
    }

    private InteractionPromptMessage projectCommandZoneCardChoice(
            GameData gameData, PendingInteraction.CommandZoneCardChoice interaction) {
        List<Card> commandZone = gameData.playerCommandZones
                .getOrDefault(interaction.playerId(), List.of())
                .stream()
                .filter(card -> interaction.validCardIds().contains(card.getId()))
                .toList();
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, commandZone), 1, interaction.prompt());
    }

    private InteractionPromptMessage projectRemoveTimeCounterCostChoice(
            GameData gameData, PendingInteraction.RemoveTimeCounterCostChoice interaction) {
        List<CardView> cardViews = new ArrayList<>();
        List<Card> battlefieldCards = gameData.playerBattlefields
                .getOrDefault(interaction.playerId(), List.of())
                .stream()
                .filter(permanent -> permanent.getCounterCount(
                        com.github.laxika.magicalvibes.model.CounterType.TIME) > 0)
                .map(Permanent::getCard)
                .toList();
        addMatchingCardViews(gameData, cardViews, battlefieldCards, interaction.validCardIds());
        synchronized (gameData.exiledCards) {
            gameData.exiledCards.stream()
                    .filter(entry -> interaction.playerId().equals(entry.ownerId()))
                    .filter(entry -> interaction.validCardIds().contains(entry.card().getId()))
                    .filter(entry -> gameData.exiledCardHasCounter(
                            entry.card().getId(), com.github.laxika.magicalvibes.model.CounterType.TIME))
                    .map(ExiledCardEntry::card)
                    .map(card -> exiledCardView(gameData, interaction.decidingPlayerId(), card))
                    .forEach(cardViews::add);
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews, 1, interaction.prompt());
    }

    /**
     * The choice as {@code recipientId} reads it: the prompt and each option label rendered for that player, so a
     * face-down object is named only to a recipient who may look at it (CR 708.5, 708.6). The labels come from
     * {@link ChoiceOption#labelsFor}, the same rendering {@code GameService} maps the recipient's answer back with;
     * card names that can't be chosen are left out after rendering, so the labels shown stay those it maps.
     */
    private InteractionPromptMessage projectColorChoice(
            GameData gameData, PendingInteraction.ColorChoice interaction, UUID recipientId) {
        List<String> keys = interaction.keys();
        List<String> labels = ChoiceOption.labelsFor(interaction.choices(), recipientId);
        boolean filterNames = gameQueryService != null && isCardNameChoice(interaction.context());
        List<String> options = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            if (filterNames && gameQueryService.isCardNameUnchoosable(gameData, keys.get(i))) {
                continue;
            }
            options.add(labels.get(i));
            if (interaction.disabledOptions().contains(keys.get(i))) {
                disabled.add(labels.get(i));
            }
        }
        return InteractionPromptMessage.listPick(
                options,
                interaction.prompt().renderFor(recipientId),
                isCardNameChoice(interaction.context()),
                disabled);
    }

    private InteractionPromptMessage projectRevealedHandChoice(
            GameData gameData, PendingInteraction.RevealedHandChoice interaction) {
        List<CardView> cardViews =
                cardViews(gameData, gameData.playerHands.getOrDefault(interaction.targetPlayerId(), List.of()));
        return InteractionPromptMessage.cardIndexPick(
                cardViews,
                interaction.validIndices(),
                interaction.prompt(),
                interaction.optional());
    }

    private InteractionPromptMessage projectWordOfCommandCardChoice(
            GameData gameData, PendingInteraction.WordOfCommandCardChoice interaction) {
        return InteractionPromptMessage.cardIndexPick(
                cardViews(gameData, gameData.playerHands.getOrDefault(interaction.targetPlayerId(), List.of())),
                interaction.validIndices(), interaction.prompt(), false);
    }

    private InteractionPromptMessage projectAlternatingHandExileChoice(
            GameData gameData, PendingInteraction.AlternatingHandExileChoice interaction) {
        List<CardView> cardViews =
                cardViews(gameData, gameData.playerHands.getOrDefault(interaction.targetPlayerId(), List.of()));
        boolean choosingOwnHand = interaction.decidingPlayerId().equals(interaction.targetPlayerId());
        String prompt = choosingOwnHand
                ? "Exile a card from your hand (you will return the cards you exile this way)."
                : "Exile a card from "
                        + gameData.playerIdToName.getOrDefault(interaction.targetPlayerId(), "that player")
                        + "'s hand (it will go to their graveyard).";
        return InteractionPromptMessage.cardIndexPick(
                cardViews, interaction.validIndices(), prompt, false);
    }

    private InteractionPromptMessage projectRevealCardsDiscardChoice(
            GameData gameData, PendingInteraction.RevealCardsDiscardChoice interaction) {
        List<Card> targetHand =
                gameData.playerHands.getOrDefault(interaction.targetPlayerId(), List.of());
        List<CardView> cardViews;
        if (interaction.revealStage()) {
            cardViews = cardViews(gameData, targetHand);
        } else {
            Map<UUID, Card> handById = targetHand.stream()
                    .collect(Collectors.toMap(Card::getId, Function.identity(), (left, right) -> left));
            cardViews = interaction.revealedCardIds().stream()
                    .map(handById::get)
                    .filter(java.util.Objects::nonNull)
                    .map(card -> cardView(gameData, card))
                    .toList();
        }
        return InteractionPromptMessage.cardIndexPick(
                cardViews,
                interaction.validIndices(),
                revealCardsDiscardPrompt(gameData, interaction),
                false);
    }

    private InteractionPromptMessage projectGraveyardChoice(
            GameData gameData, PendingInteraction.GraveyardChoice interaction) {
        List<Card> pool = interaction.cardPool();
        if (pool == null) {
            return InteractionPromptMessage.graveyardIndexPick(
                    interaction.validIndices(), interaction.prompt(), false);
        }
        return InteractionPromptMessage.graveyardPoolIndexPick(interaction.validIndices(),
                pool.stream().map(card -> poolCardView(gameData, interaction.decidingPlayerId(), card)).toList(),
                interaction.prompt());
    }

    /**
     * A pool card as {@code viewerId} may see it: a graveyard card, or an exiled one face up or that the viewer may
     * look at, is shown; any other (a card exiled face down) is the face-down placeholder (CR 406.3).
     */
    private CardView poolCardView(GameData gameData, UUID viewerId, Card card) {
        boolean inSomeGraveyard = gameData.playerGraveyards.values().stream()
                .anyMatch(graveyard -> graveyard.stream().anyMatch(c -> c.getId().equals(card.getId())));
        boolean exiledInView = gameData.findExiledCard(card.getId()) != null && maySee(gameData, viewerId, card);
        return inSomeGraveyard || exiledInView
                ? cardView(gameData, card)
                : faceDownCardView(gameData, viewerId, card);
    }

    private InteractionPromptMessage projectGraveyardExileCostChoice(
            GameData gameData, PendingInteraction.GraveyardExileCostChoice interaction) {
        return InteractionPromptMessage.graveyardIndexPick(
                interaction.validIndices(), interaction.prompt(), false);
    }

    private InteractionPromptMessage projectActivatedAbilityGraveyardExileCostChoice(
            GameData gameData, PendingInteraction.ActivatedAbilityGraveyardExileCostChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), interaction.minimumCards(),
                interaction.maximumCards(), interaction.prompt());
    }

    /** The craft material pick, naming the crafting permanent as {@code recipientId} may see it (CR 708.5). */
    private InteractionPromptMessage projectCraftMaterialChoice(
            GameData gameData, PendingInteraction.CraftMaterialChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), interaction.minimumCards(),
                interaction.maximumCards(), renderFor(interaction.prompt(), recipientId));
    }

    private InteractionPromptMessage projectActivatedAbilityGraveyardLibraryCostChoice(
            GameData gameData, PendingInteraction.ActivatedAbilityGraveyardLibraryCostChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                interaction.validCardIds(), cardViews(gameData, interaction.cards()), interaction.cards().size(), interaction.prompt());
    }

    private InteractionPromptMessage projectHandChoice(
            PendingInteraction.HandChoice interaction, String prompt, boolean declinable) {
        return InteractionPromptMessage.cardIndexPick(
                interaction.validIndices(), prompt, declinable);
    }

    private InteractionPromptMessage projectPerpetualHandOrGraveyardCardChoice(
            GameData gameData, PendingInteraction.PerpetualHandOrGraveyardCardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, interaction.cards()), 1, 1,
                interaction.prompt());
    }

    private InteractionPromptMessage projectPutCardsFromHandOnLibraryCardChoice(
            GameData gameData,
            PendingInteraction.PutCardsFromHandOnLibraryCardChoice interaction) {
        String destination = switch (interaction.placement()) {
            case TOP -> "top of";
            case BOTTOM -> "the bottom of";
            case PLAYER_CHOICE -> "top or bottom of";
        };
        String prompt;
        if (interaction.swapWithLibraryTop()) {
            prompt = "Choose any number of cards to exile face down and swap for the top of your library.";
        } else {
            prompt = "Choose " + interaction.maxCount() + " card(s) to put on " + destination
                    + " your library.";
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews(gameData, interaction.cards()),
                interaction.maxCount(),
                prompt);
    }

    private InteractionPromptMessage projectPutCardsFromHandOnLibraryDestinationChoice(
            GameData gameData,
            PendingInteraction.PutCardsFromHandOnLibraryDestinationChoice interaction) {
        return InteractionPromptMessage.listPick(
                PendingInteraction.PutCardsFromHandOnLibraryDestinationChoice.OPTIONS,
                "Put the chosen cards on the top or bottom of your library?",
                false);
    }

    private InteractionPromptMessage projectCounteredSpellLibraryDestinationChoice(
            GameData gameData,
            PendingInteraction.CounteredSpellLibraryDestinationChoice interaction) {
        return InteractionPromptMessage.listPick(
                PendingInteraction.CounteredSpellLibraryDestinationChoice.OPTIONS,
                "Put " + interaction.cardName() + " on the top or bottom of its owner's library?",
                false);
    }

    private InteractionPromptMessage projectTargetLibraryDestinationChoice(
            GameData gameData,
            PendingInteraction.TargetLibraryDestinationChoice interaction) {
        return InteractionPromptMessage.listPick(
                interaction.options(),
                "Put " + interaction.cardName() + " on the " +
                        (interaction.firstOption().equalsIgnoreCase("Top")
                                ? "top"
                        : interaction.firstOption().toLowerCase()) +
                        " or bottom of its owner's library?",
                false);
    }

    private InteractionPromptMessage projectLibrarySearchDestinationChoice(
            GameData gameData,
            PendingInteraction.LibrarySearchDestinationChoice interaction) {
        return InteractionPromptMessage.listPick(
                interaction.options(),
                interaction.allowBattlefieldTapped()
                        ? "Put " + interaction.card().getName() + " into your hand or onto the battlefield tapped?"
                        : "Put " + interaction.card().getName() + " into your hand or graveyard?",
                false);
    }

    private InteractionPromptMessage projectSylvanLibraryChoice(
            GameData gameData, PendingInteraction.SylvanLibraryChoice interaction) {
        List<Card> hand = gameData.playerHands.getOrDefault(interaction.playerId(), List.of());
        Map<UUID, Card> handById = hand.stream()
                .collect(Collectors.toMap(Card::getId, Function.identity(), (left, right) -> left));
        List<UUID> validIds = interaction.drawnThisTurnCardIds().stream()
                .filter(handById::containsKey)
                .toList();
        List<CardView> cardViews = validIds.stream()
                .map(handById::get)
                .map(card -> cardView(gameData, card))
                .toList();
        return InteractionPromptMessage.multiCardPick(
                validIds,
                cardViews,
                interaction.resolveCount(),
                "Choose up to " + interaction.resolveCount()
                        + " card(s) drawn this turn to put on top of your library. You pay 4 life "
                        + "for each of the " + interaction.resolveCount() + " you don't put back.");
    }

    private InteractionPromptMessage projectLibraryRevealChoice(
            GameData gameData, PendingInteraction.LibraryRevealChoice interaction) {
        if (interaction.prompt() == null) {
            return null;
        }
        Map<UUID, Card> cardsById = interaction.allCards().stream()
                .collect(Collectors.toMap(Card::getId, Function.identity(), (left, right) -> left));
        List<CardView> cardViews = cardViews(gameData, interaction.allCards());
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                cardViews,
                interaction.maxCount(),
                interaction.prompt());
    }

    private InteractionPromptMessage projectSpellbookCardChoice(
            GameData gameData, PendingInteraction.SpellbookCardChoice interaction, UUID recipientId) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, interaction.cards()),
                interaction.minCount(), interaction.maxCount(),
                interaction.prompt().renderFor(recipientId));
    }

    private InteractionPromptMessage projectApplejackToyChoice(
            GameData gameData, PendingInteraction.ApplejackToyChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, interaction.toys()), 1,
                "Choose a toy.");
    }

    /** The library pick, its prompt rendered for {@code recipientId} (CR 708.5, 708.6). */
    private InteractionPromptMessage projectLibrarySearch(
            GameData gameData, PendingInteraction.LibrarySearch interaction, UUID recipientId) {
        List<Card> offered = interaction.params().cards();
        List<Card> shown = new ArrayList<>(offered);
        List<Card> lookedAt = interaction.params().sourceCards();
        // The cards looked at that can't be chosen are shown too (CR 701.20e), after those that can.
        if (lookedAt != null && lookedAt.containsAll(offered)) {
            lookedAt.stream().filter(card -> !offered.contains(card)).forEach(shown::add);
        }
        return InteractionPromptMessage.libraryIndexPick(
                cardViews(gameData, shown), offered.size(),
                renderFor(interaction.messagePrompt(), recipientId),
                interaction.messageCanFailToFind());
    }

    private InteractionPromptMessage projectExchangeOutsideGameCardChoice(
            GameData gameData, PendingInteraction.ExchangeOutsideGameCardChoice interaction) {
        String cardDescription = CardPredicateUtils.describeFilter(interaction.filter());
        if (!cardDescription.endsWith("card")) {
            cardDescription += " card";
        }
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()), cardViews(gameData, interaction.cards()), 1,
                "You may reveal a " + cardDescription
                        + " you own from outside the game to exchange with a card in your hand.");
    }

    private InteractionPromptMessage projectSuspendedCardTimeCounterChoice(
            GameData gameData, PendingInteraction.SuspendedCardTimeCounterChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                interaction.sourceCardName() + " — choose a suspended card you own to remove "
                        + interaction.amount() + " time counter(s) from.");
    }

    private InteractionPromptMessage projectOpponentOwnedExiledCardToGraveyardChoice(
            GameData gameData, PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                "You may put a card an opponent owns from exile into that player's graveyard.");
    }

    private InteractionPromptMessage projectTwoOpponentOwnedExiledCardsToGraveyardChoice(
            GameData gameData, PendingInteraction.TwoOpponentOwnedExiledCardsToGraveyardChoice interaction) {
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                2,
                "You may put two cards your opponents own from exile into their owners' graveyards.");
    }

    private InteractionPromptMessage projectAminatousAuguryChoice(
            GameData gameData, PendingInteraction.AminatousAuguryChoice interaction) {
        String prompt = interaction.offeredCardType() == CardType.LAND
                ? "You may put a land card from among the exiled cards onto the battlefield."
                : "You may cast " + articleFor(interaction.offeredCardType())
                        + interaction.offeredCardType().getDisplayName().toLowerCase()
                        + " spell from among the exiled cards without paying its mana cost.";
        return InteractionPromptMessage.multiCardPick(
                new ArrayList<>(interaction.validCardIds()),
                exiledCardViews(gameData, interaction.decidingPlayerId(), interaction.validCardIds()),
                1,
                prompt);
    }

    private static String articleFor(CardType cardType) {
        return switch (cardType) {
            case ARTIFACT, ENCHANTMENT, INSTANT -> "an ";
            default -> "a ";
        };
    }

    /**
     * The pick as {@code recipientId} reads it: its prompt rendered for that player, so a face-down object it names
     * is named only to a recipient who may look at it (CR 708.5, 708.6). Candidates that are cards in a graveyard or
     * in exile (new targets for a copied spell or ability), or face up in the command zone (a source of damage), come
     * with their views, as that player may see them.
     */
    private InteractionPromptMessage projectPermanentChoice(
            GameData gameData, PendingInteraction.PermanentChoice interaction, UUID recipientId) {
        List<CardView> cards = new ArrayList<>();
        List<UUID> shownIds = new ArrayList<>();
        for (UUID id : interaction.validPermanentIds()) {
            shownIds.add(FaceDownVisibility.exiledCardIdShownTo(gameData, id, recipientId));
            ExiledCardEntry exiled = gameData.findExiledCard(id);
            if (exiled != null) {
                cards.add(exiledCardView(gameData, recipientId, exiled.card()));
                continue;
            }
            gameData.playerGraveyards.values().stream().flatMap(List::stream)
                    .filter(card -> card.getId().equals(id))
                    .findFirst()
                    .or(() -> spellCastThisTurnGone(gameData, id))
                    .or(() -> Optional.ofNullable(gameData.findFaceUpCommandZoneObject(id))
                            .map(GameData.CommandZoneObject::card))
                    // A spell cast this turn may be a hidden card by now, whose later changes aren't public.
                    .map(card -> GameViewProjectionFactory.withPublicCharacteristics(gameData, card,
                            cardViewFactory.create(card)))
                    // A further cast of a card already cast this turn, and a scheme, have an id of their own.
                    .ifPresent(view -> cards.add(view.id().equals(id) ? view : view.toBuilder().id(id).build()));
        }
        return InteractionPromptMessage.permanentPick(
                shownIds, cards, interaction.validPlayerIds(),
                interaction.prompt().renderFor(recipientId));
    }

    /**
     * The spell cast this turn as {@code id} ({@link CastHistory#castsById}) that is no longer on the stack, wherever
     * its card is now (a sorcery returned to its owner's hand by its buyback): every player saw it cast.
     */
    private static Optional<Card> spellCastThisTurnGone(GameData gameData, UUID id) {
        if (gameData.stack.stream().anyMatch(entry -> entry.getCard().getId().equals(id))) {
            return Optional.empty();
        }
        return gameData.orderedPlayerIds.stream()
                .map(playerId -> CastHistory.castsById(gameData.turnHistory(), playerId).get(id))
                .filter(Objects::nonNull)
                .map(SpellEvent.Cast::spellCard)
                .findFirst();
    }

    private InteractionPromptMessage projectMaySearchLibraryChoice(
            GameData gameData, PendingInteraction.MaySearchLibraryChoice interaction) {
        return InteractionPromptMessage.acceptDecline("Do you search? " + interaction.searchPrompt(), true, null);
    }

    private InteractionPromptMessage projectAdNauseamRepeatChoice(
            GameData gameData, PendingInteraction.AdNauseamRepeatChoice interaction) {
        return InteractionPromptMessage.acceptDecline(
                "Reveal the next card and lose life equal to its mana value? ("
                        + interaction.sourceName() + ")",
                true,
                null);
    }

    private InteractionPromptMessage projectForbiddenRitualRepeatChoice(
            GameData gameData, PendingInteraction.ForbiddenRitualRepeatChoice interaction) {
        return InteractionPromptMessage.acceptDecline(
                "Sacrifice another nontoken permanent and repeat? ("
                        + interaction.sourceName() + ")",
                true,
                null);
    }

    private InteractionPromptMessage projectExiledPermanentPutOntoBattlefieldChoice(
            GameData gameData, PendingInteraction.ExiledPermanentPutOntoBattlefieldChoice interaction) {
        return InteractionPromptMessage.acceptDecline(
                "Put " + interaction.cardName() + " onto the battlefield? ("
                        + interaction.sourceName() + ")",
                true,
                null);
    }

    private InteractionPromptMessage projectLimDulsVaultRepeatChoice(
            GameData gameData, PendingInteraction.LimDulsVaultRepeatChoice interaction) {
        // The accept/decline shape carries no card list, so the looked-at cards are named in the
        // prompt text; it is delivered only to the deciding player, so the information stays private.
        String names = interaction.lookedAt().stream().map(Card::getName).collect(Collectors.joining(", "));
        boolean canPayLife = gameData.getLife(interaction.playerId()) >= 1
                && (gameQueryService == null
                || gameQueryService.canPlayerLoseLife(gameData, interaction.playerId()));
        return InteractionPromptMessage.acceptDecline(
                "Top of your library: " + names + ". Pay 1 life to put them on the bottom and look at five more?",
                canPayLife,
                null);
    }

    private InteractionPromptMessage projectLimDulsVaultOrderChoice(
            GameData gameData, PendingInteraction.LimDulsVaultOrderChoice interaction) {
        return InteractionPromptMessage.cardOrder(
                cardViews(gameData, interaction.cards()),
                interaction.toBottom()
                        ? "Put these cards on the bottom of your library in any order"
                        : "Put these cards on top of your library in any order");
    }

    private AvailableAttackersMessage projectAttackerDeclaration(
            GameData gameData, PendingInteraction.AttackerDeclaration interaction) {
        List<AttackTarget> targets = interaction.availableTargets().stream()
                .map(target -> new AttackTarget(
                        target.id().toString(), target.name(), target.isPlayer()))
                .toList();
        return new AvailableAttackersMessage(
                interaction.attackerIndices(),
                interaction.mustAttackIndices(),
                targets,
                interaction.taxPerCreature(),
                interaction.mustAttackWithAtLeastOne(),
                interaction.choosingForOpponent());
    }

    private AvailableBlockersMessage projectBlockerDeclaration(
            GameData gameData, PendingInteraction.BlockerDeclaration interaction) {
        return new AvailableBlockersMessage(
                interaction.blockerIndices(),
                interaction.attackerIndices(),
                interaction.legalBlockPairs(),
                interaction.mustBeBlockedAttackerIndices(),
                interaction.menaceAttackerIndices(),
                interaction.mustBlockRequirements(),
                interaction.choosingForOpponent());
    }

    /**
     * The assignment as its recipient reads it: a face-down creature they may look at is named, so they can tell it
     * from their others (CR 708.6).
     */
    private CombatDamageAssignmentNotification projectCombatDamageAssignment(
            GameData gameData, PendingInteraction.CombatDamageAssignment interaction, UUID recipientId) {
        List<CombatDamageTargetView> targetViews = interaction.validTargets().stream()
                .map(target -> new CombatDamageTargetView(
                        target.id().toString(),
                        target.name().renderFor(recipientId),
                        target.lethalDamageThreshold(),
                        target.currentDamage(),
                        target.isPlayer()))
                .toList();
        return new CombatDamageAssignmentNotification(
                interaction.attackerIndex(),
                interaction.attackerPermanentId().toString(),
                interaction.attacker().renderFor(recipientId),
                interaction.totalDamage(),
                targetViews,
                interaction.isTrample(),
                interaction.isDeathtouch(),
                interaction.singleRecipient());
    }

    private String revealCardsDiscardPrompt(
            GameData gameData, PendingInteraction.RevealCardsDiscardChoice interaction) {
        if (interaction.revealStage()) {
            return interaction.revealedCardIds().isEmpty()
                    ? "Choose " + interaction.remainingCount() + " cards to reveal."
                    : "Choose another card to reveal.";
        }
        String targetName =
                gameData.playerIdToName.getOrDefault(interaction.targetPlayerId(), "that player");
        if (interaction.remainingCount() < interaction.discardCount()) {
            return "Choose another card for " + targetName + " to discard.";
        }
        return interaction.remainingCount() > 1
                ? "Choose " + interaction.remainingCount() + " cards for " + targetName
                        + " to discard."
                : "Choose a card for " + targetName + " to discard.";
    }

    private String describeExiledPile(GameData gameData, UUID viewerId, List<UUID> cardIds) {
        if (cardIds.isEmpty()) {
            return "empty";
        }
        return cardIds.stream()
                .map(gameData::findExiledCard)
                .filter(java.util.Objects::nonNull)
                .map(entry -> maySee(gameData, viewerId, entry.card()) ? entry.card().getName() : FACE_DOWN_CARD)
                .collect(Collectors.joining(", "));
    }

    private String describeCards(List<Card> cards) {
        if (cards.isEmpty()) {
            return "empty";
        }
        return cards.stream().map(Card::getName).collect(Collectors.joining(", "));
    }

    private Permanent findPermanent(GameData gameData, UUID permanentId) {
        if (permanentId == null) {
            return null;
        }
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> permanentId.equals(permanent.getId()))
                .findFirst()
                .orElse(null);
    }

    /** The exiled cards as {@code viewerId} may see them: a face-down one nameless (CR 406.3). */
    private List<CardView> exiledCardViews(GameData gameData, UUID viewerId, List<UUID> cardIds) {
        List<CardView> views = new ArrayList<>();
        for (UUID cardId : cardIds) {
            ExiledCardEntry entry = gameData.findExiledCard(cardId);
            if (entry != null) {
                views.add(exiledCardView(gameData, viewerId, entry.card()));
            }
        }
        return views;
    }

    /** {@code card} as {@code viewerId} may see it, if it is in exile face down without its characteristics. */
    private CardView exiledCardView(GameData gameData, UUID viewerId, Card card) {
        return maySee(gameData, viewerId, card)
                ? cardView(gameData, card)
                : faceDownCardView(gameData, viewerId, card);
    }

    /** The nameless placeholder for a card exiled face down that {@code viewerId} may not look at. */
    private static CardView faceDownCardView(GameData gameData, UUID viewerId, Card card) {
        return CardView.builder()
                .id(FaceDownVisibility.exiledCardIdShownTo(gameData, card.getId(), viewerId))
                .name(FACE_DOWN_CARD)
                .build();
    }

    private boolean maySee(GameData gameData, UUID viewerId, Card card) {
        ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
        return exiled == null || !exiled.faceDown() || FaceDownVisibility.mayLookAtExiledCard(gameData, card.getId(), viewerId);
    }

    private List<CardView> cardViews(GameData gameData, List<Card> cards) {
        return cards.stream().map(card -> cardView(gameData, card)).toList();
    }

    /**
     * {@code card} as it is in the game, with its perpetual changes and the color chosen for it as a commander. Every
     * card a prompt shows its reader goes through here; a card they may not look at gets {@link #faceDownCardView}.
     */
    private CardView cardView(GameData gameData, Card card) {
        return GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, cardViewFactory.create(card));
    }

    /**
     * The cards of {@code cardIds} in a graveyard, or in {@code recipientId}'s own hand: a hand is shown only to its
     * owner (CR 402.3).
     */
    private List<Card> cardsByIds(GameData gameData, List<UUID> cardIds, UUID recipientId) {
        if (cardIds.isEmpty()) {
            return List.of();
        }
        List<Card> ownHand = gameData.playerHands.getOrDefault(recipientId, List.of());
        List<Card> cards = new ArrayList<>();
        for (UUID cardId : cardIds) {
            java.util.stream.Stream.concat(gameData.playerGraveyards.values().stream().flatMap(List::stream),
                            ownHand.stream())
                    .filter(card -> card.getId().equals(cardId))
                    .findFirst()
                    .ifPresent(cards::add);
        }
        return cards;
    }

    private void addMatchingCardViews(
            GameData gameData, List<CardView> target, List<Card> cards, List<UUID> validCardIds) {
        cards.stream()
                .filter(card -> validCardIds.contains(card.getId()))
                .map(card -> cardView(gameData, card))
                .forEach(target::add);
    }

    private static boolean isCardNameChoice(ChoiceContext context) {
        return ChoiceHandlerService.isCardNameChoice(context);
    }

    private <T extends PendingInteraction> void register(
            Class<T> interactionType, ProjectionStrategy<T> strategy) {
        registerForRecipient(interactionType,
                (gameData, interaction, recipientId) -> strategy.project(gameData, interaction));
    }

    private <T extends PendingInteraction> void registerForRecipient(
            Class<T> interactionType, RecipientProjectionStrategy<T> strategy) {
        RecipientProjectionStrategy<?> previous = strategies.putIfAbsent(interactionType, strategy);
        if (previous != null) {
            throw new IllegalStateException(
                    "Duplicate interaction prompt projection for " + interactionType.getName());
        }
    }

    @SuppressWarnings("unchecked")
    private RecipientProjectionStrategy<PendingInteraction> strategyFor(PendingInteraction interaction) {
        RecipientProjectionStrategy<?> strategy = strategies.get(interaction.getClass());
        if (strategy == null) {
            throw new IllegalArgumentException(
                    "No interaction prompt projection registered for "
                            + interaction.getClass().getName());
        }
        return (RecipientProjectionStrategy<PendingInteraction>) strategy;
    }

    /** A projection whose text is the same whoever receives it. */
    @FunctionalInterface
    private interface ProjectionStrategy<T extends PendingInteraction> {
        Object project(GameData gameData, T interaction);
    }

    /** A projection that renders its text for the player it is sent to. */
    @FunctionalInterface
    private interface RecipientProjectionStrategy<T extends PendingInteraction> {
        Object project(GameData gameData, T interaction, UUID recipientId);
    }
}
