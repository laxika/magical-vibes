package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.Threaten;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ExtractBrain.class, BonecrusherGiant.class, Divination.class, Forest.class, GrizzlyBears.class,
        Naturalize.class, RuleOfLaw.class, Shock.class, ThaliaGuardianOfThraben.class, Threaten.class})
class ExtractBrainTest extends BaseCardTest {

    @Nested
    @DisplayName("The opponent's choice")
    class OpponentsChoice {

        @Test
        @DisplayName("The target opponent chooses X cards from their own hand")
        void opponentChoosesXCards() {
            harness.setHand(player2, new ArrayList<>(List.of(new Forest(), new Divination(), new GrizzlyBears())));
            castExtractBrain(2);

            PendingInteraction.MultiGraveyardChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
            assertThat(choice).isNotNull();
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(choice.maxCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("Only the cards the opponent chose are offered to the caster")
        void onlyChosenCardsAreOffered() {
            Card spell = new Divination();
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(new Forest(), spell, creature)));
            castExtractBrain(2);

            chooseFromHand(spell, new Forest());

            assertThat(offeredCardIds()).containsExactly(spell.getId());
        }

        @Test
        @DisplayName("With X greater than their hand size, every card in that hand is taken without a choice")
        void xOverHandSizeTakesWholeHand() {
            Card spell = new Divination();
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(spell, creature)));
            castExtractBrain(5);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
            assertThat(offeredCardIds()).containsExactly(spell.getId(), creature.getId());
        }

        @Test
        @DisplayName("X of zero chooses nothing and offers nothing")
        void zeroXOffersNothing() {
            Card spell = new Divination();
            harness.setHand(player2, new ArrayList<>(List.of(spell)));
            castExtractBrain(0);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An empty hand offers nothing")
        void emptyHandOffersNothing() {
            harness.setHand(player2, new ArrayList<>());
            castExtractBrain(3);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Extract Brain can't target its controller")
        void cannotTargetController() {
            harness.setHand(player1, List.of(new ExtractBrain()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> harness.castSorcery(player1, 0, 1, player1.getId()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
        }
    }

    @Nested
    @DisplayName("Looking at the chosen cards")
    class Looking {

        @Test
        @DisplayName("Only the caster is shown the chosen cards, and the log names none of them")
        void onlyCasterSeesChosenCards() {
            Card spell = new Divination();
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(spell, creature)));
            harness.getConn1().clearMessages();
            harness.getConn2().clearMessages();
            castExtractBrain(1);

            chooseFromHand(creature);

            assertThat(harness.getConn1().getMessagesContaining("REVEAL_HAND"))
                    .anyMatch(message -> message.contains("Grizzly Bears"))
                    .noneMatch(message -> message.contains("Divination"));
            assertThat(harness.getConn2().getMessagesContaining("REVEAL_HAND")).isEmpty();
            assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                    .noneMatch(log -> log.contains("Grizzly Bears") || log.contains("Divination"));
        }
    }

    @Nested
    @DisplayName("Casting a spell from among them")
    class Casting {

        @Test
        @DisplayName("The caster casts the chosen sorcery from the opponent's hand without paying, and controls it")
        void castsChosenSorcery() {
            Card spell = new Divination();
            harness.setHand(player2, new ArrayList<>(List.of(spell, new Forest())));
            castExtractBrain(2);

            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard().getId()).isEqualTo(spell.getId());
                assertThat(entry.getControllerId()).isEqualTo(player1.getId());
            });
            assertThat(gd.playerHands.get(player2.getId())).doesNotContain(spell);
            int handBefore = gd.playerHands.get(player1.getId()).size();

            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
            assertThat(gd.playerGraveyards.get(player2.getId())).contains(spell);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell);
        }

        @Test
        @DisplayName("A creature cast from the opponent's hand enters under the caster's control and goes to its owner's graveyard when it dies")
        void creatureEntersUnderCastersControlAndDiesToItsOwnersGraveyard() {
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(creature)));
            castExtractBrain(1);

            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();

            Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(permanent -> permanent.getCard().getId().equals(creature.getId()))
                    .findFirst().orElseThrow();
            assertThat(gd.playerBattlefields.get(player2.getId()))
                    .noneMatch(permanent -> permanent.getCard().getId().equals(creature.getId()));

            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castAndResolveInstant(player1, 0, bears.getId());

            assertThat(gd.playerGraveyards.get(player2.getId())).contains(creature);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(creature);
        }

        @Test
        @DisplayName("A creature cast from the opponent's hand returns to the caster when the opponent's steal ends")
        void creatureReturnsToCasterAfterOpponentsStealEnds() {
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(creature)));
            castExtractBrain(1);
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
            Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(permanent -> permanent.getCard().getId().equals(creature.getId()))
                    .findFirst().orElseThrow();

            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new Threaten()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 2);
            harness.castAndResolveSorcery(player2, 0, bears.getId());
            assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(bears.getId()));

            harness.forceStep(TurnStep.END_STEP);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(bears.getId()));
            assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(bears.getId()));
        }

        @Test
        @DisplayName("Only one spell is cast from among the chosen cards")
        void onlyOneSpellIsCast() {
            Card spell = new Divination();
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(spell, creature)));
            castExtractBrain(2);

            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(creature);
        }

        @Test
        @DisplayName("Declining every offer leaves the chosen cards in the opponent's hand")
        void decliningLeavesCardsInHand() {
            Card spell = new Divination();
            Card creature = new GrizzlyBears();
            harness.setHand(player2, new ArrayList<>(List.of(spell, creature)));
            castExtractBrain(2);

            declineRemainingOffers();

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(spell, creature);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A land among the chosen cards is never offered")
        void landsAreNotOffered() {
            Card land = new Forest();
            harness.setHand(player2, new ArrayList<>(List.of(land)));
            castExtractBrain(1);

            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(land);
        }

        @Test
        @DisplayName("A chosen adventurer card may be cast as its Adventure")
        void castsAdventure() {
            BonecrusherGiant giant = new BonecrusherGiant();
            harness.setHand(player2, new ArrayList<>(List.of(giant)));
            castExtractBrain(1);

            assertThat(offeredCardIds()).containsExactly(giant.getId(), giant.getId());
            harness.handleMayAbilityChosen(player1, false);
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(gd.stack.getLast().isCastWithAdventure()).isTrue();
            assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player1.getId());
            int lifeBefore = gd.getLife(player2.getId());
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        }

        @Test
        @DisplayName("A chosen spell with no legal target stays in the opponent's hand")
        void spellWithoutTargetStaysInHand() {
            Card spell = new Naturalize();
            harness.setHand(player2, new ArrayList<>(List.of(spell)));
            castExtractBrain(1);

            if (!gd.pendingMayAbilities.isEmpty()) {
                harness.handleMayAbilityChosen(player1, true);
            }

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.playerHands.get(player2.getId())).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Rule of Law stops the free cast after Extract Brain was this turn's spell")
        void ruleOfLawStopsTheCast() {
            Card spell = new Divination();
            harness.addToBattlefield(player2, new RuleOfLaw());
            harness.setHand(player2, new ArrayList<>(List.of(spell)));
            castExtractBrain(1);

            if (!gd.pendingMayAbilities.isEmpty()) {
                harness.handleMayAbilityChosen(player1, true);
            }

            assertThat(gd.playerHands.get(player2.getId())).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Thalia's tax is still paid for the free cast, so with no mana left it can't be cast")
        void thaliaTaxMustBePaid() {
            Card spell = new Divination();
            harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
            harness.setHand(player2, new ArrayList<>(List.of(spell)));
            castExtractBrain(1);

            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.playerHands.get(player2.getId())).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }
    }

    /** Casts Extract Brain for X at player2 and resolves it. Thalia, if present, taxes it {1}. */
    private void castExtractBrain(int x) {
        harness.setHand(player1, List.of(new ExtractBrain()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        boolean thalia = gd.playerBattlefields.get(player2.getId()).stream()
                .anyMatch(permanent -> permanent.getCard() instanceof ThaliaGuardianOfThraben);
        harness.addMana(player1, ManaColor.COLORLESS, x + (thalia ? 1 : 0));
        harness.castAndResolveSorcery(player1, 0, x, player2.getId());
    }

    /** Answers player2's choice with {@code cards} from their hand, matched by name. */
    private void chooseFromHand(Card... cards) {
        List<Card> hand = gd.playerHands.get(player2.getId());
        List<UUID> chosen = new ArrayList<>();
        for (Card wanted : cards) {
            hand.stream().filter(card -> card.getName().equals(wanted.getName()) && !chosen.contains(card.getId()))
                    .findFirst().ifPresent(card -> chosen.add(card.getId()));
        }
        harness.handleMultipleCardsChosen(player2, chosen);
    }

    /** The cards of the pending "cast it without paying its mana cost?" offers. */
    private List<UUID> offeredCardIds() {
        return gd.pendingMayAbilities.stream().map(PendingMayAbility::sourceCard).map(Card::getId).toList();
    }

    private void declineRemainingOffers() {
        while (!gd.pendingMayAbilities.isEmpty()) {
            harness.handleMayAbilityChosen(player1, false);
        }
    }
}
