package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.g.GallantCitizen;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PrisonBreak;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArachnePsionicWeaver.class, Cloudshift.class, ContainmentPriest.class, GallantCitizen.class,
        Ornithopter.class, PrisonBreak.class, Shock.class})
class ArachnePsionicWeaverTest extends BaseCardTest {

    @Test
    @DisplayName("A simulation copy's changes to the prepared reanimated permanent leave the live one untouched")
    void simulationCopyIsolatesPreparedReanimatedPermanent() {
        ArachnePsionicWeaver arachne = new ArachnePsionicWeaver();
        harness.setGraveyard(player1, List.of(arachne));
        harness.setHand(player1, List.of(new PrisonBreak()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0, arachne.getId());
        harness.passBothPriorities();

        PendingInteraction.ColorChoice liveChoice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        ChoiceContext.CardTypeOnEnterChoice liveContext = (ChoiceContext.CardTypeOnEnterChoice) liveChoice.context();
        // The additional +1/+1 counter is put on as the permanent enters, with its other entry counters.
        int liveCounters = liveContext.entryRequest().permanent().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE);
        GameData simulation = gd.simulationCopy();
        PendingInteraction.ColorChoice simulatedChoice = simulation.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        ChoiceContext.CardTypeOnEnterChoice simulatedContext = (ChoiceContext.CardTypeOnEnterChoice) simulatedChoice.context();
        simulatedContext.entryRequest().permanent().setChosenCardType(CardType.SORCERY);
        simulatedContext.entryRequest().permanent().setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        assertThat(liveContext.entryRequest().permanent().getChosenCardType()).isNull();
        assertThat(liveContext.entryRequest().permanent().getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(liveCounters);
        harness.assertNotOnBattlefield(player1, "Arachne, Psionic Weaver");
        harness.handleListChoice(player1, CardType.INSTANT.name());
        Permanent entered = findPermanent(player1, "Arachne, Psionic Weaver");
        assertThat(entered.getChosenCardType()).isEqualTo(CardType.INSTANT);
        assertThat(entered.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("As Arachne enters, its controller looks at the opponent's hand and chooses a noncreature card type")
    void looksAtOpponentHandAndChoosesNoncreatureCardType() {
        harness.setHand(player2, List.of(new GallantCitizen(), new Shock()));
        harness.castFromHand(player1, new ArachnePsionicWeaver(), "{2}{W}");
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("looks at") && log.contains("hand"));
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).doesNotContain(CardType.CREATURE.name());

        harness.handleListChoice(player1, CardType.INSTANT.name());

        Permanent arachne = findPermanent(player1, "Arachne, Psionic Weaver");
        assertThat(arachne.getChosenCardType()).isEqualTo(CardType.INSTANT);
    }

    @Test
    @DisplayName("Spells of the chosen type cost {1} more for both players")
    void chosenTypeTaxesMatchingSpellsForAllPlayers() {
        addReadyArachne(player1, CardType.INSTANT);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GallantCitizen());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, target.getId());
        assertThat(gd.stack).hasSize(1);

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

    }

    @Test
    @DisplayName("Spells without the chosen type aren't taxed")
    void spellsOfOtherTypesAreNotTaxed() {
        addReadyArachne(player1, CardType.INSTANT);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GallantCitizen()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Web-slinging costs {W} and returns a tapped creature to hand as the spell is cast")
    void webSlingingReturnsTappedCreatureAsCostAndPaysOnlyWhiteMana() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GallantCitizen());
        creature.tap();
        harness.setHand(player1, List.of(new ArachnePsionicWeaver()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of(creature.getId()));

        harness.assertInHand(player1, "Gallant Citizen");
        harness.assertNotOnBattlefield(player1, "Gallant Citizen");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Arachne, Psionic Weaver");
        harness.handleListChoice(player1, CardType.INSTANT.name());
        harness.assertOnBattlefield(player1, "Arachne, Psionic Weaver");
    }

    @Test
    @DisplayName("Web-slinging can't be paid by returning an untapped creature")
    void webSlingingCannotReturnUntappedCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GallantCitizen());
        harness.setHand(player1, List.of(new ArachnePsionicWeaver()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(
                player1, 0, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Gallant Citizen");
        harness.assertInHand(player1, "Arachne, Psionic Weaver");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Web-slinging returns a creature owned by the opponent to that player's hand")
    void webSlingingReturnsBorrowedCreatureToItsOwner() {
        GallantCitizen borrowed = new GallantCitizen();
        borrowed.setOwnerId(player2.getId());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, borrowed);
        gd.stolenCreatures.put(creature.getId(), player2.getId());
        creature.tap();
        harness.setHand(player1, List.of(new ArachnePsionicWeaver()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of(creature.getId()));

        harness.assertInHand(player2, "Gallant Citizen");
        harness.assertNotInHand(player1, "Gallant Citizen");
        harness.assertNotOnBattlefield(player1, "Gallant Citizen");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A type is chosen even if the opponent's hand is empty, and the tax applies at once")
    void choosesTypeEvenWhenOpponentHandIsEmptyAndTaxesImmediately() {
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new ArachnePsionicWeaver(), "{2}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Arachne, Psionic Weaver");
        assertThat(gd.stack).isEmpty();
        harness.handleListChoice(player1, CardType.INSTANT.name());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Arachne returned from the graveyard looks at the hand and chooses a type before entering")
    void reanimationStillLooksAtHandAndChoosesTypeBeforeEntering() {
        ArachnePsionicWeaver arachne = new ArachnePsionicWeaver();
        harness.setGraveyard(player1, List.of(arachne));
        harness.setHand(player2, List.of(new Shock()));
        harness.setHand(player1, List.of(new PrisonBreak()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castSorcery(player1, 0, arachne.getId());
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(entry -> entry.plainText()))
                .anyMatch(log -> log.contains("looks at") && log.contains("hand"));
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).doesNotContain(CardType.CREATURE.name());
        harness.handleListChoice(player1, CardType.INSTANT.name());

        harness.assertOnBattlefield(player1, "Arachne, Psionic Weaver");
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Arachne returned from exile looks at the hand and chooses a new type before entering")
    void flickerChoosesNewTypeBeforeEntering() {
        addReadyArachne(player1, CardType.ARTIFACT);
        Permanent arachne = findPermanent(player1, "Arachne, Psionic Weaver");
        harness.setHand(player2, List.of(new Shock()));
        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, arachne.getId());

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.assertNotOnBattlefield(player1, "Arachne, Psionic Weaver");
        harness.handleListChoice(player1, CardType.INSTANT.name());

        assertThat(findPermanent(player1, "Arachne, Psionic Weaver").getChosenCardType())
                .isEqualTo(CardType.INSTANT);
    }

    @Test
    @DisplayName("A cast Arachne enters under Containment Priest because it was cast")
    void castArachneEntersUnderContainmentPriest() {
        harness.addToBattlefield(player2, new ContainmentPriest());
        harness.castFromHand(player1, new ArachnePsionicWeaver(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardType.INSTANT.name());

        harness.assertOnBattlefield(player1, "Arachne, Psionic Weaver");
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("An artifact creature spell is taxed when artifact is the chosen type")
    void spellWithSeveralTypesIsTaxedForTheChosenOne() {
        addReadyArachne(player1, CardType.ARTIFACT);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Ornithopter()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private void addReadyArachne(Player player, CardType chosenType) {
        Permanent arachne = harness.addToBattlefieldAndReturn(player, new ArachnePsionicWeaver());
        arachne.setSummoningSick(false);
        arachne.setChosenCardType(chosenType);
    }
}
