package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BigScore;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.l.LuxuriousLibation;
import com.github.laxika.magicalvibes.cards.s.Strangle;
import com.github.laxika.magicalvibes.cards.v.VoidRend;
import com.github.laxika.magicalvibes.cards.w.WreckingCrew;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneBombardment.class, Divination.class, DarkRitual.class, BigScore.class, LuxuriousLibation.class,
        Strangle.class, VoidRend.class, WreckingCrew.class})
class ArcaneBombardmentTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a random instant or sorcery from the graveyard and offers copies")
    void exilesGraveyardSpellAndOffersCopy() {
        UUID sourceId = addBombardment();
        Divination graveyardSpell = new Divination();
        harness.setGraveyard(player1, List.of(graveyardSpell));
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId).stream().map(Card::getId))
                .containsExactly(graveyardSpell.getId());
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).hasSize(1);

        harness.handleMultipleCardsChosen(player1, choice.validCardIds());

        assertThat(gd.stack).anyMatch(entry -> entry.isCopy()
                && entry.getCard().getName().equals("Divination"));
    }

    @Test
    @DisplayName("Offers every copy in one choice, and the copies not chosen cease to exist")
    void unchosenCopiesCeaseToExist() {
        UUID sourceId = addBombardment();
        Divination first = new Divination();
        Divination second = new Divination();
        harness.setGraveyard(player1, List.of(first));
        gd.addToExile(player1.getId(), second, sourceId);

        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId).stream().map(Card::getId))
                .containsExactlyInAnyOrder(first.getId(), second.getId());
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).hasSize(2);
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(choice.validCardIds().getFirst()));

        assertThat(gd.stack).filteredOn(entry -> entry.isCopy()).hasSize(1);
        assertThat(gd.exiledCards).noneMatch(exiled -> exiled.card().getId().equals(choice.validCardIds().get(1)));
        assertThat(gd.getCardsExiledByPermanent(sourceId)).hasSize(2);
    }

    @Test
    @DisplayName("Triggers only for the first instant or sorcery spell each turn")
    void triggersOnlyOncePerTurn() {
        addBombardment();
        Divination graveyardSpell = new Divination();
        harness.setGraveyard(player1, List.of(graveyardSpell));
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType().name().equals("TRIGGERED_ABILITY")
                && entry.getCard().getName().equals("Arcane Bombardment"));
    }

    @Test
    @DisplayName("Copies the tracked pile even when the graveyard has no new instant or sorcery")
    void copiesTrackedPileWithoutNewGraveyardSpell() {
        UUID sourceId = addBombardment();
        Divination tracked = new Divination();
        harness.setGraveyard(player1, List.of(tracked));
        castDarkRitualAndDeclineCopies();
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of());

        harness.passUntil(player1, TurnStep.CLEANUP);
        int priorityRounds = 0;
        while (!(gd.currentStep == TurnStep.PRECOMBAT_MAIN
                && gd.activePlayerId.equals(player1.getId()))) {
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice discard) {
                Player discardPlayer = discard.playerId().equals(player1.getId()) ? player1 : player2;
                harness.handleCardChosen(discardPlayer, discard.validIndices().getFirst());
            } else {
                harness.passBothPriorities();
            }
            assertThat(++priorityRounds).isLessThan(100);
        }
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId).stream().map(Card::getId))
                .containsExactly(tracked.getId());
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).hasSize(1);
    }

    @Test
    @CardUsed({ArcaneBombardment.class, BigScore.class})
    @DisplayName("A copy with a payable discard cost can be cast without paying its mana cost")
    void permitsPayingAdditionalDiscardCostForCopy() {
        UUID sourceId = addBombardment();
        BigScore exiledSpell = new BigScore();
        harness.setGraveyard(player1, List.of(exiledSpell));
        harness.setHand(player1, List.of(new BigScore(), new ArcaneBombardment(), new ArcaneBombardment()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castInstantWithDiscard(player1, 0, null, 1);
        harness.passBothPriorities();
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).hasSize(1);
        harness.handleMultipleCardsChosen(player1, choice.validCardIds());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.stack).anyMatch(entry -> entry.isCopy()
                && entry.getCard().getName().equals("Big Score"));
        assertThat(gd.getCardsExiledByPermanent(sourceId)).containsExactly(exiledSpell);
    }

    @Test
    @DisplayName("Casting a spell before the enchantment enters prevents a later trigger that turn")
    void countsSpellsCastBeforeEnteringBattlefield() {
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        UUID sourceId = addBombardment();
        Divination graveyardSpell = new Divination();
        harness.setGraveyard(player1, List.of(graveyardSpell));
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getCardsExiledByPermanent(sourceId)).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardSpell);
    }

    @Test
    @DisplayName("The triggering spell is not exiled while it is still on the stack")
    void emptyGraveyardDoesNotExileTriggeringSpell() {
        UUID sourceId = addBombardment();
        harness.setGraveyard(player1, List.of());
        DarkRitual triggeringSpell = new DarkRitual();
        harness.setHand(player1, List.of(triggeringSpell));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getCardsExiledByPermanent(sourceId)).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(triggeringSpell.getId()));
    }

    @Test
    @CardUsed({ArcaneBombardment.class, DarkRitual.class, Divination.class, WreckingCrew.class})
    @DisplayName("Exiles exactly one card, and never one that isn't an instant or sorcery")
    void exilesOnlyOneInstantOrSorcery() {
        UUID sourceId = addBombardment();
        WreckingCrew creature = new WreckingCrew();
        harness.setGraveyard(player1, List.of(creature, new Divination(), new Divination()));

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId)).singleElement()
                .satisfies(card -> assertThat(card.getName()).isEqualTo("Divination"));
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2).contains(creature);
    }

    @Test
    @CardUsed({ArcaneBombardment.class, DarkRitual.class, Divination.class, WreckingCrew.class})
    @DisplayName("A creature spell doesn't trigger it, and the first instant after it still does")
    void creatureSpellNeitherTriggersNorCountsAsTheFirst() {
        UUID sourceId = addBombardment();
        Divination graveyardSpell = new Divination();
        harness.setGraveyard(player1, List.of(graveyardSpell));

        harness.castFromHand(player1, new WreckingCrew(), "{4}{R}");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.getCardsExiledByPermanent(sourceId)).isEmpty();

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId)).containsExactly(graveyardSpell);
    }

    @Test
    @DisplayName("An opponent's instant doesn't trigger it")
    void opponentsSpellDoesNotTrigger() {
        UUID sourceId = addBombardment();
        Divination graveyardSpell = new Divination();
        harness.setGraveyard(player1, List.of(graveyardSpell));
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.ensurePriority(player2);

        harness.castInstant(player2, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.getCardsExiledByPermanent(sourceId)).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardSpell);
    }

    @Test
    @CardUsed({ArcaneBombardment.class, DarkRitual.class, Divination.class, Strangle.class, WreckingCrew.class})
    @DisplayName("The copies are cast in the chosen order, and a targeted copy chooses its target as it is cast")
    void castsCopiesInChosenOrderWithTargets() {
        UUID sourceId = addBombardment();
        Permanent target = addCreatureReady(player2, new WreckingCrew());
        addCreatureReady(player1, new WreckingCrew());
        gd.addToExile(player1.getId(), new Divination(), sourceId);
        harness.setGraveyard(player1, List.of(new Strangle()));

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passBothPriorities();
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        UUID strangleCopy = copyNamed(choice, "Strangle");
        UUID divinationCopy = copyNamed(choice, "Divination");
        harness.handleMultipleCardsChosen(player1, List.of(strangleCopy, divinationCopy));
        harness.handlePermanentChosen(player1, target.getId());

        assertThat(gd.stack.stream().filter(StackEntry::isCopy).map(entry -> entry.getCard().getName()))
                .containsExactly("Strangle", "Divination");
        resolveAllTriggers();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.getCardsExiledByPermanent(sourceId)).extracting(Card::getName)
                .containsExactlyInAnyOrder("Divination", "Strangle");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Dark Ritual");
    }

    @Test
    @CardUsed({ArcaneBombardment.class, DarkRitual.class, LuxuriousLibation.class, WreckingCrew.class})
    @DisplayName("X is 0 for a copy with {X} in its cost, even with mana available")
    void copyWithXInItsCostIsCastForZero() {
        addBombardment();
        Permanent creature = addCreatureReady(player1, new WreckingCrew());
        int power = gqs.getEffectivePower(gd, creature);
        harness.setGraveyard(player1, List.of(new LuxuriousLibation()));

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.passBothPriorities();
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        harness.handleMultipleCardsChosen(player1, choice.validCardIds());
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(power);
        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(5);
    }

    @Test
    @CardUsed({ArcaneBombardment.class, DarkRitual.class, Divination.class, VoidRend.class})
    @DisplayName("Destroyed in response, its ability still exiles a card and copies every card exiled with it")
    void resolvesAfterTheEnchantmentLeavesTheBattlefield() {
        UUID sourceId = addBombardment();
        Divination earlier = new Divination();
        Divination graveyardSpell = new Divination();
        gd.addToExile(player1.getId(), earlier, sourceId);
        harness.setGraveyard(player1, List.of(graveyardSpell));
        harness.setHand(player2, List.of(new VoidRend()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passPriority(player1);
        harness.castInstant(player2, 0, sourceId);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Arcane Bombardment");
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(sourceId)).containsExactlyInAnyOrder(earlier, graveyardSpell);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class)
                .validCardIds()).hasSize(2);
    }

    @Test
    @DisplayName("Another Arcane Bombardment doesn't copy the cards exiled with the first one")
    void anotherBombardmentDoesNotReadTheFirstOnesCards() {
        gd.addToExile(player1.getId(), new Divination(), UUID.randomUUID());
        UUID sourceId = addBombardment();
        harness.setGraveyard(player1, List.of());

        harness.castFromHand(player1, new DarkRitual(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.getCardsExiledByPermanent(sourceId)).isEmpty();
    }

    private UUID copyNamed(PendingInteraction.ImprovisationCapstoneCastChoice choice, String name) {
        return choice.validCardIds().stream()
                .filter(id -> gd.findExiledCard(id).card().getName().equals(name))
                .findFirst().orElseThrow();
    }

    private UUID addBombardment() {
        harness.addToBattlefield(player1, new ArcaneBombardment());
        return harness.getPermanentId(player1, "Arcane Bombardment");
    }

    private void castDarkRitualAndDeclineCopies() {
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        PendingInteraction.ImprovisationCapstoneCastChoice choice =
                (PendingInteraction.ImprovisationCapstoneCastChoice) gd.interaction.activeInteraction();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();
    }

}
