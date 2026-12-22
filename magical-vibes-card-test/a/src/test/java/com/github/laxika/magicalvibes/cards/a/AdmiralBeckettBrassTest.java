package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.rules.DamageRecord;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SailorOfMeans;
import com.github.laxika.magicalvibes.cards.u.UniversalAutomaton;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdmiralBeckettBrass.class, GrizzlyBears.class, SailorOfMeans.class, UniversalAutomaton.class})
class AdmiralBeckettBrassTest extends BaseCardTest {


    private Card createPirateCard(String name) {
        Card card = new Card() {};
        card.setName(name);
        card.setSubtypes(List.of(CardSubtype.HUMAN, CardSubtype.PIRATE));
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    /**
     * Simulates a creature having dealt combat damage to a player this turn.
     * Populates the same tracking fields that CombatDamageService populates.
     */
    private void recordCombatDamageToPlayer(Permanent creature, UUID damagedPlayerId) {
        Card snapshot = creature.getCard().createRuntimeCopy();
        Set<CardSubtype> subtypes = new java.util.LinkedHashSet<>(creature.getCard().getSubtypes());
        subtypes.addAll(PermanentGrants.subtypesOf(gd, creature));
        snapshot.setSubtypes(List.copyOf(subtypes));
        DamageHistoryFixtures.record(gd, new DamageRecord(new DamageRecord.Source(creature.getId(), creature.getId(),
                snapshot, snapshot.getName(), Set.of(), gd.findControllerOf(creature.getId()), null, false, false,
                false), DamageRecord.Recipient.player(damagedPlayerId), 1, true, 0));
    }




    @Nested
    @DisplayName("Lord effect — other Pirates get +1/+1")
    @CardUsed({AdmiralBeckettBrass.class, GrizzlyBears.class})
    class LordEffect {

        @Test
        @DisplayName("Boosts other Pirates you control")
        void boostsOtherPirates() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate Deckhand"));

            assertThat(gqs.getEffectivePower(gd, pirate)).isEqualTo(3);   // 2 base + 1 lord
            assertThat(gqs.getEffectiveToughness(gd, pirate)).isEqualTo(3); // 2 base + 1 lord
        }

        @Test
        @DisplayName("Does not boost non-Pirate creatures")
        void doesNotBoostNonPirates() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        }

