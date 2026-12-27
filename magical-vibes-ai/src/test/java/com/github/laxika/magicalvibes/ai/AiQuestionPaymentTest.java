package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.f.FadeAway;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.IntrepidAdversary;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.ManaLeak;
import com.github.laxika.magicalvibes.cards.m.Mudslide;
import com.github.laxika.magicalvibes.cards.p.PentadPrism;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RogueSkycaptain;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Snowfall;
import com.github.laxika.magicalvibes.cards.t.TreasonousOgre;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("An AI asked to pay mana as something resolves pays what it says yes to")
class AiQuestionPaymentTest {

    private GameTestHarness harness;
    private Player opponent;
    private Player aiPlayer;
    private GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        opponent = harness.getPlayer1();
        aiPlayer = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(opponent, List.of());
        harness.setHand(aiPlayer, List.of());
    }

    private AiDecisionEngine ai(String difficulty) {
        harness.getSessionManager().registerPlayer(new FakeConnection("ai-payment-test"), aiPlayer.getId(),
                aiPlayer.getUsername());
        return switch (difficulty) {
            case "easy" -> new EasyAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            case "hard" -> new HardAiDecisionEngine(gd.id, aiPlayer, harness.getGameRegistry(),
                    harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                    harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                    harness.getCastingCostService(), harness.getCastingPermissionService(),
                    harness.getTargetValidationService(), harness.getTargetLegalityService());
            default -> throw new IllegalArgumentException(difficulty);
        };
    }

    private Permanent put(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(aiPlayer, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private void mainPhaseOf(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** Has the AI answer everything it is asked, failing when the engine refuses an answer. */
    private void answerAll(String difficulty) {
        gd.status = GameStatus.RUNNING;
        AiDecisionEngine ai = ai(difficulty);
        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            for (int answers = 0; answers < 20 && gd.interaction.activeInteraction() != null; answers++) {
                ai.handleEvent(AiDecisionKind.INTERACTION);
            }
            assertThat(watcher.drainFailures()).isEmpty();
        } finally {
            watcher.uninstall();
        }
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void advanceToUpkeepOfTheAi() {
        harness.forceActivePlayer(aiPlayer);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(aiPlayer, TurnStep.UPKEEP);
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({IntrepidAdversary.class, Plains.class})
    @DisplayName("A cost it may pay any number of times is paid as often as its lands pay for it")
    void paysAnyNumberOfTimes(String difficulty) {
        for (int i = 0; i < 5; i++) {
            put(new Plains());
        }
        mainPhaseOf(aiPlayer);
        harness.castFromHand(aiPlayer, new IntrepidAdversary(), "{1}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();

        answerAll(difficulty);
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).stream()
                .mapToInt(permanent -> permanent.getCounterCount(CounterType.VALOR)).sum()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
        assertThat(gd.playerBattlefields.get(aiPlayer.getId()).stream().filter(Permanent::isTapped)).hasSize(4);
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({Mudslide.class, Forest.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("It pays to untap its strongest creatures, as many as its lands pay for")
    void paysForTheCreaturesItUntaps(String difficulty) {
        harness.addToBattlefield(opponent, new Mudslide());
        Permanent bears = put(new GrizzlyBears());
        bears.tap();
        Permanent giant = put(new HillGiant());
        giant.tap();
        for (int i = 0; i < 3; i++) {
            put(new Forest());
        }
        advanceToUpkeepOfTheAi();
        harness.passBothPriorities();

        answerAll(difficulty);

        assertThat(giant.isTapped()).isFalse();
        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({FadeAway.class, Forest.class, GrizzlyBears.class, SerraAngel.class})
    @DisplayName("It pays for each of its creatures that a spell makes it pay for")
    void paysForEachOfItsCreatures(String difficulty) {
        Permanent angel = put(new SerraAngel());
        Permanent bears = put(new GrizzlyBears());
        put(new Forest());
        put(new Forest());
        mainPhaseOf(opponent);
        harness.castFromHand(opponent, new FadeAway(), "{2}{U}");
        harness.passBothPriorities();

        answerAll(difficulty);

        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).hasSize(4).contains(angel, bears);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({ManaLeak.class, SerraAngel.class, PentadPrism.class, TreasonousOgre.class, Forest.class})
    @DisplayName("Its spell is worth counters and life to keep from being countered")
    void paysWithCountersAndLifeForItsSpell(String difficulty) {
        Permanent prism = put(new PentadPrism());
        prism.setCounterCount(CounterType.CHARGE, 1);
        put(new Forest());
        put(new TreasonousOgre());
        mainPhaseOf(aiPlayer);
        Card angel = new SerraAngel();
        harness.castFromHand(aiPlayer, angel, "{3}{W}{W}");
        harness.passPriority(aiPlayer);
        harness.setHand(opponent, List.of(new ManaLeak()));
        harness.addMana(opponent, ManaColor.BLUE, 2);
        harness.castInstant(opponent, 0, angel.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();

        answerAll(difficulty);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == angel);
        assertThat(prism.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(17);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({ManaLeak.class, GrizzlyBears.class, Forest.class})
    @DisplayName("It taps nothing for its spell when it can't pay in full")
    void tapsNothingWhenItCannotPay(String difficulty) {
        Permanent forest = put(new Forest());
        mainPhaseOf(aiPlayer);
        Card bears = new GrizzlyBears();
        harness.castFromHand(aiPlayer, bears, "{1}{G}");
        harness.passPriority(aiPlayer);
        harness.setHand(opponent, List.of(new ManaLeak()));
        harness.addMana(opponent, ManaColor.BLUE, 2);
        harness.castInstant(opponent, 0, bears.getId());
        harness.passBothPriorities();

        answerAll(difficulty);

        harness.assertInGraveyard(aiPlayer, "Grizzly Bears");
        assertThat(forest.isTapped()).isFalse();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({Snowfall.class, Island.class})
    @DisplayName("A question a land asks as it is tapped is answered before the payment goes on")
    void answersTheQuestionOfAManaSourceFirst(String difficulty) {
        Permanent snowfall = put(new Snowfall());
        snowfall.setCounterCount(CounterType.AGE, 1);
        Permanent first = put(new Island());
        Permanent second = put(new Island());
        advanceToUpkeepOfTheAi();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();

        answerAll(difficulty);

        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(snowfall);
        assertThat(List.of(first, second)).anyMatch(Permanent::isTapped);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).get(ManaColor.BLUE)).isZero();
    }

    @ParameterizedTest(name = "{0} AI")
    @ValueSource(strings = {"easy", "hard"})
    @CardUsed({RogueSkycaptain.class, TreasonousOgre.class, Forest.class})
    @DisplayName("A permanent it loses unless it pays is worth some life")
    void paysLifeToKeepAPermanent(String difficulty) {
        Permanent skycaptain = put(new RogueSkycaptain());
        put(new TreasonousOgre());
        put(new Forest());
        advanceToUpkeepOfTheAi();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();

        answerAll(difficulty);

        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(skycaptain);
        assertThat(gd.getLife(aiPlayer.getId())).isEqualTo(17);
        assertThat(gd.playerManaPools.get(aiPlayer.getId()).getTotal()).isZero();
    }
}
