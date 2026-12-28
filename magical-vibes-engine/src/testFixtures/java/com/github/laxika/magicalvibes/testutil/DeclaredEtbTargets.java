package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Lets a test name a permanent spell's ETB targets in the cast call, as a shorthand for answering the
 * ETB trigger's target prompt.
 *
 * <p>A permanent spell's ETB abilities choose their targets as they are put on the stack
 * (CR 603.3d), so the engine never takes them while the spell is cast. The harness casts the spell
 * without them, checks them against the card's ETB target declaration right away (so an illegal
 * choice still fails at the cast call), and answers each of the card's ETB target prompts with them
 * once those prompts open. A prompt that none of the declared targets fits is left to the test, so a
 * card with several ETB abilities can declare targets for one of them and answer the others itself.</p>
 */
final class DeclaredEtbTargets {

    /**
     * The targets to hand to the engine's cast call, plus the ETB targets the harness answers later
     * ({@code null} when the cast keeps its targets).
     */
    record CastTargets(UUID targetId, List<UUID> targetIds, List<UUID> etbTargets) {}

    private static final int ANSWER_LIMIT = 1000;

    private final GameData gameData;
    private final GameService gameService;
    private final TargetLegalityService targetLegalityService;
    private final TargetabilityService targetabilityService;
    private final List<Player> players;
    private final List<Declaration> declarations = new ArrayList<>();

    DeclaredEtbTargets(GameData gameData, GameService gameService, TargetLegalityService targetLegalityService,
                       TargetabilityService targetabilityService, List<Player> players) {
        this.gameData = gameData;
        this.gameService = gameService;
        this.targetLegalityService = targetLegalityService;
        this.targetabilityService = targetabilityService;
        this.players = players;
    }

    /**
     * Splits a cast helper's targets: a permanent spell whose only targets belong to its ETB
     * abilities is cast with none, and the targets are validated now for its ETB prompts. Any other
     * spell keeps its targets. {@code targetIds} is {@code null} when the cast helper takes no target
     * list; an explicit empty list declares that the ETB abilities choose no targets.
     * {@code permanentFace} is false for helpers that may instead cast an instant or sorcery face of
     * the card (an Omen or Adventure), whose targets are left alone.
     */
    CastTargets prepare(Player player, Card card, boolean permanentFace, UUID targetId, List<UUID> targetIds,
                        int xValue, boolean kicked) {
        List<UUID> listed = targetIds == null ? List.of() : targetIds;
        if (card != null && targetId == null && listed.size() > 1 && auraWithEtbTargetGroup(card)) {
            // An Aura's enchant target is its spell's own target; the rest belong to its ETB ability.
            List<UUID> etbTargets = List.copyOf(listed.subList(1, listed.size()));
            GameActionException.throwIfPresent(
                    targetLegalityService.checkSpellTargetGroup(gameData, card, 1, etbTargets, player.getId(),
                    xValue, kicked));
            return new CastTargets(listed.getFirst(), List.of(), etbTargets);
        }
        if (card == null || targetId == null && targetIds == null
                || !EffectResolution.targetsOnlyWithEtbAbilities(card)
                || !permanentFace && hasSpellBackFace(card)) {
            return new CastTargets(targetId, listed, null);
        }
        List<UUID> etbTargets = new ArrayList<>();
        if (targetId != null) {
            etbTargets.add(targetId);
        }
        etbTargets.addAll(listed);
        if (etbTargets.isEmpty()) {
            if (card.getMaxTargets() > 0
                    && (card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE
                    || card.getMultiTargetConstraint() == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE)) {
                // Declaring no targets is only legal when each player's constraint has nothing to target.
                GameActionException.throwIfPresent(
                        targetLegalityService.checkMultiSpellTargets(gameData, card, List.of(), player.getId(), xValue,
                                kicked, false, card.getCastingCostsAndSpellEffects()));
            }
            return new CastTargets(null, List.of(), List.of());
        }
        List<TargetGroup> etbGroups = etbTargetGroups(card);
        if (!listed.isEmpty() && etbGroups.size() < card.getTargetGroups().size()
                && etbGroups.stream().allMatch(group -> group.getMinTargets() == group.getMaxTargets())
                && etbGroups.stream().mapToInt(TargetGroup::getMaxTargets).sum() == etbTargets.size()) {
            // Other groups belong to the card's other triggered abilities (Hunter's Talent's attack
            // trigger), so only the ETB ability's groups are checked against the declared targets.
            int offset = 0;
            for (TargetGroup group : etbGroups) {
                GameActionException.throwIfPresent(
                        targetLegalityService.checkSpellTargetGroup(gameData, card, group.getIndex(),
                        etbTargets.subList(offset, offset + group.getMaxTargets()), player.getId(), xValue, kicked));
                offset += group.getMaxTargets();
            }
        } else if (!listed.isEmpty() && card.getMaxTargets() > 0) {
            GameActionException.throwIfPresent(
                    targetLegalityService.checkMultiSpellTargets(gameData, card, etbTargets, player.getId(), xValue,
                            kicked, false, card.getCastingCostsAndSpellEffects()));
            validateEtbPermanentsTargetable(card, etbTargets, player.getId());
        } else if (modalEtbOption(card, xValue) != null) {
            // The mode is chosen as the spell is cast (xValue), so the target is checked against it.
            ChooseOneEffect.ChooseOneOption option = modalEtbOption(card, xValue);
            for (UUID etbTarget : etbTargets) {
                GameActionException.throwIfPresent(
                        targetLegalityService.checkEffectTargetInZone(gameData, card, option.effects(),
                        etbTarget, Zone.BATTLEFIELD, xValue, player.getId()));
                checkModeTargetFilter(option, card, etbTarget, player.getId());
            }
        } else {
            for (UUID etbTarget : etbTargets) {
                GameActionException.throwIfPresent(
                        targetLegalityService.checkSpellTargeting(gameData, card, etbTarget, null, player.getId(),
                        true, xValue, kicked));
                validateAgainstEtbEffects(card, etbTarget, player.getId(), xValue);
            }
        }
        return new CastTargets(null, List.of(), List.copyOf(etbTargets));
    }

