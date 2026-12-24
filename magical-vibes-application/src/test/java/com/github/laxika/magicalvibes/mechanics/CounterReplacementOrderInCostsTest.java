package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.b.BurningCuriosity;
import com.github.laxika.magicalvibes.cards.c.Colossapede;
import com.github.laxika.magicalvibes.cards.d.DevotedDruid;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.e.EvershrikesGift;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.j.JaredCarthalion;
import com.github.laxika.magicalvibes.cards.p.PirImaginativeRascal;
import com.github.laxika.magicalvibes.cards.s.ShelteringAncient;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThelonsChant;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.cards.w.WallOfRoots;
import com.github.laxika.magicalvibes.cards.w.WindingConstrictor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GetPoisonCountersCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The affected player orders the replacements of the counters a cost puts (CR 616.1): before an activation or a cast
 * pays anything (CR 601.2h), and while a payment made as something resolves waits. An "if an effect would put"
 * replacement never applies to them (CR 614.16).
 */
@CardUsed({BurningCuriosity.class, Colossapede.class, DevotedDruid.class, DoublingSeason.class,
        EvershrikesGift.class, HistoryOfBenalia.class, JaredCarthalion.class, PirImaginativeRascal.class,
        ShelteringAncient.class, Swamp.class, ThelonsChant.class, VorinclexMonstrousRaider.class, WallOfRoots.class,
        WindingConstrictor.class})
class CounterReplacementOrderInCostsTest extends BaseCardTest {

    /** Which of "twice that many" (Vorinclex) and "that many plus one" (Pir) is applied first. */
    enum Order {
        DOUBLED_FIRST("Vorinclex"), PLUS_ONE_FIRST("Pir, Imaginative Rascal");

        private final String source;

        Order(String source) {
            this.source = source;
        }

        /** How many counters {@code count} become. */
        int of(int count) {
            return this == DOUBLED_FIRST ? 2 * count + 1 : 2 * (count + 1);
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The loyalty counters of a loyalty cost are ordered before the ability is activated")
    void loyaltyCost(Order order) {
        Permanent jared = addCreatureReady(player1, new JaredCarthalion());
        jared.setCounterCount(CounterType.LOYALTY, 5);
        addReplacements(player1);
        mainPhase();

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(jared.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
        choose(player1, order.source);

        assertThat(jared.getCounterCount(CounterType.LOYALTY)).isEqualTo(5 + order.of(1));
        assertThat(ActivationHistory.loyaltyActivations(gd.wholeTurnHistory(), jared.getId())).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.costCounters).isNull();
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Kavu")).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The counters an activation cost puts on its source are ordered before it is paid")
    void counterOnTheSource(Order order) {
        Permanent druid = addCreatureReady(player1, new DevotedDruid());
        druid.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        druid.tap();
        addReplacements(player1);
        mainPhase();

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(druid.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        choose(player1, order.source);

        assertThat(gd.stack).hasSize(1);
        assertThat(9 - netPlusOne(druid)).isEqualTo(order.of(1));
        harness.passBothPriorities();
        assertThat(druid.isTapped()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("A mana ability's counter cost is ordered before its mana is added")
    void manaAbility(Order order) {
        Permanent wall = addCreatureReady(player1, new WallOfRoots());
        addReplacements(player1);
        mainPhase();

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        choose(player1, order.source);

        assertThat(wall.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(order.of(1));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The blight cost of an ability of a graveyard card is ordered before its mana is paid")
    void graveyardAbility(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player1, new PirImaginativeRascal());
        Permanent blighted = addCreatureReady(player1, new Colossapede());
        blighted.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        harness.setGraveyard(player1, List.of(new EvershrikesGift()));
        mainPhase();
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.handlePermanentChosen(player1, blighted.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(2);
        choose(player1, order.source);

        assertThat(9 - netPlusOne(blighted)).isEqualTo(order.of(2));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        harness.passBothPriorities();
        harness.assertInHand(player1, "Evershrike's Gift");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The blight cost of a spell is ordered before the spell is cast")
    void spellCost(Order order) {
        addReplacements(player1);
        Permanent blighted = addCreatureReady(player1, new Colossapede());
        blighted.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        mainPhase();
        harness.setHand(player1, List.of(new BurningCuriosity()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorceryWithSacrifice(player1, 0, blighted.getId());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Burning Curiosity");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
        choose(player1, order.source);

        assertThat(9 - netPlusOne(blighted)).isEqualTo(order.of(1));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.costCounters).isNull();
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(3);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("A creature blighted to pay as an ability resolves gets the ordered counters before the resolution ends")
    void resolutionCost(Order order) {
        harness.addToBattlefield(player2, new ThelonsChant());
        addReplacements(player1);
        Permanent blighted = addCreatureReady(player1, new Colossapede());
        blighted.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 9);
        harness.setHand(player1, List.of(new Swamp()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, blighted.getId());
        choose(player1, order.source);

        assertThat(9 - netPlusOne(blighted)).isEqualTo(order.of(1));
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The controller of the creature orders the counters another player's cumulative upkeep puts on it")
    void cumulativeUpkeep(Order order) {
        Permanent ancient = harness.addToBattlefieldAndReturn(player1, new ShelteringAncient());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent pir = harness.addToBattlefieldAndReturn(player2, new PirImaginativeRascal());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        choose(player2, order.source);

        assertThat(ancient.getCounterCount(CounterType.AGE)).isEqualTo(2);
        assertThat(pir.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(order.of(2));
        harness.assertOnBattlefield(player1, "Sheltering Ancient");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Order.class)
    @DisplayName("The poison counters a player gets to pay are ordered by that player")
    void poisonCost(Order order) {
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent constrictor = harness.addToBattlefieldAndReturn(player1, new WindingConstrictor());
        harness.setHand(player1, List.of());
        mainPhase();
        gd.stack.add(TestStackDoor.triggered(constrictor.getCard(), player1.getId(), "Test ability",
                List.of(UnlessPaysEffect.unlessYouPay(new GetPoisonCountersCost(1), new DrawCardEffect(1))), null,
                constrictor.getId()));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        choose(player1, order == Order.DOUBLED_FIRST ? order.source : "Winding Constrictor");

        assertThat(gd.playerPoisonCounters.get(player1.getId())).isEqualTo(order.of(1));
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Doubling Season doesn't apply to a loyalty cost, so there is no order to choose")
    void doublingSeasonIgnoresCosts() {
        Permanent jared = addCreatureReady(player1, new JaredCarthalion());
        jared.setCounterCount(CounterType.LOYALTY, 5);
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new PirImaginativeRascal());
        mainPhase();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(jared.getCounterCount(CounterType.LOYALTY)).isEqualTo(7);
    }

    @Test
    @DisplayName("Doubling Season doesn't apply to the lore counter a Saga gets as a main phase begins")
    void doublingSeasonIgnoresTurnBasedActions() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new HistoryOfBenalia());
        saga.setCounterCount(CounterType.LORE, 1);
        harness.addToBattlefield(player1, new DoublingSeason());

        advanceToUpkeep(player1);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(2);
    }

    private void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** The +1/+1 counters left on {@code permanent}: the -1/-1 counters it got have removed as many (CR 704.5q). */
    private static int netPlusOne(Permanent permanent) {
        return permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)
                - permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
    }

    private void addReplacements(Player player) {
        harness.addToBattlefield(player, new VorinclexMonstrousRaider());
        harness.addToBattlefield(player, new PirImaginativeRascal());
    }

    private void choose(Player player, String source) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(source)).findFirst().orElseThrow());
    }
}
