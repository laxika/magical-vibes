package com.github.laxika.magicalvibes.service.effect;

import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensForEachOpponentAttackingEffect;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MoonlitMeditation;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CreaturesEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The tokens an instruction created are known to the step after it, whichever creation waited for an answer. */
@CardUsed({DoublingSeason.class, GrizzlyBears.class, HillGiant.class, MoonlitMeditation.class, ParallelLives.class,
        QueenAllenalOfRuadach.class})
class TokenCreationStepsTest extends BaseCardTest {

    private static final CreateTokenEffect ELF =
            CreateTokenEffect.creature("Elf", 1, 1, CardColor.GREEN, CardSubtype.ELF);
    private static final CardEffect GAIN_LIFE_FOR_EACH = new GainLifeEffect(new AmountThisWay(StepKind.CREATE_TOKEN));
    private static final CardEffect COUNTER_ON_EACH =
            new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE);

    @BeforeEach
    void turn() {
        harness.forceActivePlayer(player1);
    }

    private StackEntry resolve(CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new HillGiant(), player1.getId(), "Test ability",
                new ArrayList<>(List.of(effects)));
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    /** Two replacements whose order matters, so each of the player's token creations asks for it. */
    private void askForOrder(Player player) {
        harness.addToBattlefield(player, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player, new ParallelLives());
    }

    private void parallelLivesFirst(Player player) {
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
    }

    /** The players {@code creature} must attack this turn. */
    private List<UUID> mustAttack(Permanent creature) {
        return gd.floatingEffects.stream()
                .filter(floating -> creature.getId().equals(floating.affectedPermanentId())
                        && floating.effect() instanceof MustAttackEffect)
                .map(floating -> ((MustAttackEffect) floating.effect()).requiredAttackTargetId())
                .toList();
    }

    private static void assertCounters(List<Permanent> tokens, int count, int each) {
        assertThat(tokens).hasSize(count).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(each));
    }

    @Test
    @DisplayName("Each player's number of tokens is read before the first player creates any")
    void amountsAreReadBeforeTheFirstToken() {
        resolve(ELF.withAmount(new Sum(new Fixed(1), new CreaturesEnteredBattlefieldThisTurn(CountScope.ANY_PLAYER)))
                .forController(Subjects.eachPlayer()));

        assertThat(findPermanents(player1, "Elf")).hasSize(1);
        assertThat(findPermanents(player2, "Elf")).hasSize(1);
    }

    @Test
    @DisplayName("A creation that waited for its replacements' order hands every token it made to the next step once")
    void waitingCreationGoesOnWithItsTokens() {
        askForOrder(player1);
        StackEntry entry = resolve(ELF, COUNTER_ON_EACH, GAIN_LIFE_FOR_EACH);
        harness.assertLife(player1, 20);

        parallelLivesFirst(player1);

        assertCounters(findPermanents(player1, "Elf"), 2, 1);
        assertCounters(findPermanents(player1, "Soldier"), 1, 1);
        StepOutcome created = entry.getResolutionResults().outcome(StepKind.CREATE_TOKEN);
        assertThat(created.objectIds()).hasSize(3)
                .containsExactlyInAnyOrderElementsOf(entry.getCreatedPermanentIds());
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Two players who both order their replacements are asked in turn order, and the next step sees both players' tokens")
    void bothCreatorsWait() {
        askForOrder(player1);
        askForOrder(player2);
        StackEntry entry = resolve(ELF.forController(Subjects.eachPlayer()), COUNTER_ON_EACH, GAIN_LIFE_FOR_EACH);

        parallelLivesFirst(player1);
        assertThat(findPermanents(player1, "Elf")).isEmpty();
        parallelLivesFirst(player2);

        assertCounters(findPermanents(player1, "Elf"), 2, 1);
        assertCounters(findPermanents(player2, "Elf"), 2, 1);
        assertThat(entry.getResolutionResults().outcome(StepKind.CREATE_TOKEN).objectIds()).hasSize(6);
        harness.assertLife(player1, 26);
    }

    @Test
    @DisplayName("Once both players' creations are done, each puts their own number of counters on their tokens")
    void eachCreatorPutsTheirOwnCountersAfterWaiting() {
        askForOrder(player1);
        askForOrder(player2);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        resolve(ELF.forController(Subjects.eachPlayer()),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        new CardsInHand(CountScope.CONTROLLER)).placedByEachController().evaluatedForEach());

        parallelLivesFirst(player1);
        parallelLivesFirst(player2);

        assertCounters(findPermanents(player1, "Elf"), 2, 1);
        assertCounters(findPermanents(player2, "Elf"), 2, 3);
    }

    @Test
    @DisplayName("Tokens made for each of two opponents must each attack the opponent they were made for")
    void tokensForEachOpponentAttackTheirOwn() {
        Player player3 = harness.addOpponent("Charlie");
        askForOrder(player1);
        resolve(new CreateTokensForEachOpponentAttackingEffect(ELF));

        parallelLivesFirst(player1);
        parallelLivesFirst(player1);

        assertThat(findPermanents(player1, "Elf")).extracting(this::mustAttack)
                .containsExactlyInAnyOrder(List.of(player2.getId()), List.of(player2.getId()), List.of(player3.getId()),
                        List.of(player3.getId()));
    }

    @Test
    @DisplayName("A later creation's tokens are that step's own")
    void laterCreationReplacesTheEarlierOne() {
        StackEntry entry = resolve(ELF.withAmount(3), ELF.withAmount(2), GAIN_LIFE_FOR_EACH);

        harness.assertLife(player1, 22);
        assertThat(entry.getCreatedPermanentIds()).hasSize(5);
    }

    @Test
    @DisplayName("An each-player creation inside a resolution doesn't add to a later creation's tokens")
    void eachPlayerCreationEndsBeforeTheNextCreation() {
        resolve(ELF.withAmount(3).forController(Subjects.eachPlayer()), ELF.withAmount(2), GAIN_LIFE_FOR_EACH);

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Copies created in place of the tokens are the tokens created this way")
    void acceptedCopiesAreTheStepsTokens() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent meditation = harness.addToBattlefieldAndReturn(player1, new MoonlitMeditation());
        meditation.setAttachedTo(bears.getId());

        resolve(ELF.withAmount(2), COUNTER_ON_EACH, GAIN_LIFE_FOR_EACH);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanents(player1, "Elf")).isEmpty();
        assertCounters(findPermanents(player1, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken()).toList(), 2, 1);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Copies created in place of the tokens once their creator ordered the replacements are the tokens created this way too")
    void acceptedCopiesThatWaitAreTheStepsTokens() {
        askForOrder(player1);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent meditation = harness.addToBattlefieldAndReturn(player1, new MoonlitMeditation());
        meditation.setAttachedTo(bears.getId());

        StackEntry entry = resolve(ELF, COUNTER_ON_EACH, GAIN_LIFE_FOR_EACH);
        harness.handleMayAbilityChosen(player1, true);
        parallelLivesFirst(player1);

        assertCounters(findPermanents(player1, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken()).toList(), 2, 1);
        assertThat(entry.getResolutionResults().outcome(StepKind.CREATE_TOKEN).objectIds()).hasSize(3);
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("A game copied at the order prompt and the original each create the tokens and go on for themselves")
    void copiedAtThePrompt() {
        askForOrder(player1);
        resolve(ELF, COUNTER_ON_EACH, GAIN_LIFE_FOR_EACH);

        GameData copy = gd.simulationCopy();
        parallelLivesFirst(player1);

        assertThat(copy.playerBattlefields.get(player1.getId())).noneMatch(token -> token.getCard().isToken());
        assertThat(copy.getLife(player1.getId())).isEqualTo(20);
        harness.assertLife(player1, 23);

        PendingInteraction.ColorChoice order = copy.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        gs.handleInteractionAnswer(copy, player1, new InteractionAnswer.ListChoiceMade(order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow()));

        assertCounters(copy.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList(), 3, 1);
        assertThat(copy.getLife(player1.getId())).isEqualTo(23);
        harness.assertLife(player1, 23);
    }
}
