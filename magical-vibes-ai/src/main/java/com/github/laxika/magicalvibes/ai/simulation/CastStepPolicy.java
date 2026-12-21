package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.ai.AiCastPayment;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.ai.GrantSubjectShapes;
import com.github.laxika.magicalvibes.ai.SizeGatedRemovalPump;
import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.ai.StaticBoostReading;
import com.github.laxika.magicalvibes.ai.TargetPolarity;
import com.github.laxika.magicalvibes.ai.TargetPolarityClassifier;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.github.laxika.magicalvibes.service.ActingSeat.senderFor;

/**
 * The simulator's answers to the cast-session questions no search decides: every step of a cast the simulated
 * opponent makes, and the mechanical steps of the MCTS player's own casts (its costs, Phyrexian mana, convoke and
 * payment). It also ranks a spell's legal targets, which orders the MCTS player's target branches and picks the
 * opponent's target. Every answer is taken from the question's own legal options.
 */
final class CastStepPolicy {

    private final GameService gameService;
    private final GameQueryService gameQueryService;
    private final AiCastPayment castPayment;
    private final SpellEvaluator spellEvaluator;
    private final TargetPolarityClassifier polarityClassifier;
    private final SizeGatedRemovalPump sizeGatedRemovalPump;

    CastStepPolicy(GameService gameService, GameQueryService gameQueryService, AiCastPayment castPayment,
                   SpellEvaluator spellEvaluator, TargetPolarityClassifier polarityClassifier, SizeGatedRemovalPump sizeGatedRemovalPump) {
        this.gameService = gameService;
        this.gameQueryService = gameQueryService;
        this.castPayment = castPayment;
        this.spellEvaluator = spellEvaluator;
        this.polarityClassifier = polarityClassifier;
        this.sizeGatedRemovalPump = sizeGatedRemovalPump;
    }

    /**
     * Taps {@code player}'s mana sources on the simulated game itself: a land whose land types an effect set by
     * tapping it, any other source by activating its mana ability, so its triggers wait for the action it pays for
     * (CR 603.3).
     */
    static AiManaManager.ManaTapAction tapsIn(GameService gameService, GameData gameData, Player player) {
        return (index, abilityIndex) -> {
            if (abilityIndex == null) {
                gameService.tapPermanent(gameData, senderFor(gameData, player), index, ManaPaymentIntent.unspecified());
            } else {
                gameService.activateAbility(gameData, senderFor(gameData, player), index, abilityIndex, null, null, null, null, null,
                        ManaPaymentIntent.unspecified());
            }
        };
    }

    /**
     * Answers {@code prompt} for {@code player} when this policy has an answer for its step and shape; returns false,
     * answering nothing, otherwise, leaving it to the simulator's generic answers.
     */
    boolean answer(GameData gameData, Player player, CastStepPrompt prompt) {
        InteractionAnswer answer = chooseAnswer(gameData, player, prompt);
        if (answer == null) {
            return false;
        }
        gameService.handleInteractionAnswer(gameData, senderFor(gameData, player), answer);
        return true;
    }