    /** Refuses a permanent the mode's own target filter doesn't allow. */
    private void checkModeTargetFilter(ChooseOneEffect.ChooseOneOption option, Card card, UUID targetId,
                                       UUID controllerId) {
        Permanent target = GameTestEngineContext.get().getBean(GameQueryService.class)
                .findPermanentById(gameData, targetId);
        if (option.targetFilter() != null && target != null) {
            GameActionException.throwIfPresent(GameTestEngineContext.get().getBean(PredicateEvaluationService.class)
                    .checkTargetFilter(option.targetFilter(), target, FilterContext.of(gameData)
                            .withSourceCardId(card.getId()).withSourceControllerId(controllerId)));
        }
    }

    /**
     * Checks a battlefield or player target against the card's ETB effects, since the spell-slot
     * validation sees none of them: it must be legal for at least one ETB effect that targets.
     */
    /**
     * Rejects a declared permanent target that the card's ETB ability cannot target, such as a creature
     * with protection from the ability's source. The source is the card itself, so its subtypes and
     * colors decide the protection that applies.
     */
    private void validateEtbPermanentsTargetable(Card card, List<UUID> targets, UUID controllerId) {
        TargetSource source = targetabilityService.triggeredAbility(gameData, card, (UUID) null, controllerId,
                List.of(), null);
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (!targets.contains(permanent.getId())) {
                    continue;
                }
                targetabilityService.reason(gameData, permanent, source)
                        .ifPresent(reason -> {
                            throw new GameActionException(reason);
                        });
            }
        }
    }

    private void validateAgainstEtbEffects(Card card, UUID target, UUID controllerId, int xValue) {
        boolean onBattlefield = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .anyMatch(permanent -> permanent.getId().equals(target));
        if (!onBattlefield && !gameData.playerIds.contains(target)) {
            return;
        }
        Optional<GameText> firstRefusal = Optional.empty();
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (effect.targetSpec().targetPredicate() == null) {
                continue;
            }
            Optional<GameText> refusal = targetLegalityService.checkEffectTargetInZone(gameData, card, List.of(effect),
                    target, Zone.BATTLEFIELD, xValue, controllerId);
            if (refusal.isEmpty()) {
                return;
            }
            if (firstRefusal.isEmpty()) {
                firstRefusal = refusal;
            }
        }
        GameActionException.throwIfPresent(firstRefusal);
    }

    /** The ETB mode a modal enters-the-battlefield ability picks at cast time via {@code mode}, or null. */
    private static ChooseOneEffect.ChooseOneOption modalEtbOption(Card card, int mode) {
        for (CardEffect effect : card.getOwnEntryEffects()) {
            if (effect instanceof ChooseOneEffect choice && mode >= 0 && mode < choice.options().size()) {
                return choice.options().get(mode);
            }
        }
        return null;
    }

    /** The card's target groups that belong to its enter-the-battlefield ability (or to no ability). */
    private static List<TargetGroup> etbTargetGroups(Card card) {
        List<CardEffect> etbEffects = card.getOwnEntryEffects();
        return card.getTargetGroups().stream()
                .filter(group -> card.getEffectsBoundToTargetGroup(group.getIndex()).stream()
                        .allMatch(effect -> etbEffects.stream().anyMatch(etb -> etb == effect)))
                .toList();
    }

    /** Remembers the ETB targets {@link #prepare} took off a cast the engine then accepted. */
    void declare(Card card, CastTargets prepared) {
        if (card == null || prepared.etbTargets() == null) {
            return;
        }
        declarations.removeIf(declaration -> declaration.cardId.equals(card.getId()));
        declarations.add(new Declaration(card.getId(), prepared.etbTargets()));
        answerOpenPrompts();
    }

    /**
     * Answers every open ETB target prompt of a card whose targets were declared at cast.
     *
     * @return whether a prompt was answered
     */
    boolean answerOpenPrompts() {
        boolean answeredAny = false;
        for (int answered = 0; answered < ANSWER_LIMIT && !declarations.isEmpty(); answered++) {
            // A creature may die before its ability's targets are chosen (CR 704.3): the ability still asks.
            declarations.removeIf(declaration -> !declaration.used && !isOnStackOrBattlefield(declaration.cardId)
                    && !hasEtbPromptFor(declaration.cardId));
            if (!gameData.interaction.isAwaitingInput() || !answerActivePrompt()) {
                return answeredAny;
            }
            answeredAny = true;
        }
        return answeredAny;
    }

    private boolean answerActivePrompt() {
        PendingInteraction active = gameData.interaction.activeInteraction();
        if (active instanceof PendingInteraction.PermanentChoice choice) {
            if (choice.context() instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)) {
                return answerSingleTarget(choice, trigger);
            }
            return false;
        }
        if (active instanceof PendingInteraction.MultiPermanentChoice choice
                && choice.context() instanceof MultiPermanentChoiceContext.TriggerTargets door) {
            StackEntry trigger = door.pending().triggerRecord();
            List<UUID> offered = Stream.of(choice.validIds(), choice.validPlayerIds(), choice.validCardIds())
                    .flatMap(Collection::stream).toList();
            return answerDoorTargets(trigger, offered, door.minTargets(), choice.maxCount(), choice.playerId(),
                    InteractionAnswer.PermanentsChosen::new);
        }
        if (active instanceof PendingInteraction.MultiGraveyardChoice choice && choice.triggerRecord() != null) {
            return answerDoorTargets(choice.triggerRecord(), choice.validCardIds(), choice.minCount(), choice.maxCount(),
                    choice.playerId(), InteractionAnswer.CardsChosen::new);
        }
        return false;
    }

    /**
     * Answers the stack door's prompt for the targets of one instruction with the declared targets it offers. An
     * instruction that takes none of them is left to the test, unless none were declared, others of the ability took
     * some, or a later one may.
     */
    private boolean answerDoorTargets(StackEntry trigger, List<UUID> offered, int minTargets, int maxTargets,
                                      UUID playerId, Function<List<UUID>, InteractionAnswer> answer) {
        Declaration declaration = find(trigger.getCard(), trigger.getSourcePermanentId());
        if (declaration == null) {
            return false;
        }
        TriggerChoices choices = TriggerChoices.of(trigger);
        List<UUID> chosen = declared(declaration, trigger)
                .filter(offered::contains)
                .limit(maxTargets)
                .toList();
        if (chosen.isEmpty() && (minTargets > 0 || !declaration.targetIds.isEmpty()
                && choices.allTargets().stream().noneMatch(declaration.targetIds::contains)
                && choices.targets().size() + 1 == TriggerTargetLegality.instructionsOf(trigger).size())) {
            return false;
        }
        answer(playerId, answer.apply(chosen), declaration, trigger.getCard());
        return true;
    }

    /**
     * The declared targets, those the ability chose already left out, or last when its instructions may share targets:
     * they get distinct targets when the declaration lists enough of them.
     */
    private static Stream<UUID> declared(Declaration declaration, StackEntry trigger) {
        List<UUID> chosen = TriggerChoices.of(trigger).allTargets();
        Stream<UUID> others = declaration.targetIds.stream().filter(id -> !chosen.contains(id)).distinct();
        return trigger.getCard().isAllowSharedTargets()
                ? Stream.concat(others, declaration.targetIds.stream().filter(chosen::contains).distinct()) : others;
    }

    /** Answers the stack door's prompt for one target with a declared target it offers. */
    private boolean answerSingleTarget(PendingInteraction.PermanentChoice choice, StackEntry trigger) {
        Declaration declaration = find(trigger.getCard(), trigger.getSourcePermanentId());
        if (declaration == null) {
            return false;
        }
        if (declaration.targetIds.isEmpty() && TriggerTargetLegality.instructionsOf(trigger).size() == 1) {
            throw new IllegalStateException(trigger.getCard().getName()
                    + "'s ETB ability was declared with no targets, but its prompt cannot be declined");
        }
        UUID target = declared(declaration, trigger).filter(choice.validIds()::contains).findFirst().orElse(null);
        if (target == null) {
            return false;
        }
        answer(choice.playerId(), new InteractionAnswer.PermanentChosen(target), declaration, trigger.getCard());
        return true;
    }

    private void answer(UUID playerId, InteractionAnswer answer, Declaration declaration, Card card) {
        declaration.used = true;
        Player player = players.stream().filter(candidate -> candidate.getId().equals(playerId))
                .findFirst().orElseThrow();
        gameService.handleInteractionAnswer(gameData, player, answer);
        if (!hasEtbPromptFor(card.getId())) {
            declarations.remove(declaration);
        }
    }

    private boolean hasEtbPromptFor(UUID cardId) {
        if (gameData.interaction.isAwaitingInput() && promptsFor(gameData.interaction.activeInteraction(), cardId)) {
            return true;
        }
        return gameData.pendingInteractions.stream().anyMatch(pending -> promptsFor(pending, cardId));
    }

    private static boolean promptsFor(Object interaction, UUID cardId) {
        Object context = interaction;
        if (interaction instanceof PendingInteraction.PermanentChoice choice) {
            context = choice.context();
        } else if (interaction instanceof PendingInteraction.MultiPermanentChoice choice
                && choice.context() instanceof MultiPermanentChoiceContext.TriggerTargets door) {
            context = door.pending();
        } else if (interaction instanceof PendingInteraction.MultiGraveyardChoice choice && choice.triggerRecord() != null) {
            return choice.triggerRecord().getCard().getId().equals(cardId);
        }
        return context instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)
                && trigger.getCard().getId().equals(cardId);
    }

    private Declaration find(Card sourceCard, UUID sourcePermanentId) {
        for (Declaration declaration : declarations) {
            if (declaration.cardId.equals(sourceCard.getId())) {
                return declaration;
            }
            if (sourcePermanentId != null) {
                var permanent = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                        .filter(candidate -> candidate.getId().equals(sourcePermanentId))
                        .findFirst().orElse(null);
                if (permanent != null && permanent.getOriginalCard().getId().equals(declaration.cardId)) {
                    return declaration;
                }
            }
        }
        return null;
    }

    private boolean isOnStackOrBattlefield(UUID cardId) {
        return gameData.stack.stream().anyMatch(entry -> entry.getCard() != null
                && entry.getCard().getId().equals(cardId))
                || gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .anyMatch(permanent -> permanent.getCard().getId().equals(cardId)
                        || permanent.getOriginalCard().getId().equals(cardId))
                || isEnteringAfterOpenChoice(cardId);
    }

    /**
     * Whether the card's entry is paused for the open as-enters sacrifice choice (devour), between the stack and the
     * battlefield; its declared targets answer its entry abilities once it enters.
     */
    private boolean isEnteringAfterOpenChoice(UUID cardId) {
        if (!(gameData.interaction.activeInteraction() instanceof PendingInteraction.MultiPermanentChoice choice)) {
            return false;
        }
        BattlefieldEntryRequest request = switch (choice.context()) {
            case MultiPermanentChoiceContext.DevourSacrifice devour -> devour.entryRequest();
            case MultiPermanentChoiceContext.SacrificeAsEntersForCounters sacrifice -> sacrifice.entryRequest();
            case MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters removal -> removal.entryRequest();
            case MultiPermanentChoiceContext.AsEntersPayment payment -> payment.entryRequest();
            case null, default -> null;
        };
        return request != null && (request.permanent().getCard().getId().equals(cardId)
                || request.permanent().getOriginalCard().getId().equals(cardId));
    }

    private static boolean auraWithEtbTargetGroup(Card card) {
        return card.isAuraThatRequiresAttachment() && card.getTargetGroups().size() == 2
                && card.getOwnEntryEffects().stream()
                .anyMatch(effect -> card.getEffectTargetIndex(effect) == 1);
    }

    private static boolean hasSpellBackFace(Card card) {
        Card back = card.getBackFaceCard();
        return back != null && (back.hasType(CardType.INSTANT) || back.hasType(CardType.SORCERY));
    }

    private static final class Declaration {
        private final UUID cardId;
        private final List<UUID> targetIds;
        private boolean used;

        private Declaration(UUID cardId, List<UUID> targetIds) {
            this.cardId = cardId;
            this.targetIds = targetIds;
        }
    }
}
