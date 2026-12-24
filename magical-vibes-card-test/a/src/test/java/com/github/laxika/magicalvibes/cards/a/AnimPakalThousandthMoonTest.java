package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GoblinTombRaider;
import com.github.laxika.magicalvibes.cards.m.MarketGnome;
import com.github.laxika.magicalvibes.cards.q.QuintoriusKand;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnimPakalThousandthMoon.class, GoblinTombRaider.class, MarketGnome.class, QuintoriusKand.class})
class AnimPakalThousandthMoonTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking with a non-Gnome creature puts a counter on Anim Pakal and creates a tapped and attacking Gnome")
    void attacksWithNonGnomeCreaturePutsCounterAndCreatesGnome() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player1, creature("Soldier", CardSubtype.SOLDIER));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();

            assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(gnomeTokens()).hasSize(1);
            Permanent token = gnomeTokens().getFirst();
            assertThat(token.isTapped()).isTrue();
            assertThat(token.isAttacking()).isTrue();
            assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), token.getId())).isFalse();
            assertThat(token.getCard().getPower()).isEqualTo(1);
            assertThat(token.getCard().getToughness()).isEqualTo(1);
            assertThat(token.getCard().getAdditionalTypes()).contains(CardType.ARTIFACT);
        });
    }

    @Test
    @DisplayName("The number of Gnomes includes the counter just put on Anim Pakal")
    void createsTokensEqualToCountersAfterAddingTheCounter() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        anim.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        addCreatureReady(player1, creature("Soldier", CardSubtype.SOLDIER));

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gnomeTokens()).hasSize(3);
    }

    @Test
    @DisplayName("Attacking with several non-Gnome creatures triggers only once")
    void triggersOnceForMultipleNonGnomeAttackers() {
        addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player1, creature("Soldier", CardSubtype.SOLDIER));
        addCreatureReady(player1, creature("Knight", CardSubtype.KNIGHT));

        declareAttackers(List.of(1, 2));
        resolveAllTriggers();

        assertThat(gnomeTokens()).hasSize(1);
    }

    @Test
    @DisplayName("Attacking with only Gnomes doesn't trigger")
    void doesNotTriggerForOnlyGnomeAttackers() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player1, creature("Gnome", CardSubtype.GNOME));

        declareAttackers(List.of(1));

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attacking with a Gnome and a non-Gnome creature triggers once")
    void mixedGnomeAndNonGnomeAttackersTriggerOnlyOnce() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player1, new MarketGnome());
        addCreatureReady(player1, new GoblinTombRaider());

        declareAttackers(List.of(1, 2));
        resolveAllTriggers();

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gnomeTokens()).hasSize(1);
    }

    @Test
    @DisplayName("The ability still resolves after the only non-Gnome attacker dies")
    void triggerStillResolvesAfterOnlyNonGnomeAttackerDies() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        Permanent attacker = addCreatureReady(player1, new GoblinTombRaider());

        declareAttackers(List.of(1));
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, attacker);
        resolveAllTriggers();

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gnomeTokens()).hasSize(1);
    }

    @Test
    @DisplayName("If Anim Pakal has left the battlefield, the Gnomes are counted from its last known counters")
    void createsTokensUsingLastKnownCountersWhenAnimDiesBeforeResolution() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        anim.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        addCreatureReady(player1, new GoblinTombRaider());

        declareAttackers(List.of(1));
        anim.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, anim);
        resolveAllTriggers();

        assertThat(gnomeTokens()).hasSize(3);
    }

    @Test
    @DisplayName("No Gnomes are created if Anim Pakal left the battlefield without +1/+1 counters")
    void createsNoTokensWhenAnimDiedWithoutCounters() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player1, new GoblinTombRaider());

        declareAttackers(List.of(1));
        assertThat(gd.stack).hasSize(1);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, anim);
        resolveAllTriggers();

        assertThat(gnomeTokens()).isEmpty();
    }

    @Test
    @DisplayName("Each Gnome can attack a different player or planeswalker than the declared attacker")
    void gnomesCanAttackDifferentDefenders() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        anim.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addCreatureReady(player1, new GoblinTombRaider());
        addCreatureReady(player2, new MarketGnome());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new QuintoriusKand());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
            harness.handlePermanentChosen(player1, planeswalker.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gnomeTokens()).hasSize(2)
                    .allMatch(Permanent::isTapped)
                    .allMatch(Permanent::isAttacking);
            assertThat(gnomeTokens()).extracting(Permanent::getAttackTarget)
                    .containsExactlyInAnyOrder(planeswalker.getId(), player2.getId());
            assertThat(gd.stack).isEmpty();
        });
    }

    @Test
    @DisplayName("Anim Pakal attacking alone triggers its own ability")
    void animCanBeTheOnlyDeclaredAttacker() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gnomeTokens()).hasSize(1);
    }

    @Test
    @DisplayName("An opponent attacking with a non-Gnome creature doesn't trigger")
    void doesNotTriggerForOpponentsNonGnomeAttackers() {
        Permanent anim = addCreatureReady(player1, new AnimPakalThousandthMoon());
        addCreatureReady(player2, new GoblinTombRaider());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(anim.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gnomeTokens()).isEmpty();
    }

    private List<Permanent> gnomeTokens() {
        return findPermanents(player1, "Gnome").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }

    private Card creature(String name, CardSubtype subtype) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setSubtypes(List.of(subtype));
        card.setPower(2);
        card.setToughness(2);
        return card;
    }
}
