package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachAnyNumberOfControlledEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.AttachCreatedTokensToHostsEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MultiPermanentChoiceAiStrategyTest {

    private final MultiPermanentChoiceAiStrategy strategy = new MultiPermanentChoiceAiStrategy();

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AiGameActions gameActions;

    private GameData gameData;
    private UUID aiPlayerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        aiPlayerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", aiPlayerId, "AI");
        gameData.orderedPlayerIds.add(aiPlayerId);
        gameData.orderedPlayerIds.add(opponentId);
        gameData.playerBattlefields.put(aiPlayerId, Collections.synchronizedList(new ArrayList<>()));
        gameData.playerBattlefields.put(opponentId, Collections.synchronizedList(new ArrayList<>()));
    }

    @Test
    @DisplayName("handledType is MultiPermanentChoice")
    void handledType() {
        assertThat(strategy.handledType()).isEqualTo(PendingInteraction.MultiPermanentChoice.class);
    }

    @Test
    @DisplayName("Registered in AiInteractionStrategies")
    void registeredInStrategies() {
        var interaction = multiChoice(aiPlayerId, List.of(UUID.randomUUID()), 1);
        assertThat(AiInteractionStrategies.forInteraction(interaction))
                .isInstanceOf(MultiPermanentChoiceAiStrategy.class);
    }

    @Test
    @DisplayName("Wrong deciding player: does not answer")
    void ignoresWrongPlayer() throws Exception {
        strategy.answer(multiChoice(opponentId, List.of(UUID.randomUUID()), 1), context());

        verify(gameActions, never()).answerInteraction(
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("No valid permanents or players: does not answer")
    void ignoresChoiceWithNoValidTargets() throws Exception {
        strategy.answer(multiChoice(aiPlayerId, List.of(), 2), context());

        verify(gameActions, never()).answerInteraction(
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("Player-only choice: selects valid players up to maxCount")
    void selectsValidPlayersWhenNoPermanentsAreValid() throws Exception {
        strategy.answer(multiChoice(
                aiPlayerId, List.of(), List.of(opponentId, aiPlayerId), 2), context());

        assertChosen(List.of(opponentId, aiPlayerId));
    }

    @Test
    @DisplayName("Prefers opponent's strongest permanents by effective power up to maxCount")
    void prefersOpponentStrongestUpToMaxCount() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent mid = creature("Mid", 3);
        Permanent strong = creature("Strong", 5);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(weak, mid, strong));

        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, mid)).thenReturn(3);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(5);

        strategy.answer(multiChoice(aiPlayerId,
                List.of(weak.getId(), mid.getId(), strong.getId()), 2), context());

        assertChosen(List.of(strong.getId(), mid.getId()));
    }

    @Test
    @DisplayName("A choice of creatures with different powers answers with no two of one power")
    void choosesOnePerDifferentPower() throws Exception {
        Permanent first = creature("First", 3);
        Permanent second = creature("Second", 3);
        Permanent small = creature("Small", 1);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(first, second, small));
        when(gameQueryService.getEffectivePower(gameData, first)).thenReturn(3);
        when(gameQueryService.getEffectivePower(gameData, second)).thenReturn(3);
        when(gameQueryService.getEffectivePower(gameData, small)).thenReturn(1);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(), "any number")
                .withDifferent(ChoosePermanentsEffect.Different.POWER);
        answerChoice(choose, List.of(first, second, small), 3, null);

        assertChosen(List.of(first.getId(), small.getId()));
    }

    @Test
    @DisplayName("A choice paid for with mana chooses no more than the AI's mana pool pays now")
    void choosesNoMoreThanItsPoolPaysFor() throws Exception {
        Permanent first = creature("First", 3);
        Permanent second = creature("Second", 2);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(first, second));
        when(gameQueryService.getEffectivePower(gameData, first)).thenReturn(3);
        com.github.laxika.magicalvibes.model.ManaPool pool = new com.github.laxika.magicalvibes.model.ManaPool();
        pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
        gameData.playerManaPools.put(aiPlayerId, pool);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(), "any number")
                .payingForEach(new com.github.laxika.magicalvibes.model.effect.PayManaCost("{2}"));
        answerChoice(choose, List.of(first, second), 2, null);

        assertChosen(List.of(first.getId()));
    }

    @Test
    @DisplayName("A choice of what a destroy-the-rest leaves keeps the AI's own strongest creature")
    void keepsItsOwnCreatureFromTheWipe() throws Exception {
        Permanent own = creature("Own", 2);
        Permanent opposing = creature("Opposing", 6);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        gameData.playerBattlefields.get(opponentId).add(opposing);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.upTo(1, Subjects.allCreatures(), "up to one");
        answerChoice(choose, List.of(own, opposing), 1, DestroyTargetPermanentEffect.sparing(
                new PermanentIsCreaturePredicate(), Subjects.thisWay(StepKind.CHOOSE)));

        assertChosen(List.of(own.getId()));
    }

    @Test
    @DisplayName("A choice of what a return-the-rest or phase-out-the-rest leaves keeps the AI's own strongest")
    void keepsItsOwnFromAReturnOrPhaseOutOfTheRest() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 4);
        Permanent opposing = creature("Opposing", 6);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(weak, strong));
        gameData.playerBattlefields.get(opponentId).add(opposing);
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(4);
        PermanentSubject rest = Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE));
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.upTo(1, Subjects.allCreatures(), "up to one");

        answerChoice(choose, List.of(weak, strong, opposing), 1, new ReturnToHandEffect(rest));
        assertChosen(List.of(strong.getId()));
        org.mockito.Mockito.clearInvocations(gameActions);

        answerChoice(choose, List.of(weak, strong, opposing), 1, new PhaseOutEffect(rest));
        assertChosen(List.of(strong.getId()));
    }

    @Test
    @DisplayName("A choice of what Equipment is then attached to takes the AI's own strongest creature")
    void attachesToItsOwnStrongest() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 4);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(weak, strong));
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(4);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.upTo(1, Subjects.creaturesYouControl(), "up to one");
        answerChoice(choose, List.of(weak, strong), 1,
                new AttachAnyNumberOfControlledEquipmentToTargetCreatureEffect(Subjects.thisWay(StepKind.CHOOSE)));

        assertChosen(List.of(strong.getId()));
    }

    @Test
    @DisplayName("A choice of an Equipment for each created token takes the AI's own most valuable one")
    void equipsACreatedTokenWithItsMostValuableEquipment() throws Exception {
        Permanent cheap = creature("Cheap Equipment", 0);
        Permanent costly = creature("Costly Equipment", 0);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(cheap, costly));
        when(gameQueryService.getPermanentManaValue(gameData, cheap)).thenReturn(1);
        when(gameQueryService.getPermanentManaValue(gameData, costly)).thenReturn(3);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.upToOneForEachHost(Subjects.createdThisResolution(),
                Subjects.controlledBy(Subjects.you()), "an Equipment you control");
        answerChoice(choose, List.of(cheap, costly), 1,
                AttachSourceEquipmentToTargetCreatureEffect.eachChosenToItsHost());

        assertChosen(List.of(costly.getId()));
    }

    @Test
    @DisplayName("Choosing which creatures get a boon Role, the AI takes its own strongest")
    void givesABoonRoleToItsOwnStrongest() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 4);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(weak, strong));
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(4);
        Permanent role = role(new StaticBoostEffect(1, 1, Set.of(), Subjects.attachedCreature()));

        answerRoleHostChoice(role, List.of(weak, strong));

        assertChosen(List.of(strong.getId()));
    }

    @Test
    @DisplayName("Choosing which creatures get a drawback Role, the AI takes the opponent's strongest")
    void givesADrawbackRoleToTheOpponentsStrongest() throws Exception {
        Permanent own = creature("Own", 2);
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 5);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(weak, strong));
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(5);
        Permanent role = role(new SetBasePowerToughnessEffect(1, 1, Subjects.attachedCreature()));

        answerRoleHostChoice(role, List.of(own, weak, strong));

        assertChosen(List.of(strong.getId()));
    }

    /** The AI's Role token, created by the resolving entry, with {@code effect} on the creature it enchants. */
    private Permanent role(CardEffect effect) {
        Card card = new Card();
        card.setName("Role");
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA, CardSubtype.ROLE));
        card.addStaticEffect(effect);
        Permanent role = new Permanent(card);
        gameData.playerBattlefields.get(aiPlayerId).add(role);
        return role;
    }

    /** The choice of which of {@code hosts} get the one Role {@code role} the resolving entry created. */
    private void answerRoleHostChoice(Permanent role, List<Permanent> hosts) throws Exception {
        List<UUID> hostIds = hosts.stream().map(Permanent::getId).toList();
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, new PermanentSubject.AllOf(
                hostIds.stream().map(Subjects::named).toList()), "the permanent the Aura token becomes attached to");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), aiPlayerId, "Source",
                List.of(choose, new AttachCreatedTokensToHostsEffect(0, hostIds, true)), (UUID) null, (UUID) null);
        entry.getCreatedPermanentIds().add(role.getId());
        gameData.pendingEffectResolutionEntry = entry;
        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId, hostIds, 1,
                new MultiPermanentChoiceContext.ChoosePermanents(choose, 1), "Choose."), context());
    }

    @Test
    @DisplayName("A choice of creatures to tap for a reward taps all of the AI's own")
    void tapsAllItsOwnForAReward() throws Exception {
        Permanent first = creature("First", 1);
        Permanent second = creature("Second", 3);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(first, second));
        when(gameQueryService.getEffectivePower(gameData, first)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, second)).thenReturn(3);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.creaturesYouControl(),
                "any number of untapped creatures you control to tap");
        answerChoice(choose, List.of(first, second), 2,
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)));

        assertChosen(List.of(second.getId(), first.getId()));
    }

    @Test
    @DisplayName("Exiling some of its own permanents and hand cards, the AI gives up its cheapest hand cards first")
    void givesUpItsCheapestHandCardsBeforeItsPermanents() throws Exception {
        Permanent weak = creature("Weak", 1);
        gameData.playerBattlefields.get(aiPlayerId).add(weak);
        org.mockito.Mockito.lenient().when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        Card cheap = new Card();
        cheap.setManaCost("{1}");
        Card costly = new Card();
        costly.setManaCost("{4}");
        gameData.playerHands.put(aiPlayerId, new ArrayList<>(List.of(costly, cheap)));
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 2,
                Subjects.allPermanents(), "permanents you control and/or cards from your hand").andCardsInTheirHand();
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), aiPlayerId,
                "Source", List.of(choose), (UUID) null, (UUID) null);

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId, List.of(weak.getId()), List.of(),
                List.of(costly.getId(), cheap.getId()), 2, new MultiPermanentChoiceContext.ChoosePermanents(choose, 2),
                "Choose."), context());

        assertChosen(List.of(cheap.getId(), costly.getId()));
    }

    private void answerChoice(ChoosePermanentsEffect choose, List<Permanent> offered, int maximum, CardEffect next)
            throws Exception {
        List<CardEffect> steps = next == null ? List.of(choose) : List.of(choose, next);
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), aiPlayerId,
                "Source", steps, (UUID) null, (UUID) null);
        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                offered.stream().map(Permanent::getId).toList(), maximum,
                new MultiPermanentChoiceContext.ChoosePermanents(choose, 0), "Choose."), context());
    }

    @Test
    @DisplayName("A stacked +1/+1 counter distribution picks the AI's own strongest creatures")
    void plusOneCounterDistributionPrefersOwnCreatures() throws Exception {
        Permanent ownWeak = creature("Own Weak", 1);
        Permanent ownStrong = creature("Own Strong", 4);
        Permanent opposing = creature("Opposing", 6);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(ownWeak, ownStrong));
        gameData.playerBattlefields.get(opponentId).add(opposing);

        when(gameQueryService.getEffectivePower(gameData, ownWeak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, ownStrong)).thenReturn(4);

        strategy.answer(stackedDivisionChoice(
                List.of(ownWeak.getId(), ownStrong.getId(), opposing.getId()), 1, CounterType.PLUS_ONE_PLUS_ONE),
                context());

        assertChosen(List.of(ownStrong.getId()));
    }

    @Test
    @DisplayName("A stacked damage division still picks the opponent's strongest creatures")
    void damageDivisionPrefersOpponentCreatures() throws Exception {
        Permanent own = creature("Own", 4);
        Permanent opposing = creature("Opposing", 2);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        gameData.playerBattlefields.get(opponentId).add(opposing);

        strategy.answer(stackedDivisionChoice(List.of(own.getId(), opposing.getId()), 1, null), context());

        assertChosen(List.of(opposing.getId()));
    }

    @Test
    @DisplayName("Respects maxCount of 1 among opponent permanents")
    void respectsMaxCountOne() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 5);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(weak, strong));

        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(5);

        strategy.answer(multiChoice(aiPlayerId, List.of(weak.getId(), strong.getId()), 1), context());

        assertChosen(List.of(strong.getId()));
    }

    @Test
    @DisplayName("Ignores opponent permanents that are not in the valid id list")
    void ignoresInvalidOpponentPermanents() throws Exception {
        Permanent valid = creature("Valid", 2);
        Permanent invalid = creature("Invalid", 9);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(valid, invalid));

        strategy.answer(multiChoice(aiPlayerId, List.of(valid.getId()), 2), context());

        assertChosen(List.of(valid.getId()));
    }

    @Test
    @DisplayName("Falls back to first valid ids when no opponent permanent matches")
    void fallsBackToFirstValidIds() throws Exception {
        Permanent own = creature("Own", 1);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        UUID orphanA = UUID.randomUUID();
        UUID orphanB = UUID.randomUUID();
        UUID orphanC = UUID.randomUUID();

        strategy.answer(multiChoice(aiPlayerId, List.of(orphanA, orphanB, orphanC), 2), context());

        assertChosen(List.of(orphanA, orphanB));
    }

    @Test
    @DisplayName("Falls back includes own permanents when they are the only valid ids")
    void fallsBackToOwnValidPermanents() throws Exception {
        Permanent a = creature("A", 1);
        Permanent b = creature("B", 2);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(a, b));

        strategy.answer(multiChoice(aiPlayerId, List.of(a.getId(), b.getId()), 2), context());

        assertChosen(List.of(a.getId(), b.getId()));
    }

    @Test
    @DisplayName("Exact-count untap choice fills mandatory slots across both battlefields")
    void fillsExactCountUntapChoiceAcrossBothBattlefields() throws Exception {
        Permanent own = creature("Own", 1);
        Permanent opponent = creature("Opponent", 5);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        gameData.playerBattlefields.get(opponentId).add(opponent);

        strategy.answer(untapExactChoice(
                List.of(own.getId(), opponent.getId()), 2), context());

        assertChosen(List.of(opponent.getId(), own.getId()));
    }

    @Test
    @DisplayName("Power-limited keep choice does not exceed the effective power limit")
    void powerLimitedKeepChoiceStaysWithinLimit() throws Exception {
        Permanent strongestLegal = creature("Strongest legal", 4);
        Permanent extra = creature("Extra", 1);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(strongestLegal, extra));

        when(gameQueryService.getEffectivePower(gameData, strongestLegal)).thenReturn(4);
        when(gameQueryService.getEffectivePower(gameData, extra)).thenReturn(1);

        strategy.answer(powerLimitedChoice(
                List.of(strongestLegal.getId(), extra.getId()), 4), context());

        assertChosen(List.of(strongestLegal.getId()));
    }

    @Test
    @DisplayName("Power-limited keep choice may keep no creatures")
    void powerLimitedKeepChoiceCanBeEmpty() throws Exception {
        Permanent tooLarge = creature("Too large", 5);
        gameData.playerBattlefields.get(aiPlayerId).add(tooLarge);

        when(gameQueryService.getEffectivePower(gameData, tooLarge)).thenReturn(5);

        strategy.answer(powerLimitedChoice(List.of(tooLarge.getId()), 4), context());

        assertChosen(List.of());
    }

    @Test
    @DisplayName("Negative effective power expands a power-limited keep choice")
    void negativePowerExpandsPowerLimitedKeepChoice() throws Exception {
        Permanent negative = creature("Negative", -1);
        Permanent fivePower = creature("Five power", 5);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(negative, fivePower));

        when(gameQueryService.getEffectivePower(gameData, negative)).thenReturn(-1);
        when(gameQueryService.getEffectivePower(gameData, fivePower)).thenReturn(5);

        strategy.answer(powerLimitedChoice(
                List.of(negative.getId(), fivePower.getId()), 4), context());

        assertChosen(List.of(negative.getId(), fivePower.getId()));
    }

    @Test
    @DisplayName("A vote over cards only (Custodi Squire) is answered with a card")
    void answersCardOnlyVote() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var interaction = new PendingInteraction.MultiPermanentChoice(
                aiPlayerId, List.of(), List.of(), List.of(first, second), 1,
                new MultiPermanentChoiceContext.ObjectVoteChoice(aiPlayerId, List.of(), List.of(), com.github.laxika.magicalvibes.model.StepOutcome.Vote.CARD,
                        List.of(first, second), false, false, false, "Custodi Squire"),
                "Vote for a card.");

        strategy.answer(interaction, context());

        assertChosen(List.of(first));
    }

    @Test
    @DisplayName("A one-per-graveyard ETB graveyard target group takes the first card of each graveyard")
    void onePerGraveyardIfAbleTakesOneCardFromEachGraveyard() throws Exception {
        UUID aiFirst = UUID.randomUUID();
        UUID aiSecond = UUID.randomUUID();
        UUID opponentFirst = UUID.randomUUID();
        UUID opponentSecond = UUID.randomUUID();
        when(gameQueryService.findGraveyardOwnerById(gameData, aiFirst)).thenReturn(aiPlayerId);
        when(gameQueryService.findGraveyardOwnerById(gameData, aiSecond)).thenReturn(aiPlayerId);
        when(gameQueryService.findGraveyardOwnerById(gameData, opponentFirst)).thenReturn(opponentId);
        when(gameQueryService.findGraveyardOwnerById(gameData, opponentSecond)).thenReturn(opponentId);

        strategy.answer(etbGraveyardGroupChoice(MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE,
                List.of(aiFirst, aiSecond, opponentFirst, opponentSecond)), context());

        assertChosen(List.of(aiFirst, opponentFirst));
    }

    @Test
    @DisplayName("An at-most-one-per-graveyard ETB graveyard target group never takes two cards of one graveyard")
    void atMostOnePerGraveyardKeepsOneCardPerGraveyard() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        when(gameQueryService.findGraveyardOwnerById(gameData, first)).thenReturn(opponentId);
        when(gameQueryService.findGraveyardOwnerById(gameData, second)).thenReturn(opponentId);

        strategy.answer(etbGraveyardGroupChoice(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER,
                List.of(first, second)), context());

        assertChosen(List.of(first));
    }

    @Test
    @DisplayName("An unconstrained ETB graveyard target group may take several cards of one graveyard")
    void unconstrainedGraveyardGroupTakesSeveralCards() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        strategy.answer(etbGraveyardGroupChoice(null, List.of(first, second)), context());

        assertChosen(List.of(first, second));
    }

    @Test
    @DisplayName("A one-target-per-player trigger takes the AI's weakest and the opponent's strongest permanent")
    void onePerPlayerTriggerTakesOnePermanentOfEachPlayer() throws Exception {
        Permanent aiWeak = creature("AI Weak", 1);
        Permanent aiStrong = creature("AI Strong", 4);
        Permanent opponentWeak = creature("Opponent Weak", 2);
        Permanent opponentStrong = creature("Opponent Strong", 5);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(aiStrong, aiWeak));
        gameData.playerBattlefields.get(opponentId).addAll(List.of(opponentWeak, opponentStrong));
        when(gameQueryService.getEffectivePower(gameData, aiWeak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, aiStrong)).thenReturn(4);
        when(gameQueryService.getEffectivePower(gameData, opponentWeak)).thenReturn(2);
        when(gameQueryService.getEffectivePower(gameData, opponentStrong)).thenReturn(5);

        strategy.answer(onePerPlayerTriggerChoice(List.of(
                aiStrong.getId(), aiWeak.getId(), opponentWeak.getId(), opponentStrong.getId())), context());

        assertChosen(List.of(aiWeak.getId(), opponentStrong.getId()));
    }

    @Test
    @DisplayName("A one-target-per-player trigger never takes two permanents of the opponent")
    void onePerPlayerTriggerNeverDoublesUpOnTheOpponent() throws Exception {
        Permanent aiLand = creature("AI Land", 0);
        Permanent opponentFirst = creature("Opponent First", 0);
        Permanent opponentSecond = creature("Opponent Second", 0);
        gameData.playerBattlefields.get(aiPlayerId).add(aiLand);
        gameData.playerBattlefields.get(opponentId).addAll(List.of(opponentFirst, opponentSecond));

        strategy.answer(onePerPlayerTriggerChoice(List.of(
                opponentFirst.getId(), opponentSecond.getId(), aiLand.getId())), context());

        assertChosen(List.of(aiLand.getId(), opponentFirst.getId()));
    }

    @Test
    @DisplayName("A free cast's target group gets at least its least number of targets")
    void freeCastTargetGroupReachesItsMinimum() throws Exception {
        Permanent opposing = creature("Opposing", 2);
        Permanent own = creature("Own", 1);
        gameData.playerBattlefields.get(opponentId).add(opposing);
        gameData.playerBattlefields.get(aiPlayerId).add(own);
        PermanentChoiceContext.FreeCastTargets progress = new PermanentChoiceContext.FreeCastTargets(null, null,
                aiPlayerId, List.of(), 0, false, List.of(), List.of());

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(opposing.getId(), own.getId()), List.of(), 2,
                new MultiPermanentChoiceContext.FreeCastTargetGroup(progress, 2), "Choose 2 targets."), context());

        assertChosen(List.of(opposing.getId(), own.getId()));
    }

    @Test
    @DisplayName("A cast's division among exactly X targets gets X targets, its own creatures filling the rest")
    void castDivisionReachesItsMinimum() throws Exception {
        Permanent opposing = creature("Opposing", 2);
        Permanent own = creature("Own", 1);
        gameData.playerBattlefields.get(opponentId).add(opposing);
        gameData.playerBattlefields.get(aiPlayerId).add(own);

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(opposing.getId(), own.getId()), List.of(), 2,
                new MultiPermanentChoiceContext.CastStepDivision(null, null, List.of(), null, 8, 2, false),
                "Choose 2 targets."), context());

        assertChosen(List.of(opposing.getId(), own.getId()));
    }

    @Test
    @DisplayName("A cast's division of +1/+1 counters picks the AI's own strongest creatures")
    void castCounterDivisionPrefersOwnCreatures() throws Exception {
        Permanent ownWeak = creature("Own Weak", 1);
        Permanent ownStrong = creature("Own Strong", 4);
        Permanent opposing = creature("Opposing", 6);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(ownWeak, ownStrong));
        gameData.playerBattlefields.get(opponentId).add(opposing);
        when(gameQueryService.getEffectivePower(gameData, ownWeak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, ownStrong)).thenReturn(4);

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(ownWeak.getId(), ownStrong.getId(), opposing.getId()), List.of(), 1,
                new MultiPermanentChoiceContext.CastStepDivision(null, null, List.of(),
                        CounterType.PLUS_ONE_PLUS_ONE, 3, 1, false),
                "Choose up to 1 targets."), context());

        assertChosen(List.of(ownStrong.getId()));
    }

    @Test
    @DisplayName("A cast's additional cost takes no more permanents than it must, those of least mana value first")
    void castCostTakesTheLeastValuablePermanents() throws Exception {
        Permanent cheap = creature("Cheap", 1);
        Permanent dear = creatureCosting("Dear", "{4}");
        Permanent middling = creatureCosting("Middling", "{2}");
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(dear, middling, cheap));
        for (Permanent permanent : List.of(dear, middling, cheap)) {
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
        }

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(dear.getId(), middling.getId(), cheap.getId()), 3,
                new MultiPermanentChoiceContext.CastStepCosts(null,
                        com.github.laxika.magicalvibes.model.CostKey.additional(0), 2),
                "Choose permanents to sacrifice."), context());

        assertChosen(List.of(cheap.getId(), middling.getId()));
    }

    @Test
    @DisplayName("A forage offered both ways exiles the three graveyard cards of least mana value, keeping the Food")
    void forageExilesTheCheapestGraveyardCards() throws Exception {
        Permanent food = creature("Food", 0);
        Card dear = new Card();
        dear.setManaCost("{5}");
        Card cheap = new Card();
        cheap.setManaCost("");
        Card middling = new Card();
        middling.setManaCost("{2}");
        Card small = new Card();
        small.setManaCost("{1}");
        gameData.playerGraveyards.put(aiPlayerId, new java.util.ArrayList<>(List.of(dear, cheap, middling, small)));

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId, List.of(food.getId()), List.of(),
                List.of(dear.getId(), cheap.getId(), middling.getId(), small.getId()), 3,
                new MultiPermanentChoiceContext.CastStepCosts(null,
                        com.github.laxika.magicalvibes.model.CostKey.additional(0), 1, true),
                "Choose a Food to sacrifice, or three cards to exile."), context());

        assertChosen(List.of(cheap.getId(), small.getId(), middling.getId()));
    }

    @Test
    @DisplayName("Teamwork that must be paid taps the most powerful creatures until they reach its power")
    void teamworkTapsCreaturesReachingItsPower() throws Exception {
        Permanent small = creature("Small", 1);
        Permanent big = creature("Big", 3);
        Permanent middling = creature("Middling", 2);
        for (Permanent permanent : List.of(small, big, middling)) {
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
            when(gameQueryService.getEffectivePower(gameData, permanent)).thenReturn(permanent.getCard().getPower());
        }

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(small.getId(), big.getId(), middling.getId()), 3,
                new MultiPermanentChoiceContext.CastStepCosts(null,
                        com.github.laxika.magicalvibes.model.CostKey.additional(0), 1, false, 4, false),
                "Choose creatures to tap for teamwork."), context());

        assertChosen(List.of(big.getId(), middling.getId()));
    }

    @Test
    @DisplayName("A cost that must take an object with no permanent offered takes an offered card")
    void costTakesACardWhenNoPermanentIsOffered() throws Exception {
        UUID exiledCardId = UUID.randomUUID();

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId, List.of(), List.of(),
                List.of(exiledCardId), 1,
                new MultiPermanentChoiceContext.CastStepCosts(null,
                        com.github.laxika.magicalvibes.model.CostKey.additional(0), 1, false, 0, true),
                "Choose a card in exile."), context());

        assertChosen(List.of(exiledCardId));
    }

    private void assertChosen(List<UUID> expectedIds) throws Exception {
        ArgumentCaptor<InteractionAnswer> captor = ArgumentCaptor.forClass(InteractionAnswer.class);
        verify(gameActions).answerInteraction(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(InteractionAnswer.PermanentsChosen.class);
        assertThat(((InteractionAnswer.PermanentsChosen) captor.getValue()).permanentIds())
                .containsExactlyElementsOf(expectedIds);
    }

    private AiInteractionContext context() {
        return new AiInteractionContext(
                gameData, gameData.id, aiPlayerId, gameQueryService, gameActions);
    }

    private static PendingInteraction.MultiPermanentChoice multiChoice(
            UUID playerId, List<UUID> validIds, int maxCount) {
        return multiChoice(playerId, validIds, List.of(), maxCount);
    }

    private static PendingInteraction.MultiPermanentChoice multiChoice(
            UUID playerId, List<UUID> validIds, List<UUID> validPlayerIds, int maxCount) {
        return new PendingInteraction.MultiPermanentChoice(
                playerId, validIds, validPlayerIds, maxCount,
                new MultiPermanentChoiceContext.TargetsAfterOpponentModeChoice(UUID.randomUUID(), UUID.randomUUID(), null),
                "Choose permanents.");
    }

    private PendingInteraction.MultiPermanentChoice stackedDivisionChoice(
            List<UUID> validIds, int maxCount, CounterType counterType) {
        return new PendingInteraction.MultiPermanentChoice(
                aiPlayerId, validIds, List.of(), maxCount,
                new MultiPermanentChoiceContext.StackedDividedDamageTargets(
                        UUID.randomUUID(), new Card(), aiPlayerId, 3, false, counterType, false),
                "Choose targets.");
    }

    private PendingInteraction.MultiPermanentChoice untapExactChoice(List<UUID> validIds, int requiredCount) {
        return new PendingInteraction.MultiPermanentChoice(
                aiPlayerId, validIds, List.of(), requiredCount,
                new MultiPermanentChoiceContext.UntapPermanentsForAmount(
                        "Exact-count source", requiredCount),
                "Choose permanents to untap.");
    }

    /** Slaughter the Strong's keep: any number of creatures with limited total power, the others sacrificed. */
    private PendingInteraction.MultiPermanentChoice powerLimitedChoice(List<UUID> validIds, int maxPower) {
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.eachChoosesAnyNumber(Subjects.eachPlayer(),
                Subjects.allCreatures(), "any number of creatures").withTotalPowerAtMost(maxPower);
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), opponentId,
                "Source", List.of(choose, new SacrificeSelfEffect(
                        Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)),
                        Subjects.eachPlayer())), (UUID) null, (UUID) null);
        return new PendingInteraction.MultiPermanentChoice(aiPlayerId, validIds, validIds.size(),
                new MultiPermanentChoiceContext.ChoosePermanents(choose, 0), "Choose creatures to keep.");
    }

    private PendingInteraction.MultiPermanentChoice etbGraveyardGroupChoice(MultiTargetConstraint constraint,
            List<UUID> cardIds) {
        Card source = new Card();
        source.setName("Graveyard-targeting source");
        source.setMultiTargetConstraint(constraint);
        var pending = new PermanentChoiceContext.ETBTokenMultiTargetTrigger(source, aiPlayerId, List.of(),
                UUID.randomUUID(), List.of(), 0, 0, List.of(), 0, List.of(), false, null, null);
        return new PendingInteraction.MultiPermanentChoice(
                aiPlayerId, List.of(), List.of(), cardIds, cardIds.size(),
                new MultiPermanentChoiceContext.EtbGraveyardCardTargetGroup(pending),
                "Choose target cards.");
    }

    private PendingInteraction.MultiPermanentChoice onePerPlayerTriggerChoice(List<UUID> validIds) {
        Card source = new Card();
        source.setName("One-per-player source");
        source.setMultiTargetConstraint(MultiTargetConstraint.ONE_PER_PLAYER);
        var pending = new PermanentChoiceContext.AttackTriggerTarget(source, aiPlayerId, List.of(),
                UUID.randomUUID(), aiPlayerId, null, null, null, 0, null, -1);
        return new PendingInteraction.MultiPermanentChoice(
                aiPlayerId, validIds, List.of(), gameData.orderedPlayerIds.size(),
                new MultiPermanentChoiceContext.AttackTriggerTargets(pending, gameData.orderedPlayerIds.size()),
                "Choose target permanents.");
    }

    private static Permanent creatureCosting(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setPower(1);
        card.setToughness(1);
        return new Permanent(card);
    }

    private static Permanent creature(String name, int power) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setPower(power);
        card.setToughness(Math.max(1, power));
        return new Permanent(card);
    }
}
