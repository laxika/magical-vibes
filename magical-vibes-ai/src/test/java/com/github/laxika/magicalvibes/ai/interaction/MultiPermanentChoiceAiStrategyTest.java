package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.ai.AiGameActions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AttachCreatedTokensToHostsEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import org.mockito.Mockito;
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
        ActiveStaticEffectStubs.stub(gameQueryService, Mockito.mock(ConditionEvaluationService.class));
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
    @DisplayName("Waterbend's taps: chooses the fewest that pay the cost with the mana in the pool")
    void tapsFewestForWaterbend() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId, List.of(first, second), 2,
                new MultiPermanentChoiceContext.ActivatedAbilityCostPermanents(List.of(first)),
                "Choose what to tap."), context());

        assertChosen(List.of(first));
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
    @DisplayName("A choice paid for with mana chooses the AI's own strongest, no more than its mana pool pays now")
    void choosesNoMoreThanItsPoolPaysFor() throws Exception {
        Permanent first = creature("First", 3);
        Permanent second = creature("Second", 2);
        Permanent opposing = creature("Opposing", 6);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(second, first));
        gameData.playerBattlefields.get(opponentId).add(opposing);
        when(gameQueryService.getEffectivePower(gameData, first)).thenReturn(3);
        when(gameQueryService.getEffectivePower(gameData, second)).thenReturn(2);
        com.github.laxika.magicalvibes.model.ManaPool pool = new com.github.laxika.magicalvibes.model.ManaPool();
        pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
        gameData.playerManaPools.put(aiPlayerId, pool);

        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(), "any number")
                .payingForEach(new com.github.laxika.magicalvibes.model.effect.PayManaCost("{2}"));
        answerChoice(choose, List.of(second, first, opposing), 3, null);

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
    @DisplayName("Asked which of its own permanents to exile and return or to phase out, the AI chooses all of them")
    void choosesAllItsOwnToFlickerOrPhaseOut() throws Exception {
        Permanent first = creature("First", 1);
        Permanent second = creature("Second", 4);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(first, second));
        when(gameQueryService.getEffectivePower(gameData, first)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, second)).thenReturn(4);
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.creaturesYouControl(), "any number");

        answerChoice(choose, List.of(first, second), 2,
                com.github.laxika.magicalvibes.model.effect.FlickerEffect.flickerTarget()
                        .withSubject(Subjects.thisWay(StepKind.CHOOSE)));
        assertChosen(List.of(second.getId(), first.getId()));
        org.mockito.Mockito.clearInvocations(gameActions);

        answerChoice(choose, List.of(first, second), 2, new PhaseOutEffect(Subjects.thisWay(StepKind.CHOOSE)));
        assertChosen(List.of(second.getId(), first.getId()));
    }

    @Test
    @DisplayName("Choosing the one permanent an opponent won't gain control of, the AI keeps its own strongest")
    void keepsItsStrongestFromTheOpponentGainingTheRest() throws Exception {
        Permanent weak = creature("Weak", 1);
        Permanent strong = creature("Strong", 4);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(weak, strong));
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(4);
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.thisWay(StepKind.CHOOSE_APART),
                "a permanent whose control won't change");
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), opponentId,
                "Source", List.of(choose, GainControlOfTargetEffect.of(Subjects.except(
                        Subjects.thisWay(StepKind.CHOOSE_APART), Subjects.thisWay(StepKind.CHOOSE)),
                        Duration.PERMANENT)), (UUID) null, (UUID) null);

        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                List.of(weak.getId(), strong.getId()), 1,
                new MultiPermanentChoiceContext.ChoosePermanents(choose, 0), "Choose."), context());

        assertChosen(List.of(strong.getId()));
    }

    @Test
    @DisplayName("Choosing any number with different names to copy, the AI leaves out a second one of a name")
    void choosesOnlyOneOfEachName() throws Exception {
        Permanent soldier = creature("Soldier", 2);
        Permanent secondSoldier = creature("Soldier", 1);
        Permanent elf = creature("Elf", 1);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(soldier, secondSoldier, elf));
        for (Permanent token : List.of(soldier, secondSoldier, elf)) {
            when(gameQueryService.getEffectivePower(gameData, token)).thenReturn(token == soldier ? 2 : 1);
            when(gameQueryService.namesOf(gameData, token)).thenReturn(List.of(token.getCard().getName()));
        }
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.creaturesYouControl(), "any number")
                .withDifferent(ChoosePermanentsEffect.Different.NAME);

        answerChoice(choose, List.of(soldier, secondSoldier, elf), 3,
                new CreateTokenCopyOfTargetPermanentEffect().withSubject(Subjects.thisWay(StepKind.CHOOSE)));

        assertChosen(List.of(soldier.getId(), elf.getId()));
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
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.source(), Subjects.thisWay(StepKind.CHOOSE)));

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
    @DisplayName("An exact choice to untap takes its own tapped permanents first, then the opponent's weakest")
    void exactUntapPrefersItsOwnTapped() throws Exception {
        Permanent ownUntapped = creature("Own untapped", 6);
        Permanent ownTapped = creature("Own tapped", 1);
        ownTapped.tap();
        Permanent strong = creature("Strong", 5);
        Permanent weak = creature("Weak", 2);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(ownUntapped, ownTapped));
        gameData.playerBattlefields.get(opponentId).addAll(List.of(strong, weak));
        when(gameQueryService.getEffectivePower(gameData, ownUntapped)).thenReturn(6);
        when(gameQueryService.getEffectivePower(gameData, ownTapped)).thenReturn(1);
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(5);
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(2);
        CardEffect untap = new UntapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE));

        answerExactChoice(List.of(ownUntapped, ownTapped, strong, weak), 1, untap);
        assertChosen(List.of(ownTapped.getId()));

        org.mockito.Mockito.clearInvocations(gameActions);
        answerExactChoice(List.of(ownUntapped, ownTapped, strong, weak), 3, untap);
        assertChosen(List.of(ownTapped.getId(), ownUntapped.getId(), weak.getId()));
    }

    @Test
    @DisplayName("Told to tap some of its own permanents, it taps its weakest, even for its own artifact")
    void tapsItsWeakestWhenThatPlayerMustTap() throws Exception {
        Permanent strong = creature("Strong", 5);
        Permanent weak = creature("Weak", 1);
        gameData.playerBattlefields.get(aiPlayerId).addAll(List.of(strong, weak));
        when(gameQueryService.getEffectivePower(gameData, strong)).thenReturn(5);
        when(gameQueryService.getEffectivePower(gameData, weak)).thenReturn(1);

        answerExactChoice(List.of(strong, weak), 1,
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)).tappedBy(Subjects.activePlayer()));

        assertChosen(List.of(weak.getId()));
    }

    private void answerExactChoice(List<Permanent> offered, int count, CardEffect next) throws Exception {
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(count, Subjects.allPermanents(), "permanents");
        gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), aiPlayerId,
                "Source", List.of(choose, next), (UUID) null, (UUID) null);
        strategy.answer(new PendingInteraction.MultiPermanentChoice(aiPlayerId,
                offered.stream().map(Permanent::getId).toList(), count,
                new MultiPermanentChoiceContext.ChoosePermanents(choose, count), "Choose."), context());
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
