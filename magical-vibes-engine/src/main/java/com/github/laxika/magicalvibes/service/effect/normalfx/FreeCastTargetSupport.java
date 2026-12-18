package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceSpellHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService.TargetGroupBounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Chooses every target of an instant or sorcery spell an effect casts from a graveyard, a library, a hand or outside
 * the game (CR 601.2c): a spell that takes one target keeps its cast's own one-target choice; one that takes more is asked
 * group by group, in its target groups' order ({@link PermanentChoiceContext.FreeCastTargets}). A group of a fixed
 * number of targets is asked one target at a time; a group whose number may vary ("one or two target creatures",
 * "up to N") is asked as one choice of between its minimum and maximum, which announces how many it takes with them
 * ({@link MultiPermanentChoiceContext.FreeCastTargetGroup}). Once every group is chosen, the cast's own target choice
 * is completed with the whole list and the size of each group
 * ({@link PermanentChoiceSpellHandlerService#completeFreeCastTargets}).
 *
 * <p>A target is offered only when the targets chosen so far stay legal with it, judged as a hand cast's target list
 * is ({@link TargetLegalityService#allowsTargetsChosenSoFar}).
 */
@Component
public class FreeCastTargetSupport {

    private final GameQueryService gameQueryService;
    private final TargetLegalityService targetLegalityService;
    @Autowired
    @Lazy
    private PlayerInputService playerInputService;
    @Autowired
    @Lazy
    private PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService;

    public FreeCastTargetSupport(GameQueryService gameQueryService, TargetLegalityService targetLegalityService) {
        this.gameQueryService = gameQueryService;
        this.targetLegalityService = targetLegalityService;
    }

    /**
     * Whether {@code card}, an instant or sorcery spell cast with {@code xValue} and {@code kicked}, may take more than
     * one target. A permanent spell's target groups are its abilities' (an Aura spell takes one target), so it is
     * asked with its cast's own choice.
     */
    public boolean takesSeveralTargets(GameData gameData, Card card, UUID controllerId, int xValue, boolean kicked) {
        if (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY)) {
            return false;
        }
        return targetLegalityService.spellTargetGroupBounds(gameData, card, controllerId, xValue, kicked).stream()
                .mapToLong(TargetGroupBounds::max).sum() > 1;
    }

    /**
     * The targets a cast's flow checks before it asks: {@code oneTargetCandidates}, its own one-target list, for a
     * spell that takes one target; for one that takes more, its first target's candidates when every group can be
     * given its least number of targets (CR 601.2c), else none, so the flow ends as it does for a spell with no legal
     * target. The card being cast is never among them: it is a spell on the stack as its targets are chosen
     * (CR 601.2a), an illegal target for itself (CR 115.5), though its flow may judge them while it is still in the
     * graveyard it is cast from.
     */
    public List<UUID> castableTargets(GameData gameData, Card card, List<CardEffect> spellEffects, UUID controllerId,
                                      int xValue, boolean kicked, List<UUID> oneTargetCandidates) {
        if (!takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            return oneTargetCandidates.contains(card.getId())
                    ? oneTargetCandidates.stream().filter(id -> !id.equals(card.getId())).toList()
                    : oneTargetCandidates;
        }
        return hasLegalTargetSet(gameData, card, spellEffects, controllerId, xValue, kicked)
                ? firstCandidates(gameData, card, spellEffects, controllerId, xValue, kicked)
                : List.of();
    }

    /**
     * Whether {@code card}, kicked, could be given every target it then takes (CR 601.2c): a kicker that adds targets
     * is offered only then. A permanent spell's kicker adds its abilities' targets, chosen as they trigger.
     */
    public boolean kickedTargetsExist(GameData gameData, Card card, UUID controllerId) {
        return !card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY)
                || hasLegalTargetSet(gameData, card, card.getCastingCostsAndSpellEffects(), controllerId, 0, true);
    }

    /**
     * Asks for the targets of a spell its flow is casting. One that takes a single target is asked with
     * {@code castChoice}, the flow's own choice, from {@code oneTargetCandidates}; one that takes more is asked group by
     * group and completes {@code castChoice} with all of them.
     */
    public void begin(GameData gameData, UUID controllerId, PermanentChoiceContext castChoice, Card card,
                      List<CardEffect> spellEffects, int xValue, boolean kicked, List<UUID> oneTargetCandidates,
                      String prompt) {
        if (!takesSeveralTargets(gameData, card, controllerId, xValue, kicked)) {
            gameData.interaction.setPermanentChoiceContext(castChoice);
            playerInputService.beginPermanentChoice(gameData, controllerId, oneTargetCandidates, prompt);
            return;
        }
        askNext(gameData, new PermanentChoiceContext.FreeCastTargets(castChoice, card, controllerId, spellEffects,
                xValue, kicked, List.of(), List.of()));
    }

    /**
     * Asks for the targets of {@code card}'s target groups after its first, whose targets {@code firstGroup} are chosen
     * already (a division's, announced with their amounts: Magma Opus), each judged with them, and completes
     * {@code castChoice} with every target, the first group's leading.
     */
    public void beginAfterFirstGroup(GameData gameData, UUID controllerId, PermanentChoiceContext castChoice,
                                     Card card, List<CardEffect> spellEffects, int xValue, boolean kicked,
                                     List<UUID> firstGroup) {
        askNext(gameData, new PermanentChoiceContext.FreeCastTargets(castChoice, card, controllerId, spellEffects,
                xValue, kicked, firstGroup, List.of(firstGroup.size())));
    }

    /**
     * Takes the target chosen, one of those offered, for the group being chosen one target at a time, and asks for
     * the next. The whole list is judged again as the cast is completed.
     */
    public void answerTarget(GameData gameData, UUID targetId, PermanentChoiceContext.FreeCastTargets progress) {
        askNext(gameData, progress.withTargets(List.of(targetId)));
    }

    /**
     * Rejects an answer to a group's choice that is too short or not legal as a whole, before the choice is closed,
     * so the player answers again.
     */
    public void validateGroupAnswer(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                                    List<UUID> targetIds) {
        if (targetIds.size() < group.minTargets()) {
            throw new IllegalStateException("Too few targets selected");
        }
        if (!allows(gameData, group.progress().withTargets(targetIds))) {
            throw new IllegalStateException("Those targets can't be chosen together");
        }
    }

    /** Takes every target chosen for a group whose number may vary, and asks for the next group. */
    public void answerGroup(GameData gameData, MultiPermanentChoiceContext.FreeCastTargetGroup group,
                            List<UUID> targetIds) {
        PermanentChoiceContext.FreeCastTargets progress = group.progress().withTargets(targetIds);
        askNext(gameData, progress.withGroupFinished(progress.chosenInGroup()));
    }

    /**
     * Asks for the next target or group, finishing each group as it reaches its maximum or runs out of legal targets
     * past its minimum. Once every group is chosen, completes the cast's own target choice with them.
     */
    private void askNext(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<TargetGroupBounds> bounds = bounds(gameData, progress);
        while (progress.groupSizes().size() < bounds.size()) {
            TargetGroupBounds group = bounds.get(progress.groupSizes().size());
            int chosen = progress.chosenInGroup();
            if (chosen >= group.max()) {
                progress = progress.withGroupFinished(chosen);
                continue;
            }
            List<UUID> candidates = candidates(gameData, progress);
            if (candidates.isEmpty()) {
                if (chosen < group.min()) {
                    // Every group could be given its least targets before the first was asked, so only a target
                    // leaving since then ends here: the cast's own choice finds its targets gone.
                    complete(gameData, progress.withGroupFinished(chosen));
                    return;
                }
                progress = progress.withGroupFinished(chosen);
                continue;
            }
            String prompt = "Choose a target for " + progress.card().getName() + ".";
            if (group.min() == group.max()) {
                gameData.interaction.setPermanentChoiceContext(progress);
                playerInputService.beginPermanentChoice(gameData, progress.controllerId(), candidates, prompt);
                return;
            }
            List<UUID> permanents = new ArrayList<>();
            List<UUID> players = new ArrayList<>();
            List<UUID> cards = new ArrayList<>();
            for (UUID candidate : candidates) {
                if (gameData.playerIds.contains(candidate)) {
                    players.add(candidate);
                } else if (gameQueryService.findPermanentById(gameData, candidate) != null) {
                    permanents.add(candidate);
                } else {
                    cards.add(candidate);
                }
            }
            playerInputService.beginMultiPermanentOrPlayerChoice(gameData, progress.controllerId(), permanents,
                    players, cards, Math.min(candidates.size(), group.max() - chosen),
                    new MultiPermanentChoiceContext.FreeCastTargetGroup(progress, group.min() - chosen),
                    "Choose " + (group.min() == 0 ? "up to " + group.max() : group.min() + " to " + group.max())
                            + " targets for " + progress.card().getName() + ".");
            return;
        }
        complete(gameData, progress);
    }

    private void complete(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<Integer> sizes = new ArrayList<>(progress.groupSizes());
        while (sizes.size() < progress.card().getTargetGroups().size()) {
            sizes.add(0);
        }
        permanentChoiceSpellHandlerService.completeFreeCastTargets(gameData,
                new PermanentChoiceContext.FreeCastTargets(progress.castChoice(), progress.card(),
                        progress.controllerId(), progress.spellEffects(), progress.xValue(), progress.kicked(),
                        progress.chosenTargets(), sizes));
    }

    /**
     * Whether a full legal set of targets exists (CR 601.2c): every group given its least number of targets, each
     * the first that stays legal with those chosen before it.
     */
    private boolean hasLegalTargetSet(GameData gameData, Card card, List<CardEffect> spellEffects,
                                      UUID controllerId, int xValue, boolean kicked) {
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(null, card,
                controllerId, spellEffects, xValue, kicked, List.of(), List.of());
        for (TargetGroupBounds group : bounds(gameData, progress)) {
            for (int slot = 0; slot < group.min(); slot++) {
                List<UUID> candidates = candidates(gameData, progress);
                if (candidates.isEmpty()) {
                    return false;
                }
                progress = progress.withTargets(List.of(candidates.getFirst()));
            }
            progress = progress.withGroupFinished(group.min());
        }
        return true;
    }

    private List<UUID> firstCandidates(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID controllerId, int xValue, boolean kicked) {
        return candidates(gameData, new PermanentChoiceContext.FreeCastTargets(null, card, controllerId, spellEffects,
                xValue, kicked, List.of(), List.of()));
    }

    /**
     * The objects and players that may be the next target of the group being chosen; never the card being cast, a
     * spell that can't target itself (CR 115.5) though it may still be in the graveyard it is cast from.
     */
    private List<UUID> candidates(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<UUID> pool = new ArrayList<>(gameData.orderedPlayerIds);
        gameData.forEachPermanent((ignored, permanent) -> pool.add(permanent.getId()));
        gameData.playerGraveyards.values().forEach(graveyard -> graveyard.stream()
                .filter(card -> !card.getId().equals(progress.card().getId()))
                .forEach(card -> pool.add(card.getId())));
        gameData.stack.stream().map(StackEntry::getTargetableId).forEach(pool::add);
        List<UUID> candidates = gameQueryService.withQueryScope(gameData, () -> pool.stream()
                .filter(candidate -> allows(gameData, progress.withTargets(List.of(candidate))))
                .toList());
        return gameQueryService.choosablePermanentIds(gameData, candidates);
    }

    /** Whether {@code progress}'s targets stay legal, the group being chosen holding those past its finished ones. */
    private boolean allows(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        List<Integer> sizes = new ArrayList<>(progress.groupSizes());
        sizes.add(progress.chosenInGroup());
        return targetLegalityService.allowsTargetsChosenSoFar(gameData, progress.card(), progress.chosenTargets(),
                sizes, progress.controllerId(), progress.xValue(), progress.kicked(), progress.spellEffects());
    }

    private List<TargetGroupBounds> bounds(GameData gameData, PermanentChoiceContext.FreeCastTargets progress) {
        return targetLegalityService.spellTargetGroupBounds(gameData, progress.card(), progress.controllerId(),
                progress.xValue(), progress.kicked());
    }
}
