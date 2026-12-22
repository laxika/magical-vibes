package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Solemnity;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnafenzaUnyieldingLineage.class, GrizzlyBears.class, ActOfAggression.class, Solemnity.class})
class AnafenzaUnyieldingLineageTest extends BaseCardTest {

    private static final String COUNTERS = "Put 2 +1/+1 counters on this permanent";
    private static final String SPIRIT = "Create a 2/2 white Spirit creature token";

    @Test
    @DisplayName("Another nontoken creature dying lets Anafenza put two +1/+1 counters on itself")
    void enduresWithCounters() {
        Permanent anafenza = addAnafenzaAndBear();

        killBear();
        harness.passBothPriorities();
        harness.handleListChoice(player1, COUNTERS);

        assertThat(anafenza.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("Another nontoken creature dying lets Anafenza create a 2/2 white Spirit")
    void enduresWithSpirit() {
        addAnafenzaAndBear();

        killBear();
        harness.passBothPriorities();
        harness.handleListChoice(player1, SPIRIT);

        Permanent spirit = findPermanents(player1, "Spirit").getFirst();
        assertThat(spirit.getCard().isToken()).isTrue();
        assertThat(spirit.getCard().getPower()).isEqualTo(2);
        assertThat(spirit.getCard().getToughness()).isEqualTo(2);
        assertThat(spirit.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(spirit.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(spirit.getCard().getSubtypes()).containsExactly(CardSubtype.SPIRIT);
    }

    @Test
    @DisplayName("If Anafenza leaves before endure resolves, a Spirit is created")
    void enduresWithSpiritWhenSourceLeaves() {
        Permanent anafenza = addAnafenzaAndBear();
        killBear();

        anafenza.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        Permanent spirit = findPermanents(player1, "Spirit").getFirst();
        assertThat(spirit.getCard().getPower()).isEqualTo(2);
        assertThat(spirit.getCard().getToughness()).isEqualTo(2);
    }

    @Test
    @DisplayName("A token creature dying does not trigger Anafenza")
    void tokenCreatureDeathDoesNotTrigger() {
        harness.addToBattlefield(player1, new AnafenzaUnyieldingLineage());
        Card token = new Card();
        token.setName("Spirit");
        token.setType(CardType.CREATURE);
        token.setColor(CardColor.WHITE);
        token.setSubtypes(List.of(CardSubtype.SPIRIT));
        token.setPower(2);
        token.setToughness(2);
        token.setToken(true);
        Permanent spirit = harness.addToBattlefieldAndReturn(player1, token);

        spirit.setMarkedDamage(2);
        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Anafenza dying alone does not trigger its own ability")
    void ownDeathDoesNotTrigger() {
        Permanent anafenza = harness.addToBattlefieldAndReturn(player1, new AnafenzaUnyieldingLineage());

        anafenza.setMarkedDamage(2);
        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An opponent's nontoken creature dying does not trigger Anafenza")
    void opponentsCreatureDeathDoesNotTrigger() {
        harness.addToBattlefield(player1, new AnafenzaUnyieldingLineage());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        bear.setMarkedDamage(2);
        harness.runStateBasedActions();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Each simultaneously dying allied nontoken creature triggers endure separately")
    void multipleDeathsTriggerSeparately() {
        Permanent anafenza = addAnafenzaAndBear();
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        findPermanent(player1, "Grizzly Bears").setMarkedDamage(2);
        secondBear.setMarkedDamage(2);

        harness.runStateBasedActions();

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleListChoice(player1, COUNTERS);
        harness.passBothPriorities();
        harness.handleListChoice(player1, SPIRIT);

        assertThat(anafenza.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }

    @Test
    @DisplayName("Anafenza dying simultaneously with two allies creates two Spirits")
    void simultaneousSourceAndAlliesDeathStillEnduresForEachAlly() {
        Permanent anafenza = addAnafenzaAndBear();
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        anafenza.setMarkedDamage(2);
        findPermanent(player1, "Grizzly Bears").setMarkedDamage(2);
        secondBear.setMarkedDamage(2);

        harness.runStateBasedActions();

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Spirit")).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({AnafenzaUnyieldingLineage.class, GrizzlyBears.class, Solemnity.class})
    @DisplayName("If counters can't be put on Anafenza, a Spirit is created without a choice")
    void createsSpiritWhenCountersCannotBePlaced() {
        Permanent anafenza = addAnafenzaAndBear();
        harness.addToBattlefield(player2, new Solemnity());

        killBear();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(anafenza.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }

    @Test
    @CardUsed({AnafenzaUnyieldingLineage.class, GrizzlyBears.class, ActOfAggression.class})
    @DisplayName("A player who gained control of Anafenza before endure resolves makes the choice and creates the Spirit")
    void newControllerEndures() {
        Permanent anafenza = addAnafenzaAndBear();
        killBear();
        assertThat(gd.stack).hasSize(1);
        castActOfAggression(player2, anafenza);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(anafenza);

        harness.passBothPriorities();
        harness.handleListChoice(player2, SPIRIT);

        assertThat(findPermanents(player2, "Spirit")).hasSize(1);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(anafenza.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({AnafenzaUnyieldingLineage.class, GrizzlyBears.class, ActOfAggression.class})
    @DisplayName("An opponent's nontoken creature dying under your control triggers Anafenza")
    void stolenCreatureDeathTriggers() {
        Permanent anafenza = harness.addToBattlefieldAndReturn(player1, new AnafenzaUnyieldingLineage());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castActOfAggression(player1, bear);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bear);

        killBear();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, COUNTERS);

        assertThat(anafenza.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void castActOfAggression(Player caster, Permanent target) {
        harness.setHand(caster, List.of(new ActOfAggression()));
        harness.addMana(caster, ManaColor.RED, 5);
        harness.castAndResolveInstant(caster, 0, target.getId());
    }

    private Permanent addAnafenzaAndBear() {
        Permanent anafenza = harness.addToBattlefieldAndReturn(player1, new AnafenzaUnyieldingLineage());
        harness.addToBattlefield(player1, new GrizzlyBears());
        return anafenza;
    }

    private void killBear() {
        Permanent bear = findPermanent(player1, "Grizzly Bears");
        bear.setMarkedDamage(2);
        harness.runStateBasedActions();
    }
}