    private InteractionAnswer chooseAnswer(GameData gameData, Player player, CastStepPrompt prompt) {
        UUID playerId = player.getId();
        return switch (prompt.interaction()) {
            case PendingInteraction.ColorChoice choice
                    when choice.context() instanceof ChoiceContext.CastStepChoice step
                    && step.step() == CastStep.PAYMENT ->
                    new InteractionAnswer.ListOptionChosen(castPayment.answerPayment(gameData, playerId, choice,
                            () -> true, tapsIn(gameService, gameData, player)));
            case PendingInteraction.ColorChoice choice when choice.context() instanceof ChoiceContext.CastStepChoice -> {
                List<String> keys = enabledKeys(choice);
                yield keys.isEmpty() ? null : new InteractionAnswer.ListOptionChosen(keys.getFirst());
            }
            case PendingInteraction.XValueChoice choice when choice.castStep() != null -> switch (choice.castStep().step()) {
                case PHYREXIAN -> new InteractionAnswer.NumberChosen(
                        castPayment.phyrexianLifeSymbols(gameData, playerId, choice));
                // The largest X its mana allows: the step bounds X by what its caster could pay (CR 107.3, 601.2b).
                case X -> new InteractionAnswer.NumberChosen(choice.maxValue());
                default -> new InteractionAnswer.NumberChosen(choice.minValue());
            };
            case PendingInteraction.PermanentChoice choice when CastStep.TARGETS.name().equals(prompt.step()) -> {
                List<UUID> ranked = rankTargets(gameData, playerId, prompt.spell(), List.copyOf(choice.validIds()));
                yield ranked.isEmpty() ? null : new InteractionAnswer.PermanentChosen(ranked.getFirst());
            }
            case PendingInteraction.PermanentChoice choice when (choice.context() != null ? choice.context()
                    : gameData.interaction.permanentChoiceContext()) instanceof PermanentChoiceContext.CastCostChoice -> {
                List<UUID> cheapest = cheapestFirst(gameData, playerId, List.copyOf(choice.validIds()));
                yield cheapest.isEmpty() ? null : new InteractionAnswer.PermanentChosen(cheapest.getFirst());
            }
            case PendingInteraction.MultiPermanentChoice choice -> multiPick(gameData, playerId, prompt, choice);
            default -> null;
        };
    }

    private InteractionAnswer multiPick(GameData gameData, UUID playerId, CastStepPrompt prompt,
                                        PendingInteraction.MultiPermanentChoice choice) {
        List<UUID> candidates = allIds(choice);
        return switch (choice.context()) {
            case MultiPermanentChoiceContext.FreeCastTargetGroup group -> new InteractionAnswer.PermanentsChosen(
                    targetSet(rankTargets(gameData, playerId, prompt.spell(), candidates), candidates,
                            group.minTargets(), Math.min(choice.maxCount(), Math.max(1, group.minTargets()))));
            // The fewest creatures the cast needs tapped, which the step names itself (CR 702.51a).
            case MultiPermanentChoiceContext.CastStepConvoke convoke ->
                    new InteractionAnswer.PermanentsChosen(convoke.fewest());
            case MultiPermanentChoiceContext.CastStepCosts costs when !costs.forage() ->
                    new InteractionAnswer.PermanentsChosen(cheapestPayment(gameData, playerId, candidates,
                            costs.minimum(), costs.minimumTotalPower()));
            case null, default -> null;
        };
    }

    /**
     * Up to {@code count} of {@code ranked}, best first, topped up from the rest of {@code candidates} when fewer than
     * the group's {@code minimum} are ranked.
     */
    static List<UUID> targetSet(List<UUID> ranked, List<UUID> candidates, int minimum, int count) {
        List<UUID> chosen = new ArrayList<>(ranked.stream().limit(count).toList());
        for (UUID candidate : candidates) {
            if (chosen.size() >= Math.min(minimum, count)) break;
            if (!chosen.contains(candidate)) chosen.add(candidate);
        }
        return chosen;
    }

