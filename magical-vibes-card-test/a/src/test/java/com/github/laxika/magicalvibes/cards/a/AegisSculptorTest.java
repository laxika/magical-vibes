package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({AegisSculptor.class, AttunedHunter.class, GrizzlyBears.class, LightningBolt.class, Shock.class})
class AegisSculptorTest extends BaseCardTest {

    @Test
    @DisplayName("Accepting exiles two graveyard cards and puts a +1/+1 counter on Aegis Sculptor")
    void acceptingExilesTwoCardsAndPutsCounterOnSelf() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card first = new GrizzlyBears();
        Card second = new LightningBolt();
        Card third = new Shock();
        harness.setGraveyard(player1, List.of(first, second, third));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.exileRemainingCount()).isEqualTo(2);

        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(third);
    }

    @Test
    @DisplayName("Declining the upkeep choice leaves the graveyard and creature unchanged")
    void decliningChoiceDoesNothing() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card first = new GrizzlyBears();
        Card second = new LightningBolt();
        harness.setGraveyard(player1, List.of(first, second));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The trigger resolves without a choice when fewer than two cards remain")
    void fewerThanTwoGraveyardCardsCannotPayTheChoice() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card card = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(card));

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The two chosen cards leave the graveyard together, so Attuned Hunter triggers only once")
    @CardUsed({AegisSculptor.class, AttunedHunter.class})
    void chosenCardsLeaveGraveyardAsOneEvent() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Permanent hunter = addCreatureReady(player1, new AttunedHunter());
        harness.setGraveyard(player1, List.of(new AegisSculptor(), new AegisSculptor(), new AegisSculptor()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two cards can still be exiled after Aegis Sculptor dies in response to the trigger")
    @CardUsed({AegisSculptor.class, LightningBolt.class})
    void canExileCardsAfterSculptorDiesInResponse() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setGraveyard(player1, List.of());
        advanceToUpkeep(player1);

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, sculptor.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player1, "Lightning Bolt");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ward counters the spell when the opponent declines to pay despite having the mana")
    @CardUsed({AegisSculptor.class, LightningBolt.class})
    void decliningWardPaymentCountersSpell() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, sculptor.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertOnBattlefield(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player2, "Lightning Bolt");
        assertThat(gd.stack).isEmpty();
        assertThat(sculptor.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("With exactly two graveyard cards, accepting exiles both without a further choice")
    void exactlyTwoCardsAreExiledWithoutFurtherSelection() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card first = new AegisSculptor();
        Card second = new AegisSculptor();
        harness.setGraveyard(player1, List.of(first, second));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability triggers with an empty graveyard and can exile cards put there before it resolves")
    void cardsAddedBeforeResolutionCanPayEvenWhenGraveyardWasEmptyAtTriggerTime() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setGraveyard(player1, List.of());
        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);

        Card first = new AegisSculptor();
        Card second = new AegisSculptor();
        harness.setGraveyard(player1, List.of(first, second));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("No cards are exiled and no counter is put if the graveyard drops below two cards before resolution")
    void cardsRemovedBeforeResolutionPreventPaymentAndCounter() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card first = new AegisSculptor();
        harness.setGraveyard(player1, List.of(first, new AegisSculptor()));
        advanceToUpkeep(player1);

        harness.setGraveyard(player1, List.of(first));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The upkeep ability does not trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        Card first = new AegisSculptor();
        Card second = new AegisSculptor();
        harness.setGraveyard(player1, List.of(first, second));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(sculptor.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when they cannot pay {2}")
    void wardCountersOpponentsSpellWhenTheyCannotPay() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, sculptor.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player2, "Lightning Bolt");
        assertThat(gd.stack).isEmpty();
        assertThat(sculptor.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Paying {2} for ward lets the opponent's spell resolve")
    void payingWardAllowsOpponentsSpellToResolve() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, sculptor.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player2, "Lightning Bolt");
    }

    @Test
    @DisplayName("Ward does not trigger for a spell its controller casts")
    void wardDoesNotTriggerForControllersOwnSpell() {
        Permanent sculptor = addCreatureReady(player1, new AegisSculptor());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, sculptor.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aegis Sculptor");
        harness.assertInGraveyard(player1, "Aegis Sculptor");
    }
}
