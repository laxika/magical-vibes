package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.ForceOfVigor;
import com.github.laxika.magicalvibes.cards.l.LavaDart;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AriaOfFlame.class, Shock.class, GrizzlyBears.class, LilianaVess.class, Opt.class,
        Firebolt.class, ForceOfVigor.class, LavaDart.class, Counterspell.class, Mountain.class})
class AriaOfFlameTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield gives each opponent 10 life")
    void enteringGivesOpponentLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 5);
        harness.setHand(player1, List.of(new AriaOfFlame()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castEnchantment(player1, 0);

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(15);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Instant and sorcery spells add verse counters and deal increasing damage")
    void spellsAddCountersAndDealIncreasingDamage() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(aria.getCounterCount(CounterType.VERSE)).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(13);
    }

    @Test
    @DisplayName("Casting a creature does not trigger Aria of Flame")
    void creatureDoesNotTrigger() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setLife(player2, 20);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(aria.getCounterCount(CounterType.VERSE)).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Aria of Flame can target a player or planeswalker, but not a creature")
    void targetsPlayerOrPlaneswalker() {
        harness.addToBattlefield(player1, new AriaOfFlame());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new LilianaVess());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0);

        PendingInteraction.PermanentChoice choice = gd.interaction.activeInteraction(
                PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(player1.getId(), player2.getId(), planeswalker.getId())
                .doesNotContain(creature.getId());

        harness.handlePermanentChosen(player1, planeswalker.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("The triggered ability resolves even if the spell that triggered it is countered")
    void triggerResolvesWhenSpellIsCountered() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        harness.setLife(player2, 20);
        LavaDart lavaDart = new LavaDart();
        harness.setHand(player1, List.of(lavaDart));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.castAndResolveInstant(player2, 0, lavaDart.getId());
        harness.assertInGraveyard(player1, "Lava Dart");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(aria.getCounterCount(CounterType.VERSE)).isEqualTo(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Casting an instant from the graveyard with flashback triggers Aria of Flame")
    void flashbackSpellTriggers() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.setLife(player2, 20);
        harness.setGraveyard(player1, List.of(new LavaDart()));

        harness.castFlashbackWithSacrifice(player1, 0, player2.getId(), mountain.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(aria.getCounterCount(CounterType.VERSE)).isEqualTo(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("A sorcery triggers Aria of Flame, which resolves first and can target its controller")
    void sorceryTriggersBeforeResolvingAndCanTargetController() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Firebolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        assertThat(aria.getCounterCount(CounterType.VERSE)).isZero();
        harness.passBothPriorities();

        assertThat(aria.getCounterCount(CounterType.VERSE)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);

        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An instant cast by an opponent does not trigger Aria of Flame")
    void opponentsSpellDoesNotTrigger() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        harness.setLife(player1, 20);
        harness.setHand(player2, List.of(new LavaDart()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(aria.getCounterCount(CounterType.VERSE)).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("No verse counter is added if the ability's target has become illegal")
    void illegalTargetPreventsCounterBeingAdded() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new LilianaVess());
        planeswalker.setCounterCount(CounterType.LOYALTY, 1);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new LavaDart()));
        harness.setHand(player2, List.of(new LavaDart()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, planeswalker.getId());
        harness.castAndResolveInstant(player2, 0, planeswalker.getId());
        harness.assertNotOnBattlefield(player2, "Liliana Vess");
        harness.passBothPriorities();

        assertThat(aria.getCounterCount(CounterType.VERSE)).isZero();
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("If Aria of Flame has left the battlefield, damage uses the verse counters it last had")
    void removedSourceDealsDamageUsingLastKnownCounters() {
        Permanent aria = harness.addToBattlefieldAndReturn(player1, new AriaOfFlame());
        aria.setCounterCount(CounterType.VERSE, 3);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new LavaDart()));
        harness.setHand(player2, List.of(new ForceOfVigor()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.castAndResolveInstant(player2, 0, List.of(aria.getId()));
        harness.assertNotOnBattlefield(player1, "Aria of Flame");
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(aria.getCounterCount(CounterType.VERSE)).isEqualTo(3);
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
    }
}