    /**
     * The fewest objects that pay a cost, cheapest first: {@code minimum} of them, more only while their total power
     * is short of {@code minimumTotalPower} (teamwork). An optional cost is declined.
     */
    private List<UUID> cheapestPayment(GameData gameData, UUID playerId, List<UUID> candidates, int minimum,
                                       int minimumTotalPower) {
        List<UUID> chosen = new ArrayList<>();
        int power = 0;
        for (UUID id : cheapestFirst(gameData, playerId, candidates)) {
            if (chosen.size() >= minimum && power >= minimumTotalPower) {
                break;
            }
            chosen.add(id);
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                power += gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        return chosen;
    }

    /** {@code ids} ordered cheapest to give up first: tokens and small permanents, low-value cards. */
    List<UUID> cheapestFirst(GameData gameData, UUID playerId, List<UUID> ids) {
        return ids.stream().sorted(Comparator.comparingDouble(id -> costValue(gameData, playerId, id))).toList();
    }

    private double costValue(GameData gameData, UUID playerId, UUID id) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
        if (permanent != null) {
            double value = gameQueryService.getPermanentManaValue(gameData, permanent);
            if (gameQueryService.isCreature(gameData, permanent)) {
                value += gameQueryService.getEffectivePower(gameData, permanent)
                        + gameQueryService.getEffectiveToughness(gameData, permanent);
            }
            return permanent.getCard().isToken() ? value - 0.5 : value;
        }
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (card.getId().equals(id)) {
                return spellEvaluator.estimateSpellValue(gameData, card, playerId);
            }
        }
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, id);
        return graveyardCard == null ? 0 : gameData.manaValueOf(graveyardCard);
    }

    /** The keys of a list question its asker may choose: none greyed out, none naming hidden state. */
    static List<String> enabledKeys(PendingInteraction.ColorChoice choice) {
        return choice.keys().stream()
                .filter(key -> !choice.disabledOptions().contains(key))
                .filter(key -> !ChoiceContext.CastStepChoice.isHiddenKey(key))
                .toList();
    }

    /** Every object and player a multiple pick may choose. */
    static List<UUID> allIds(PendingInteraction.MultiPermanentChoice choice) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (choice.validIds() != null) ids.addAll(choice.validIds());
        if (choice.validPlayerIds() != null) ids.addAll(choice.validPlayerIds());
        if (choice.validCardIds() != null) ids.addAll(choice.validCardIds());
        return List.copyOf(ids);
    }

    /**
     * {@code candidates}, the legal targets the engine offers for {@code spell} cast by {@code playerId}, ordered by
     * the side its effect belongs on. A spell that helps its target ranks its caster's own objects first (the
     * strongest two, then any opponent's creature a size-gated removal could then kill, then the caster, then the
     * rest); any other ranks the opponent's first (their two strongest creatures, the opponent, their other
     * permanents, cards in their graveyard). Objects on the other side are ranked only when no candidate is on the
     * preferred one, so the search is never offered a beneficial spell for the opponent's board while its own is open.
     */
    List<UUID> rankTargets(GameData gameData, UUID playerId, Card spell, List<UUID> candidates) {
        UUID opponentId = opponentOf(gameData, playerId);
        boolean beneficial = helpsItsTarget(gameData, spell, playerId);
        UUID preferred = beneficial ? playerId : opponentId;
        List<UUID> ranked = new ArrayList<>(rankSide(gameData, playerId, spell, candidates, preferred, beneficial));
        if (beneficial && spell != null && opponentId != null) {
            for (Permanent enabled : sizeGatedRemovalPump.findEnabledOpponentCreatures(
                    gameData, spell, playerId, opponentId)) {
                if (candidates.contains(enabled.getId()) && !ranked.contains(enabled.getId())) {
                    ranked.add(Math.min(2, ranked.size()), enabled.getId());
                }
            }
        }
        if (ranked.isEmpty()) {
            UUID other = beneficial ? opponentId : playerId;
            ranked.addAll(rankSide(gameData, playerId, spell, candidates, other, beneficial));
            candidates.stream().filter(id -> !ranked.contains(id)).forEach(ranked::add);
        }
        return ranked;
    }

    /** Whether the target of {@code spell}, cast by {@code playerId}, belongs on their side of the board. */
    boolean prefersOwnSide(GameData gameData, UUID playerId, Card spell) {
        return helpsItsTarget(gameData, spell, playerId);
    }

    private List<UUID> rankSide(GameData gameData, UUID playerId, Card spell, List<UUID> candidates, UUID side,
                                boolean beneficial) {
        if (side == null) {
            return List.of();
        }
        boolean landAura = spell != null && isControllerBeneficialLandAura(spell);
        List<Permanent> creatures = new ArrayList<>();
        List<Permanent> others = new ArrayList<>();
        List<Card> graveyardCards = new ArrayList<>();
        boolean player = false;
        for (UUID id : candidates) {
            if (id.equals(side)) {
                player = true;
                continue;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null) {
                if (side.equals(gameQueryService.findPermanentController(gameData, id))) {
                    (gameQueryService.isCreature(gameData, permanent) && !landAura ? creatures : others)
                            .add(permanent);
                }
                continue;
            }
            for (Card card : gameData.playerGraveyards.getOrDefault(side, List.of())) {
                if (card.getId().equals(id)) {
                    graveyardCards.add(card);
                }
            }
        }
        creatures.sort(Comparator.comparingDouble((Permanent p) -> creatureRank(gameData, p, beneficial, spell))
                .reversed());
        others.sort(Comparator.comparing((Permanent p) -> landAura && p.isTapped())
                .thenComparing(Comparator.comparingInt(
                        (Permanent p) -> gameQueryService.getPermanentManaValue(gameData, p)).reversed()));
        graveyardCards.sort(Comparator.comparingInt((Card card) -> gameData.manaValueOf(card)).reversed());

        List<UUID> ranked = new ArrayList<>();
        creatures.stream().limit(2).map(Permanent::getId).forEach(ranked::add);
        if (player) {
            ranked.add(side);
        }
        creatures.stream().skip(2).map(Permanent::getId).forEach(ranked::add);
        others.stream().map(Permanent::getId).forEach(ranked::add);
        graveyardCards.stream().map(Card::getId).forEach(ranked::add);
        return ranked;
    }

    /**
     * How strongly a creature is wanted as the target: an aura that boosts or grants its creature goes on the
     * toughest, another helpful spell on the biggest, a harmful one on the most powerful.
     */
    private double creatureRank(GameData gameData, Permanent creature, boolean beneficial, Card spell) {
        int power = gameQueryService.getEffectivePower(gameData, creature);
        int toughness = gameQueryService.getEffectiveToughness(gameData, creature);
        if (!beneficial) {
            return power;
        }
        return spell != null && spell.isAura() ? toughness : power + toughness;
    }

    private boolean helpsItsTarget(GameData gameData, Card spell, UUID playerId) {
        if (spell == null) {
            return false;
        }
        if (spell.isAura()) {
            return isControllerBeneficialLandAura(spell) || boostsEnchantedCreature(spell);
        }
        return polarityClassifier.classifyCard(gameData, spell, playerId) == TargetPolarity.BENEFICIAL;
    }

    private static boolean boostsEnchantedCreature(Card aura) {
        for (CardEffect effect : aura.getStaticEffects()) {
            PermanentSubject boosted = StaticBoostReading.boostSubject(effect);
            if (boosted != null && GrantSubjectShapes.namesAttachedCreature(boosted)
                    || effect instanceof KeywordGrantingEffect grant
                    && GrantSubjectShapes.namesAttachedCreature(grant.subject())) {
                return true;
            }
        }
        return false;
    }

    /**
     * True for an aura whose only benefit accrues to the controller of the enchanted land — a mana-ramp land aura
     * like Wild Growth or Fertile Ground (an {@link AddManaOnEnchantedLandTapEffect} in the land-tap slot), or one
     * that grants the enchanted land a mana ability (Grafted Growth). Such auras belong on the caster's own lands.
     */
    private static boolean isControllerBeneficialLandAura(Card card) {
        return card.isAura() && (WatchedAbilities.rawEffects(
                WatchedAbilities.printed(card, Triggers.playerTapsLandForMana(), Zone.BATTLEFIELD)).stream()
                .anyMatch(AddManaOnEnchantedLandTapEffect.class::isInstance)
                || card.getStaticEffects().stream().anyMatch(GrantSubjectShapes::grantsManaAbilityToAttached));
    }

    private static UUID opponentOf(GameData gameData, UUID playerId) {
        for (UUID id : gameData.orderedPlayerIds) {
            if (!id.equals(playerId)) return id;
        }
        return null;
    }
}