        @Test
        @DisplayName("Does not boost itself")
        void doesNotBoostSelf() {
            Permanent admiral = harness.addToBattlefieldAndReturn(player1, new AdmiralBeckettBrass());

            // Admiral is a 3/3 — should not get its own lord bonus
            assertThat(gqs.getEffectivePower(gd, admiral)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, admiral)).isEqualTo(3);
        }

        @Test
        @DisplayName("Does not boost opponent's Pirates")
        void doesNotBoostOpponentPirates() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent opponentPirate = harness.addToBattlefieldAndReturn(player2, createPirateCard("Opponent Pirate"));

            assertThat(gqs.getEffectivePower(gd, opponentPirate)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, opponentPirate)).isEqualTo(2);
        }
    }


    @Nested
    @DisplayName("End-step trigger — gain control if 3+ Pirates dealt combat damage")
    @CardUsed({AdmiralBeckettBrass.class, GrizzlyBears.class, SailorOfMeans.class, UniversalAutomaton.class})
    class EndStepTrigger {

        @Test
        @DisplayName("Changelings that dealt combat damage count as Pirates")
        @CardUsed({AdmiralBeckettBrass.class, SailorOfMeans.class, UniversalAutomaton.class})
        void changelingsCountAsPirates() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            for (int i = 0; i < 3; i++) {
                Permanent changeling = harness.addToBattlefieldAndReturn(player1, new UniversalAutomaton());
                changeling.setAttacking(true);
                changeling.setAttackTarget(player2.getId());
            }
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SailorOfMeans());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.COMBAT_DAMAGE);
            harness.resolveCombatDamage();

            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
            harness.handlePermanentChosen(player1, target.getId());
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        }

        @Test
        @DisplayName("Noncombat damage dealt by a Pirate doesn't count toward the threshold")
        @CardUsed({AdmiralBeckettBrass.class, SailorOfMeans.class})
        void noncombatDamageDoesNotCount() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            for (int i = 0; i < 2; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
                recordCombatDamageToPlayer(pirate, player2.getId());
            }
            Permanent thirdPirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
            DamageHistoryFixtures.record(gd, new DamageRecord(
                    DamageHistoryFixtures.permanentSource(gd, thirdPirate, player1.getId()),
                    DamageRecord.Recipient.player(player2.getId()), 1, false, 0));
            harness.addToBattlefield(player2, new SailorOfMeans());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Still gains control if Admiral Beckett Brass leaves before the ability resolves")
        @CardUsed({AdmiralBeckettBrass.class, SailorOfMeans.class})
        void gainsControlWhenAdmiralLeavesBeforeResolution() {
            Permanent admiral = harness.addToBattlefieldAndReturn(player1, new AdmiralBeckettBrass());
            for (int i = 0; i < 3; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
                recordCombatDamageToPlayer(pirate, player2.getId());
            }
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SailorOfMeans());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);
            harness.handlePermanentChosen(player1, target.getId());
            harness.sacrifice(admiral);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(target).doesNotContain(admiral);
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("Counts a creature that became a Pirate between two combats")
        void countsCreatureThatBecamePirateBetweenCombats() {
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.COMBAT_DAMAGE);
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            bears.setAttacking(true);
            bears.setAttackTarget(player2.getId());
            harness.resolveCombatDamage();

            PermanentGrants.subtype(gd, bears, CardSubtype.PIRATE);
            bears.setAttacking(true);
            for (int i = 0; i < 2; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
                pirate.setAttacking(true);
                pirate.setAttackTarget(player2.getId());
            }
            harness.resolveCombatDamage();

            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SailorOfMeans());
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
            harness.handlePermanentChosen(player1, target.getId());
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        }

        @Test
        @DisplayName("Can target your own permanent when three Pirates dealt combat damage to you")
        void canTargetOwnPermanentWhenControllerWasDamagedByThreePirates() {
            Permanent admiral = harness.addToBattlefieldAndReturn(player1, new AdmiralBeckettBrass());
            for (int i = 0; i < 3; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player2, new SailorOfMeans());
                recordCombatDamageToPlayer(pirate, player1.getId());
            }

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                    .contains(admiral.getId());
        }

        @Test
        @DisplayName("Counts Pirates that left before Admiral entered, and control lasts after Admiral leaves")
        void countsPiratesThatLeftBeforeAdmiralEnteredAndControlPersistsWithoutAdmiral() {
            for (int i = 0; i < 3; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
                recordCombatDamageToPlayer(pirate, player2.getId());
                gd.playerBattlefields.get(player1.getId()).remove(pirate);
                gd.playerGraveyards.get(player1.getId()).add(pirate.getCard());
            }
            Permanent admiral = harness.addToBattlefieldAndReturn(player1, new AdmiralBeckettBrass());
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SailorOfMeans());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);
            harness.handlePermanentChosen(player1, target.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
            gd.playerBattlefields.get(player1.getId()).remove(admiral);
            gd.playerGraveyards.get(player1.getId()).add(admiral.getCard());
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());
            gd.interaction.clearAwaitingInput();
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.END_STEP);
            harness.clearPriorityPassed();
            harness.passUntil(player2, TurnStep.UPKEEP);

            assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
            assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        }

        @Test
        @DisplayName("Two Pirates dealing combat damage twice each count as only two Pirates")
        void repeatedDamageByTwoPiratesDoesNotMeetThreshold() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            for (int i = 0; i < 2; i++) {
                Permanent pirate = harness.addToBattlefieldAndReturn(player1, new SailorOfMeans());
                recordCombatDamageToPlayer(pirate, player2.getId());
                recordCombatDamageToPlayer(pirate, player2.getId());
            }
            harness.addToBattlefield(player2, new SailorOfMeans());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Trigger fires when 3 Pirates dealt combat damage to an opponent")
        void triggerFiresWithThreePirates() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent pirate3 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate C"));

            // Opponent has a nonland permanent to steal
            Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            // Simulate 3 Pirates dealing combat damage to player2
            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(pirate3, player2.getId());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            // Advance to end step → triggers Admiral's ability
            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

            // Choose the opponent's Grizzly Bears
            harness.handlePermanentChosen(player1, opponentBears.getId());

            // Resolve the triggered ability
            harness.passBothPriorities();

            // Grizzly Bears should now be on player1's battlefield
            harness.assertOnBattlefield(player1, "Grizzly Bears");
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Trigger does not fire when only 2 Pirates dealt combat damage")
        void triggerDoesNotFireWithTwoPirates() {
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());

            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));

            harness.addToBattlefield(player2, new GrizzlyBears());

            // Only 2 Pirates dealt combat damage
            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            // Advance to end step — trigger should NOT fire (only 2 Pirates, need 3)
            harness.passUntil(TurnStep.END_STEP);

            // Opponent's Grizzly Bears should still be on their battlefield (not stolen)
            harness.assertOnBattlefield(player2, "Grizzly Bears");
            harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Trigger does not fire when no combat damage was dealt")
        void triggerDoesNotFireWithNoCombatDamage() {
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());

            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            harness.addToBattlefield(player2, new GrizzlyBears());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            harness.passUntil(TurnStep.END_STEP);

            // Opponent's Grizzly Bears should still be on their battlefield (not stolen)
            harness.assertOnBattlefield(player2, "Grizzly Bears");
            harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        }

        @Test
        @DisplayName("Non-Pirate creatures dealing combat damage don't count toward threshold")
        void nonPiratesDontCount() {
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());

            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            harness.addToBattlefield(player2, new GrizzlyBears());

            // 2 Pirates + 1 non-Pirate dealt combat damage = only 2 Pirates count
            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(bears, player2.getId());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            harness.passUntil(TurnStep.END_STEP);

            // Opponent's Grizzly Bears should still be on their battlefield (not stolen)
            harness.assertOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("Trigger skips if opponent has no nonland permanents")
        void triggerSkipsIfNoValidTargets() {
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());

            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent pirate3 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate C"));

            // Opponent has NO nonland permanents (empty battlefield)
            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(pirate3, player2.getId());

            int player1BattlefieldSize = gd.playerBattlefields.get(player1.getId()).size();

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            harness.passUntil(TurnStep.END_STEP);

            // The trigger condition is met (3 Pirates), but there are no valid targets (opponent has no nonland permanents).
            // Player1's battlefield should not have gained any permanents from player2.
            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
            assertThat(gd.playerBattlefields.get(player1.getId()).size()).isEqualTo(player1BattlefieldSize);
        }

        @Test
        @DisplayName("Lands are not valid targets for the trigger")
        void landsAreNotValidTargets() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent pirate3 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate C"));

            // Opponent has a nonland permanent and a land
            Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            Card landCard = new Card() {};
            landCard.setName("Island");
            landCard.setType(CardType.LAND);
            landCard.setSubtypes(List.of(CardSubtype.ISLAND));
            Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, landCard);

            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(pirate3, player2.getId());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

            // Land should not be a valid target
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(opponentLand.getId());
            // Grizzly Bears should be a valid target
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(opponentBears.getId());
        }

        @Test
        @DisplayName("Own permanents are not valid targets for the trigger")
        void ownPermanentsAreNotValidTargets() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent pirate3 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate C"));

            Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(pirate3, player2.getId());

            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);


            harness.passUntil(TurnStep.END_STEP);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

            // Own Pirates should not be valid targets
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(pirate1.getId());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(pirate2.getId());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).doesNotContain(pirate3.getId());
            // Opponent's creature should be a valid target
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(opponentBears.getId());
        }

        @Test
        @DisplayName("Does not trigger on opponent's end step")
        void doesNotTriggerOnOpponentEndStep() {
            harness.addToBattlefield(player1, new AdmiralBeckettBrass());
            Permanent pirate1 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate A"));
            Permanent pirate2 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate B"));
            Permanent pirate3 = harness.addToBattlefieldAndReturn(player1, createPirateCard("Pirate C"));

            harness.addToBattlefield(player2, new GrizzlyBears());

            recordCombatDamageToPlayer(pirate1, player2.getId());
            recordCombatDamageToPlayer(pirate2, player2.getId());
            recordCombatDamageToPlayer(pirate3, player2.getId());

            // It's player2's turn, not player1's
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);

            gs.advanceStep(gd);

            assertThat(gd.currentStep).isEqualTo(TurnStep.END_STEP);
            // Admiral Beckett Brass belongs to player1 — should NOT trigger on player2's end step
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        }
    }
}
