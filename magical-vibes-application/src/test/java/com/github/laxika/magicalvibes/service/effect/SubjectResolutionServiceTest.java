package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchParts;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsEventValuePredicate;
import com.github.laxika.magicalvibes.cards.b.Bonesplitter;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.cards.c.CurseOfStalkedPrey;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasGreatestAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.SubgameResult;
import com.github.laxika.magicalvibes.model.VotingResult;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject.OtherPermanentsSharing.SharedQuality;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCreatureCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectSupport;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMostLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.github.laxika.magicalvibes.model.effect.Subjects.acceptedPlayers;
import static com.github.laxika.magicalvibes.model.effect.Subjects.activePlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.allOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetAbilitySource;
import static com.github.laxika.magicalvibes.model.effect.Subjects.allTargets;
import static com.github.laxika.magicalvibes.model.effect.Subjects.attached;
import static com.github.laxika.magicalvibes.model.effect.Subjects.attachedOrSource;
import static com.github.laxika.magicalvibes.model.effect.Subjects.attachedAtTrigger;
import static com.github.laxika.magicalvibes.model.effect.Subjects.chosenPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.chosenPlayers;
import static com.github.laxika.magicalvibes.model.effect.Subjects.controlledBy;
import static com.github.laxika.magicalvibes.model.effect.Subjects.controllerOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.defendingPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.eachOpponent;
import static com.github.laxika.magicalvibes.model.effect.Subjects.eachPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.except;
import static com.github.laxika.magicalvibes.model.effect.Subjects.playersDealtDamageThisResolution;
import static com.github.laxika.magicalvibes.model.effect.Subjects.subgameWinners;
import static com.github.laxika.magicalvibes.model.effect.Subjects.enchantedPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.matching;
import static com.github.laxika.magicalvibes.model.effect.Subjects.named;
import static com.github.laxika.magicalvibes.model.effect.Subjects.opponentsOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.ownerOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.exiledThisResolution;
import static com.github.laxika.magicalvibes.model.effect.Subjects.departedThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetDeclaredElsewhere;
import static com.github.laxika.magicalvibes.model.effect.Subjects.oneOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.returned;
import static com.github.laxika.magicalvibes.model.effect.Subjects.returnedThisResolution;
import static com.github.laxika.magicalvibes.model.effect.Subjects.returnedThisResolutionOrSource;
import static com.github.laxika.magicalvibes.model.effect.Subjects.source;
import static com.github.laxika.magicalvibes.model.effect.Subjects.otherCreaturesSharing;
import static com.github.laxika.magicalvibes.model.effect.Subjects.otherPermanentsSharing;
import static com.github.laxika.magicalvibes.model.effect.Subjects.target;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayerDeclaredElsewhere;
import static com.github.laxika.magicalvibes.model.effect.Subjects.targetSpell;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggering;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringAll;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringOrSource;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringCard;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringPlayer;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringSpell;
import static com.github.laxika.magicalvibes.model.effect.Subjects.attachedCreature;
import static com.github.laxika.magicalvibes.model.effect.Subjects.lastAttachedCreature;
import static com.github.laxika.magicalvibes.model.effect.Subjects.lastAttachedCreatureThatLeft;
import static com.github.laxika.magicalvibes.model.effect.Subjects.bandmatesOf;
import static com.github.laxika.magicalvibes.model.effect.Subjects.pairedWith;
import static com.github.laxika.magicalvibes.model.effect.Subjects.topCardsOfGraveyard;
import static com.github.laxika.magicalvibes.model.effect.Subjects.createdThisResolution;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringAttackers;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringSpellTargets;
import static com.github.laxika.magicalvibes.model.effect.Subjects.withCreaturesSharingAColor;
import static com.github.laxika.magicalvibes.model.effect.Subjects.you;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Every subject variant resolved against a real game: while the object is on the battlefield, and after it left
 * (last-known information, CR 608.2h; nothing done to what left).
 */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, Shock.class, Pacifism.class, RuneclawBear.class, Bonesplitter.class, CurseOfStalkedPrey.class})
class SubjectResolutionServiceTest extends BaseCardTest {

    private static final CardEffect EFFECT = new DrawCardEffect(1);

    private SubjectResolutionService subjects;

    @BeforeEach
    void setUpService() {
        subjects = GameTestEngineContext.get().getBean(SubjectResolutionService.class);
        harness.forceActivePlayer(player1);
    }

    /** An ability of player 1's that targets {@code card} in a graveyard. */
    private StackEntry entryTargetingCard(Card card) {
        StackEntry entry = entry(player1, null, null);
        entry.setTargetCardIds(List.of(card.getId()));
        return entry;
    }

    private StackEntry entry(Player controller, UUID targetId, UUID sourcePermanentId) {
        Card card = sourcePermanentId == null ? new GrizzlyBears()
                : gqs.findPermanentById(gd, sourcePermanentId).getCard();
        StackEntry entry = TestStackDoor.triggered(card, controller.getId(), "Test ability", List.of(EFFECT),
                targetId, sourcePermanentId);
        gd.stack.add(entry);
        return entry;
    }

    private List<Permanent> permanents(StackEntry entry, PermanentSubject subject) {
        return subjects.permanents(gd, entry, EFFECT, subject);
    }

    private List<UUID> players(StackEntry entry, PlayerSubject subject) {
        return subjects.players(gd, entry, EFFECT, subject);
    }

    private void leaveBattlefield(Permanent permanent) {
        harness.departures().toGraveyard(gd, permanent);
    }

    private Permanent attach(Player controller, Card aura, Permanent host) {
        Permanent attachment = addCreatureReady(controller, aura);
        attachment.setAttachedTo(host.getId());
        return attachment;
    }

    @Nested
    @DisplayName("blockersOf(blocked, filter)")
    class BlockersOf {

        private Permanent attacker(Player controller) {
            Permanent attacker = addCreatureReady(controller, new GrizzlyBears());
            attacker.setAttacking(true);
            return attacker;
        }

        private Permanent blocker(Player controller, Permanent blocked) {
            Permanent blocker = addCreatureReady(controller, new GrizzlyBears());
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(blocked.getId());
            return blocker;
        }

        @Test
        @DisplayName("Names each matching creature blocking one of the named permanents, and no other")
        void blockersOfTheNamedPermanents() {
            Permanent blockedAttacker = attacker(player2);
            Permanent otherAttacker = attacker(player2);
            Permanent ownBlocker = blocker(player1, blockedAttacker);
            Permanent opponentsBlocker = blocker(player2, blockedAttacker);
            Permanent otherBlocker = blocker(player1, otherAttacker);
            Permanent bystander = addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, blockedAttacker.getId(), null), Subjects.blockersOf(target(),
                    new PermanentControlledBySourceControllerPredicate())))
                    .containsExactly(ownBlocker)
                    .doesNotContain(opponentsBlocker, otherBlocker, bystander);
        }

        @Test
        @DisplayName("Names nothing once the blocked permanent left the battlefield")
        void nothingOnceTheBlockedPermanentLeft() {
            Permanent blockedAttacker = attacker(player2);
            blocker(player1, blockedAttacker);
            StackEntry entry = entry(player1, blockedAttacker.getId(), null);
            leaveBattlefield(blockedAttacker);

            assertThat(permanents(entry, Subjects.blockersOf(target(), new PermanentTruePredicate()))).isEmpty();
        }

        @Test
        @DisplayName("Is narrowed by an effect's own filter")
        void narrowedByAFilter() {
            Permanent blockedAttacker = attacker(player2);
            Permanent ownBlocker = blocker(player1, blockedAttacker);
            Permanent opponentsBlocker = blocker(player2, blockedAttacker);

            assertThat(permanents(entry(player1, blockedAttacker.getId(), null), Subjects.narrowed(
                    Subjects.blockersOf(target(), new PermanentTruePredicate()),
                    new PermanentControlledBySourceControllerPredicate())))
                    .containsExactly(ownBlocker)
                    .doesNotContain(opponentsBlocker);
        }
    }

    @Nested
    @DisplayName("blockedBy(blockers, filter)")
    class BlockedBy {

        private Permanent attacker(Player controller) {
            Permanent attacker = addCreatureReady(controller, new GrizzlyBears());
            attacker.setAttacking(true);
            return attacker;
        }

        @Test
        @DisplayName("Names each matching creature a named permanent is blocking, and no other")
        void creaturesTheNamedPermanentBlocks() {
            Permanent blockedAttacker = attacker(player1);
            Permanent otherAttacker = attacker(player1);
            Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(blockedAttacker.getId());

            assertThat(permanents(entry(player1, blocker.getId(), null),
                    Subjects.blockedBy(target(), new PermanentIsCreaturePredicate())))
                    .containsExactly(blockedAttacker)
                    .doesNotContain(otherAttacker, blocker);
        }

        @Test
        @DisplayName("Names nothing for a named permanent that is not blocking")
        void nothingForANonBlocker() {
            Permanent attacker = attacker(player1);
            Permanent bystander = addCreatureReady(player2, new GrizzlyBears());

            assertThat(permanents(entry(player1, bystander.getId(), null),
                    Subjects.blockedBy(target(), new PermanentTruePredicate()))).isEmpty();
            assertThat(permanents(entry(player1, attacker.getId(), null),
                    Subjects.blockedBy(target(), new PermanentTruePredicate()))).isEmpty();
        }

        @Test
        @DisplayName("Joined with blockersOf, names both sides of the named creature's blocks once each")
        void bothSidesOfTheBlock() {
            Permanent attacker = attacker(player1);
            Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(attacker.getId());

            assertThat(permanents(entry(player1, attacker.getId(), null), Subjects.allOf(
                    Subjects.blockersOf(target(), new PermanentIsCreaturePredicate()),
                    Subjects.blockedBy(target(), new PermanentIsCreaturePredicate()))))
                    .containsExactly(blocker);
            assertThat(permanents(entry(player1, blocker.getId(), null), Subjects.allOf(
                    Subjects.blockersOf(target(), new PermanentIsCreaturePredicate()),
                    Subjects.blockedBy(target(), new PermanentIsCreaturePredicate()))))
                    .containsExactly(attacker);
        }
    }

    @Nested
    @DisplayName("attachmentsOf(permanents, filter)")
    class AttachmentsOf {

        @Test
        @DisplayName("Names the matching permanents attached to a named permanent on the battlefield")
        void attachmentsOfALiveHost() {
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            Permanent equipment = attach(player2, new Bonesplitter(), host);
            Permanent aura = attach(player1, new Pacifism(), host);
            StackEntry entry = entry(player1, host.getId(), null);

            assertThat(permanents(entry, Subjects.attachmentsOf(target(), new PermanentTruePredicate())))
                    .containsExactlyInAnyOrder(equipment, aura);
            assertThat(permanents(entry, Subjects.attachmentsOf(target(),
                    new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)))).containsExactly(equipment);
        }

        @Test
        @DisplayName("Names what was attached to a named permanent an earlier step removed, as its departure recorded")
        void attachmentsOfAHostAStepRemoved() {
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            Permanent equipment = attach(player2, new Bonesplitter(), host);
            Permanent aura = attach(player1, new Pacifism(), host);
            Permanent otherEquipment = addCreatureReady(player2, new Bonesplitter());
            StackEntry entry = entry(player1, host.getId(), null);
            leaveBattlefield(host);
            equipment.setAttachedTo(null);
            entry.recordDestroyDepartures(List.of(new com.github.laxika.magicalvibes.model.DepartureResult(
                    host.getId(), Zone.GRAVEYARD, player2.getId(), null, null, null, true, false, player2.getId(),
                    Set.of(), Set.of(), null, new com.github.laxika.magicalvibes.model.rules.DepartedAttachments(
                            List.of(aura.getCard().getId()), List.of(equipment.getId())))));

            assertThat(permanents(entry, Subjects.attachmentsOf(target(),
                    new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT))))
                    .containsExactly(equipment)
                    .doesNotContain(otherEquipment);
            assertThat(permanents(entry, Subjects.attachmentsOf(target(), new PermanentTruePredicate())))
                    .containsExactlyInAnyOrder(equipment, aura);
        }

        @Test
        @DisplayName("Names the Equipment that was attached to the permanent sacrificed for the cost")
        void attachmentsOfTheSacrificedPermanent() {
            Permanent sacrificed = addCreatureReady(player1, new GrizzlyBears());
            Permanent equipment = attach(player2, new Bonesplitter(), sacrificed);
            addCreatureReady(player1, new Bonesplitter());
            StackEntry entry = entry(player1, null, null);
            entry.setSacrificedPermanentSnapshot(new Permanent(sacrificed));
            entry.setSacrificedAttachedEquipmentIds(List.of(equipment.getId()));
            leaveBattlefield(sacrificed);
            equipment.setAttachedTo(null);

            assertThat(permanents(entry, Subjects.attachmentsOf(Subjects.paidAsCost(),
                    new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)))).containsExactly(equipment);
        }

        @Test
        @DisplayName("Names nothing for a named permanent that left with no departure recorded by this resolution")
        void nothingForAHostThatLeftBeforeTheResolution() {
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            attach(player2, new Bonesplitter(), host);
            StackEntry entry = entry(player1, host.getId(), null);
            leaveBattlefield(host);

            assertThat(permanents(entry, Subjects.attachmentsOf(target(), new PermanentTruePredicate()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("attachedTo(attachments, filter)")
    class AttachedTo {

        @Test
        @DisplayName("Names the permanent a named Aura is attached to while it matches the filter")
        void hostOfTheNamedAttachment() {
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            Permanent aura = attach(player1, new Pacifism(), host);
            StackEntry entry = entry(player1, aura.getId(), null);

            assertThat(permanents(entry, Subjects.attachedTo(target(), new PermanentIsCreaturePredicate())))
                    .containsExactly(host);
            assertThat(permanents(entry, Subjects.attachedTo(target(), new PermanentIsLandPredicate()))).isEmpty();
        }

        @Test
        @DisplayName("Names what a named attachment that left was attached to as it last existed")
        void hostOfADepartedAttachment() {
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            Permanent equipment = attach(player2, new Bonesplitter(), host);
            StackEntry entry = entry(player1, equipment.getId(), null);
            leaveBattlefield(equipment);

            assertThat(permanents(entry, Subjects.attachedTo(target(), new PermanentTruePredicate())))
                    .containsExactly(host);
        }

        @Test
        @DisplayName("Names nothing for an unattached permanent or a host that left")
        void nothingWithoutAHostOnTheBattlefield() {
            Permanent unattached = addCreatureReady(player2, new Bonesplitter());
            Permanent host = addCreatureReady(player2, new GrizzlyBears());
            Permanent equipment = attach(player2, new Bonesplitter(), host);
            StackEntry hostLeft = entry(player1, equipment.getId(), null);
            leaveBattlefield(host);

            assertThat(permanents(entry(player1, unattached.getId(), null),
                    Subjects.attachedTo(target(), new PermanentTruePredicate()))).isEmpty();
            assertThat(permanents(hostLeft, Subjects.attachedTo(target(), new PermanentTruePredicate()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("attachedToPlayers(players, filter)")
    class AttachedToPlayers {

        @Test
        @DisplayName("Names each matching permanent attached to one of the players, whoever controls it")
        void attachedToTheNamedPlayers() {
            Permanent onOpponent = harness.addToBattlefieldAndReturn(player1, new CurseOfStalkedPrey());
            onOpponent.setAttachedTo(player2.getId());
            Permanent opponentsOwn = harness.addToBattlefieldAndReturn(player2, new CurseOfStalkedPrey());
            opponentsOwn.setAttachedTo(player2.getId());
            Permanent onYou = harness.addToBattlefieldAndReturn(player2, new CurseOfStalkedPrey());
            onYou.setAttachedTo(player1.getId());
            Permanent creatureAura = attach(player1, new Pacifism(), addCreatureReady(player2, new GrizzlyBears()));

            assertThat(permanents(entry(player1, null, null), Subjects.attachedToPlayers(eachOpponent(),
                    new PermanentHasSubtypePredicate(CardSubtype.CURSE))))
                    .containsExactlyInAnyOrder(onOpponent, opponentsOwn)
                    .doesNotContain(onYou, creatureAura);
        }

        @Test
        @DisplayName("Binds a same-name card filter to the names of what it names as the effect applies")
        void bindsSameNameFilter() {
            Permanent onOpponent = harness.addToBattlefieldAndReturn(player1, new CurseOfStalkedPrey());
            onOpponent.setAttachedTo(player2.getId());
            StackEntry entry = entry(player1, null, null);
            CardPredicate sameName = new CardSharesNameWithPermanentsPredicate(Subjects.attachedToPlayers(
                    eachOpponent(), new PermanentHasSubtypePredicate(CardSubtype.CURSE)));
            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            CardPredicate bound = subjects.bindCardSubjects(gd, entry, EFFECT, sameName);

            assertThat(predicates.matchesCardPredicate(new CurseOfStalkedPrey(), bound, null, gd, player1.getId()))
                    .isTrue();
            assertThat(predicates.matchesCardPredicate(new Pacifism(), bound, null, gd, player1.getId())).isFalse();
            onOpponent.setAttachedTo(player1.getId());
            assertThat(predicates.matchesCardPredicate(new CurseOfStalkedPrey(),
                    subjects.bindCardSubjects(gd, entry, EFFECT, sameName), null, gd, player1.getId())).isFalse();
        }

        @Test
        @DisplayName("A search for each permanent's name looks for one card per permanent, none for a face-down one")
        void sameNameAsEachPermanent() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player1, new HillGiant()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
            harness.addToBattlefield(player2, new RuneclawBear());
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
            CardPredicate bears = new CardNamedPredicate("Grizzly Bears");
            var each = new SearchParts.SameNameAsEach(
                    Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()), true);

            assertThat(subjects.sameNameAsEach(gd, entry(player1, null, null), EFFECT, each, null))
                    .containsExactly(bears, bears);
            assertThat(subjects.sameNameAsEach(gd, entry(player1, null, null), EFFECT, each, creature))
                    .containsExactly(new CardAllOfPredicate(List.of(creature, bears)),
                            new CardAllOfPredicate(List.of(creature, bears)));
        }

        @Test
        @DisplayName("Binds a shared-creature-type filter to the named permanent's creature types, for cards and permanents")
        void bindsSharedCreatureTypeFilter() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent runeclaw = addCreatureReady(player1, new RuneclawBear());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, bears.getId(), null);
            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            CardPredicate cards = subjects.bindCardSubjects(gd, entry, EFFECT,
                    new com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate(
                            Subjects.target()));
            PermanentPredicate permanents = subjects.bindPermanentSubjects(gd, entry, EFFECT,
                    new com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithPermanentsPredicate(
                            Subjects.target()));

            assertThat(predicates.matchesCardPredicate(new RuneclawBear(), cards, null, gd, player1.getId())).isTrue();
            assertThat(predicates.matchesCardPredicate(new HillGiant(), cards, null, gd, player1.getId())).isFalse();
            assertThat(predicates.matchesPermanentPredicate(gd, runeclaw, permanents)).isTrue();
            assertThat(predicates.matchesPermanentPredicate(gd, giant, permanents)).isFalse();
        }

        @Test
        @DisplayName("Binds a shared-card-type permanent filter to the named permanent's card types")
        void bindsSharedCardTypePermanentFilter() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            StackEntry entry = entry(player1, bears.getId(), null);
            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            PermanentPredicate bound = subjects.bindPermanentSubjects(gd, entry, EFFECT,
                    new com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithPermanentsPredicate(
                            Subjects.target()));

            assertThat(predicates.matchesPermanentPredicate(gd, giant, bound)).isTrue();
            assertThat(predicates.matchesPermanentPredicate(gd, forest, bound)).isFalse();
        }

        @Test
        @DisplayName("Binds a shared-color permanent filter to the named permanent's colors, a colorless one sharing none")
        void bindsSharedColorPermanentFilter() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent otherGreen = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);
            var shared = new com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithPermanentsPredicate(
                    Subjects.target());

            PermanentPredicate withBears = subjects.bindPermanentSubjects(gd, entry(player1, bears.getId(), null),
                    EFFECT, shared);
            PermanentPredicate withForest = subjects.bindPermanentSubjects(gd, entry(player1, forest.getId(), null),
                    EFFECT, shared);

            assertThat(predicates.matchesPermanentPredicate(gd, otherGreen, withBears)).isTrue();
            assertThat(predicates.matchesPermanentPredicate(gd, giant, withBears)).isFalse();
            assertThat(predicates.matchesPermanentPredicate(gd, forest, withForest)).isFalse();
        }

        @Test
        @DisplayName("Binds a shared-card-type filter over the triggering cards to a discarded card's last-known types once it left its graveyard")
        void bindsSharedCardTypeFilterToTriggeringCardsThatLeft() {
            // The discarded creature card was exiled instead of reaching the graveyard (Rest in Peace).
            Card discarded = new GrizzlyBears();
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCards(List.of(discarded));
            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            CardPredicate bound = subjects.bindCardSubjects(gd, entry, EFFECT,
                    new com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithCardsPredicate(
                            Subjects.triggeringCards()));

            assertThat(predicates.matchesCardPredicate(new HillGiant(), bound, null, gd, player1.getId())).isTrue();
            assertThat(predicates.matchesCardPredicate(new Forest(), bound, null, gd, player1.getId())).isFalse();
        }
    }

    @Nested
    @DisplayName("cardsInYourHand(filter) with a greatest-mana-value-among filter")
    class GreatestManaValueAmongCards {

        private CardSubject greatestCreatureCards() {
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);
            return Subjects.cardsInYourHand(new CardAllOfPredicate(List.of(creature,
                    new CardHasGreatestAmongCardsPredicate(Stat.MANA_VALUE, Subjects.cardsInYourHand(creature)))));
        }

        @Test
        @DisplayName("Names only the creature card with the greatest mana value, a noncreature card not compared")
        void namesTheGreatest() {
            Card giant = new HillGiant();
            harness.setHand(player1, List.of(new GrizzlyBears(), giant, new Forest()));

            assertThat(subjects.cards(gd, entry(player1, null, null), EFFECT, greatestCreatureCards()))
                    .containsExactly(giant);
        }

        @Test
        @DisplayName("Names every creature card tied for the greatest mana value")
        void namesEachTiedCard() {
            Card first = new GrizzlyBears();
            Card second = new RuneclawBear();
            harness.setHand(player1, List.of(first, second, new Forest()));

            assertThat(subjects.cards(gd, entry(player1, null, null), EFFECT, greatestCreatureCards()))
                    .containsExactlyInAnyOrder(first, second);
        }

        @Test
        @DisplayName("Names nothing when the cards it compares among are none")
        void namesNothingWithoutCreatureCards() {
            harness.setHand(player1, List.of(new Forest()));

            assertThat(subjects.cards(gd, entry(player1, null, null), EFFECT, greatestCreatureCards())).isEmpty();
        }
    }

    @Nested
    @DisplayName("topOf(cards, count)")
    class TopOfCards {

        @Test
        @DisplayName("Names the first cards, all of them when there are fewer")
        void namesTheFirstCards() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            Card third = new Forest();
            harness.setHand(player1, List.of(first, second, third));
            StackEntry entry = entry(player1, null, null);
            CardSubject hand = Subjects.cardsInYourHand(null);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topOf(hand, 2))).containsExactly(first, second);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topOf(hand, 5))).containsExactly(first, second, third);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.except(hand, Subjects.topOf(hand, 1))))
                    .containsExactly(second, third);
        }
    }

    @Nested
    @DisplayName("allOf(cards...)")
    class AllOfCards {

        @Test
        @DisplayName("Names the cards of each subject in its zone, in the subjects' order")
        void namesTheCardsOfEachSubject() {
            Card inGraveyard = new GrizzlyBears();
            Card inHand = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(inGraveyard));
            harness.setHand(player1, List.of(inHand));
            StackEntry entry = entry(player1, null, null);

            List<SubjectResolutionService.LocatedCard> located = subjects.locatedCards(gd, entry, EFFECT,
                    Subjects.allOf(Subjects.cardsInYourGraveyard(null), Subjects.cardsInYourHand(null)));

            assertThat(located).extracting(SubjectResolutionService.LocatedCard::card)
                    .containsExactly(inGraveyard, inHand);
            assertThat(located).extracting(SubjectResolutionService.LocatedCard::zone)
                    .containsExactly(Zone.GRAVEYARD, Zone.HAND);
        }

        @Test
        @DisplayName("Names a card two subjects name only once")
        void namesACardOnce() {
            Card card = new GrizzlyBears();
            harness.setHand(player1, List.of(card));
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.allOf(Subjects.cardsInYourHand(null), Subjects.cardsInHands(Subjects.you(), null))))
                    .containsExactly(card);
        }

        @Test
        @DisplayName("Can't join a target subject")
        void rejectsATarget() {
            assertThatThrownBy(() -> Subjects.allOf(Subjects.cardsInYourHand(null),
                    Subjects.targetExiledCard(null)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("cardsInYourHand(filter) with a filter naming the cards another subject names")
    class AmongCards {

        @Test
        @DisplayName("Binds to the cards the subject names, by identity: another copy with the same name is not one of them")
        void bindsToTheNamedCards() {
            Card named = new GrizzlyBears();
            Card other = new GrizzlyBears();
            harness.setHand(player1, List.of(named, other));
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.SEEK, StepOutcome.ofObjects(List.of(named.getId()), List.of(player1.getId()),
                    List.of(new MovedCard(named.getId(), named.getId(), Zone.HAND, player1.getId()))));

            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            CardPredicate bound = subjects.bindCardSubjects(gd, entry, EFFECT,
                    new CardIsAmongCardsPredicate(Subjects.cardsThisWay(StepKind.SEEK)));

            assertThat(predicates.matchesCardPredicate(named, bound, null, gd, player1.getId())).isTrue();
            assertThat(predicates.matchesCardPredicate(other, bound, null, gd, player1.getId())).isFalse();
        }

        @Test
        @DisplayName("Matches nothing when the subject names no card")
        void matchesNothingWhenNoCardIsNamed() {
            Card card = new GrizzlyBears();
            harness.setHand(player1, List.of(card));
            StackEntry entry = entry(player1, null, null);

            PredicateEvaluationService predicates =
                    GameTestEngineContext.get().getBean(PredicateEvaluationService.class);

            CardPredicate bound = subjects.bindCardSubjects(gd, entry, EFFECT,
                    new CardIsAmongCardsPredicate(Subjects.cardsThisWay(StepKind.SEEK)));

            assertThat(predicates.matchesCardPredicate(card, bound, null, gd, player1.getId())).isFalse();
        }
    }

    @Nested
    @DisplayName("sacrificedAsCost()")
    class SacrificedAsCost {

        @Test
        @DisplayName("Names the cards the cost's sacrificed permanents became in a graveyard, in that graveyard stay")
        void namesTheSacrificedCardsInTheirGraveyardStay() {
            Card first = new GrizzlyBears();
            Card second = new HillGiant();
            harness.setGraveyard(player1, List.of(first, second));
            StackEntry entry = entry(player1, null, null);
            entry.setSacrificedCardIds(List.of(first.getId(), second.getId()));
            entry.setSacrificedCardGraveyardVersions(java.util.Map.of(
                    first.getId(), gd.graveyardEntryVersion(first.getId()),
                    second.getId(), gd.graveyardEntryVersion(second.getId()) - 1));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.sacrificedAsCost())).containsExactly(first);
        }

        @Test
        @DisplayName("Names nothing for a sacrificed card that is no longer in a graveyard")
        void namesNothingOutsideTheGraveyard() {
            Card card = new GrizzlyBears();
            harness.setHand(player1, List.of(card));
            StackEntry entry = entry(player1, null, null);
            entry.setSacrificedCardIds(List.of(card.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.sacrificedAsCost())).isEmpty();
        }
    }

    @Nested
    @DisplayName("source()")
    class Source {

        @Test
        @DisplayName("Is the entry's source permanent while it is on the battlefield")
        void liveSource() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, null, bears.getId()), source())).containsExactly(bears);
        }

        @Test
        @DisplayName("Names nothing to act on once the source left, but keeps its id for last-known reads")
        void sourceThatLeft() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());
            leaveBattlefield(bears);

            assertThat(permanents(entry, source())).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, source())).containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Is never the entry's target when the entry has no source permanent")
        void noSourceIsNotTheTarget() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getId(), null), source())).isEmpty();
        }
    }

    @Nested
    @DisplayName("target()")
    class Target {

        @Test
        @DisplayName("Is the targeted permanent, and no player target")
        void targetedPermanent() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getId(), null), target())).containsExactly(bears);
            assertThat(permanents(entry(player1, player2.getId(), null), target())).isEmpty();
        }

        @Test
        @DisplayName("Names nothing once the target left the battlefield")
        void targetThatLeft() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, bears.getId(), null);
            leaveBattlefield(bears);

            assertThat(permanents(entry, target())).isEmpty();
        }

        @Test
        @DisplayName("Declares a target; a target read inside controllerOf does not")
        void onlyTheTargetVariantDeclaresATarget() {
            assertThat(target().declaresTarget()).isTrue();
            assertThat(targetPlayer().declaresTarget()).isTrue();
            assertThat(controllerOf(target()).declaresTarget()).isFalse();
            assertThat(attached().declaresTarget()).isFalse();
        }
    }

    @Nested
    @DisplayName("allTargets()")
    class AllTargets {

        @Test
        @DisplayName("Is every permanent target of the entry, whichever group, and no player target")
        void everyPermanentTarget() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Test ability",
                    List.of(EFFECT), null, List.of(bears.getId(), player2.getId(), giant.getId()));
            gd.stack.add(entry);

            assertThat(permanents(entry, allTargets())).containsExactly(bears, giant);
            assertThat(allTargets().declaresTarget()).isTrue();
        }

        @Test
        @DisplayName("Is the entry's lone target when it records no target list")
        void loneTarget() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getId(), null), allTargets())).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("namesPlayer(gameData, source, controller, player, controllerOf(attached()))")
    class StaticEnchantedPermanentController {

        @Test
        @DisplayName("Names the enchanted permanent's controller, not the Aura's")
        void enchantedPermanentController() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            PlayerSubject subject = Subjects.controllerOf(attached());

            assertThat(SubjectResolutionService.namesPlayer(gd, pacifism, player1.getId(), player2.getId(), subject))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, pacifism, player1.getId(), player1.getId(), subject))
                    .isFalse();
        }

        @Test
        @DisplayName("Names nobody while the source is attached to nothing")
        void unattached() {
            Permanent pacifism = addCreatureReady(player1, new Pacifism());

            assertThat(SubjectResolutionService.namesPlayer(gd, pacifism, player1.getId(), player1.getId(),
                    Subjects.controllerOf(attached()))).isFalse();
        }
    }

    @Nested
    @DisplayName("namesPlayer(gameData, source, controller, player, ownerOf(source()) / controllerOf(source()))")
    class StaticSourceOwnerAndController {

        @Test
        @DisplayName("ownerOf(source()) names the source card's current owner, not its controller")
        void sourceOwner() {
            GrizzlyBears card = new GrizzlyBears();
            card.setOwnerId(player1.getId());
            Permanent bears = addCreatureReady(player2, card);
            PlayerSubject subject = Subjects.ownerOf(source());

            assertThat(SubjectResolutionService.namesPlayer(gd, bears, player2.getId(), player1.getId(), subject))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, bears, player2.getId(), player2.getId(), subject))
                    .isFalse();

            gd.cardOwnerOverrides.put(card.getId(), player2.getId());

            assertThat(SubjectResolutionService.namesPlayer(gd, bears, player2.getId(), player2.getId(), subject))
                    .isTrue();
        }

        @Test
        @DisplayName("ownerOf(source()) names the owner of a stolen token that left, not its last controller")
        void ownerOfATokenThatLeft() {
            GrizzlyBears card = new GrizzlyBears();
            card.setToken(true);
            Permanent token = addCreatureReady(player2, card);
            gd.keepUnderNonOwnersControl(token.getId(), player2.getId(), player1.getId());
            StackEntry entry = entry(player2, null, token.getId());
            leaveBattlefield(token);

            assertThat(players(entry, Subjects.ownerOf(source()))).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("controllerOf(source()) names the ability's controller")
        void sourceController() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            PlayerSubject subject = Subjects.controllerOf(source());

            assertThat(SubjectResolutionService.namesPlayer(bears, player2.getId(), player2.getId(), subject)).isTrue();
            assertThat(SubjectResolutionService.namesPlayer(bears, player2.getId(), player1.getId(), subject)).isFalse();
        }
    }

    @Nested
    @DisplayName("namesPlayer(gameData, source, controller, player, activePlayer() / except(...))")
    class StaticActivePlayerAndExcept {

        @Test
        @DisplayName("activePlayer() names only the player whose turn it is")
        void activePlayer() {
            harness.forceActivePlayer(player2);

            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player2.getId(),
                    Subjects.activePlayer())).isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player1.getId(),
                    Subjects.activePlayer())).isFalse();
        }

        @Test
        @DisplayName("except(eachPlayer(), activePlayer()) names every player but the one whose turn it is")
        void everyPlayerButTheActiveOne() {
            harness.forceActivePlayer(player1);
            PlayerSubject offTurn = Subjects.except(Subjects.eachPlayer(), Subjects.activePlayer());

            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player2.getId(), offTurn))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player1.getId(), offTurn))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("namesPlayer(gameData, source, controller, player, player(id) / allOf(...))")
    class StaticFixedPlayers {

        @Test
        @DisplayName("player(id) names that player only, whoever controls the ability")
        void fixedPlayer() {
            PlayerSubject fixed = Subjects.player(player2.getId());

            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player2.getId(), fixed))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, null, player1.getId(), player1.getId(), fixed))
                    .isFalse();
        }

        @Test
        @DisplayName("allOf over fixed players names each of them")
        void unionOfFixedPlayers() {
            PlayerSubject both = Subjects.allOf(Subjects.player(player1.getId()), Subjects.player(player2.getId()));
            PlayerSubject one = Subjects.allOf(Subjects.player(player2.getId()), Subjects.player(player2.getId()));

            assertThat(SubjectResolutionService.namesPlayer(gd, null, player2.getId(), player1.getId(), both))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, null, player2.getId(), player2.getId(), both))
                    .isTrue();
            assertThat(SubjectResolutionService.namesPlayer(gd, null, player2.getId(), player1.getId(), one))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("attached()")
    class Attached {

        @Test
        @DisplayName("Is the permanent the source Aura is attached to")
        void enchantedCreature() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);

            assertThat(permanents(entry(player1, null, pacifism.getId()), attached())).containsExactly(bears);
        }

        @Test
        @DisplayName("Follows the Aura to the creature it enchants now, not the one it enchanted as the ability began")
        void auraMovedAfterActivation() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setSourcePermanentSnapshot(new Permanent(pacifism));

            pacifism.setAttachedTo(giant.getId());

            assertThat(permanents(entry, attached())).containsExactly(giant);
        }

        @Test
        @DisplayName("Is the creature the Aura was attached to as it last existed, once the Aura left")
        void auraThatLeft() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            leaveBattlefield(pacifism);

            assertThat(permanents(entry, attached())).containsExactly(bears);
        }

        @Test
        @DisplayName("Is the creature the Aura was attached to as it last existed, once both left as one event")
        void auraThatLeftTogetherWithItsHost() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            harness.depart(DepartureBatch.moving(List.of(bears, pacifism), Destination.graveyard()));

            assertThat(subjects.permanentIds(gd, entry, EFFECT, attached())).containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Is nothing for an Equipment still on the battlefield but unattached")
        void unattachedEquipment() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent bonesplitter = attach(player1, new Bonesplitter(), bears);
            StackEntry entry = entry(player1, null, bonesplitter.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));

            bonesplitter.setAttachedTo(null);

            assertThat(permanents(entry, attached())).isEmpty();
        }

        @Test
        @DisplayName("Names nothing once the enchanted creature left")
        void hostThatLeft() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            leaveBattlefield(bears);

            assertThat(permanents(entry, attached())).isEmpty();
        }

        @Test
        @DisplayName("Names nothing once the Aura went to the graveyard unattached after its creature left first")
        void auraThatLeftUnattachedAfterItsHost() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));
            leaveBattlefield(bears);
            pacifism.setAttachedTo(null);
            leaveBattlefield(pacifism);

            assertThat(subjects.permanentIds(gd, entry, EFFECT, attached())).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, attachedCreature())).isEmpty();
        }
    }

    @Nested
    @DisplayName("lastAttachedCreatureThatLeft()")
    class LastAttachedCreatureThatLeft {

        @Test
        @DisplayName("Is the creature the Aura was last enchanting once both left")
        void auraThatLeftUnattachedAfterItsHost() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));
            leaveBattlefield(bears);
            pacifism.setAttachedTo(null);
            leaveBattlefield(pacifism);

            assertThat(subjects.permanentIds(gd, entry, EFFECT, lastAttachedCreatureThatLeft()))
                    .containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Is nothing when the Aura fell off a creature that stayed")
        void auraThatFellOffAHostThatStayed() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));
            pacifism.setAttachedTo(null);
            leaveBattlefield(pacifism);

            assertThat(permanents(entry, lastAttachedCreatureThatLeft())).isEmpty();
            assertThat(permanents(entry, lastAttachedCreature())).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("lastAttachedCreature()")
    class LastAttachedCreature {

        @Test
        @DisplayName("Is the creature the Aura is attached to while the Aura is on the battlefield")
        void enchantedCreature() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));

            pacifism.setAttachedTo(giant.getId());

            assertThat(permanents(entry, lastAttachedCreature())).containsExactly(giant);
        }

        @Test
        @DisplayName("Is the creature the Aura was last enchanting once the Aura went to the graveyard unattached after that creature left")
        void auraThatLeftUnattachedAfterItsHost() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));
            leaveBattlefield(bears);
            pacifism.setAttachedTo(null);
            leaveBattlefield(pacifism);

            assertThat(subjects.permanentIds(gd, entry, EFFECT, lastAttachedCreature())).containsExactly(bears.getId());
        }

        @Test
        @DisplayName("Is the creature the Aura was last enchanting when the Aura fell off it and that creature stayed")
        void auraThatFellOffAHostThatStayed() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));
            pacifism.setAttachedTo(null);
            leaveBattlefield(pacifism);

            assertThat(permanents(entry, lastAttachedCreature())).containsExactly(bears);
            assertThat(permanents(entry, attachedCreature())).isEmpty();
        }

        @Test
        @DisplayName("Is the creature the Aura was attached to as it last existed, once the Aura left still attached")
        void auraThatLeftAttached() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(giant));
            leaveBattlefield(pacifism);

            assertThat(permanents(entry, lastAttachedCreature())).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("attachedOrSource()")
    class AttachedOrSource {

        @Test
        @DisplayName("Is the host while the source is attached, and the source itself once it is unattached")
        void hostElseSource() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent bonesplitter = attach(player1, new Bonesplitter(), bears);
            StackEntry entry = entry(player1, null, bonesplitter.getId());

            assertThat(permanents(entry, attachedOrSource())).containsExactly(bears);

            bonesplitter.setAttachedTo(null);

            assertThat(permanents(entry, attachedOrSource())).containsExactly(bonesplitter);
        }

        @Test
        @DisplayName("Is the creature the source was attached to as it last existed, once the source left")
        void sourceThatLeftAttached() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            leaveBattlefield(pacifism);

            assertThat(permanents(entry, attachedOrSource())).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("attachedAtTrigger()")
    class AttachedAtTrigger {

        @Test
        @DisplayName("Is the creature the Aura enchanted when the ability triggered, after the Aura moved, and nothing once it left")
        void hostWhenTriggered() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent pacifism = attach(player1, new Pacifism(), bears);
            StackEntry entry = entry(player1, null, pacifism.getId());
            entry.setAttachedPermanentSnapshot(new Permanent(bears));

            pacifism.setAttachedTo(giant.getId());

            assertThat(permanents(entry, attachedAtTrigger())).containsExactly(bears);

            leaveBattlefield(bears);

            assertThat(permanents(entry, attachedAtTrigger())).isEmpty();
        }

        @Test
        @DisplayName("Is nothing when the entry recorded no host")
        void noRecordedHost() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);

            assertThat(permanents(entry(player1, null, pacifism.getId()), attachedAtTrigger())).isEmpty();
        }
    }

    @Nested
    @DisplayName("triggering()")
    class Triggering {

        @Test
        @DisplayName("Is the permanent the trigger event was about, and nothing once it left")
        void triggeringPermanent() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(bears.getId());

            assertThat(permanents(entry, triggering())).containsExactly(bears);

            leaveBattlefield(bears);

            assertThat(permanents(entry, triggering())).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, triggering())).containsExactly(bears.getId());
        }

        @Test
        @DisplayName("triggeringOrSource() is the recorded permanent, else the source of its own event")
        void triggeringOrSourcePermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry own = entry(player1, null, giant.getId());
            StackEntry about = entry(player1, null, giant.getId());
            about.setTriggeringPermanentId(bears.getId());

            assertThat(permanents(own, triggeringOrSource())).containsExactly(giant);
            assertThat(permanents(about, triggeringOrSource())).containsExactly(bears);
        }

        @Test
        @DisplayName("triggeringAll() is every permanent of a \"one or more\" event, else the one the event was about")
        void triggeringAllPermanents() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry single = entry(player1, null, null);
            single.setTriggeringPermanentId(bears.getId());
            StackEntry group = entry(player1, null, null);
            group.setTriggeringPermanentId(bears.getId());
            group.setTriggeringPermanentIds(List.of(bears.getId(), giant.getId()));

            assertThat(permanents(single, triggeringAll())).containsExactly(bears);
            assertThat(permanents(group, triggeringAll())).containsExactly(bears, giant);

            leaveBattlefield(giant);

            assertThat(permanents(group, triggeringAll())).containsExactly(bears);
            assertThat(subjects.permanentIds(gd, group, EFFECT, triggeringAll()))
                    .containsExactly(bears.getId(), giant.getId());
        }
    }

    @Nested
    @DisplayName("named(id)")
    class Named {

        @Test
        @DisplayName("Is the bound permanent, whatever the entry's source and target, and nothing once it left")
        void boundPermanent() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, giant.getId(), giant.getId());

            assertThat(permanents(entry, named(bears.getId()))).containsExactly(bears);

            leaveBattlefield(bears);

            assertThat(permanents(entry, named(bears.getId()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("player(id)")
    class FixedPlayer {

        @Test
        @DisplayName("Is the one player fixed by id, whoever controls the entry")
        void fixedPlayer() {
            StackEntry entry = entry(player1, null, null);

            assertThat(players(entry, Subjects.player(player2.getId()))).containsExactly(player2.getId());
            assertThat(players(entry, Subjects.player(player1.getId()))).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("Is nobody for a player who isn't in the game")
        void playerNotInTheGame() {
            assertThat(players(entry(player1, null, null), Subjects.player(UUID.randomUUID()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("returned()")
    class Returned {

        @Test
        @DisplayName("Is the permanent the entry's targeted card became")
        void returnedPermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getCard().getId(), null), returned()))
                    .containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("returnedThisResolution()")
    class ReturnedThisResolution {

        @Test
        @DisplayName("Is every permanent the entry recorded as returned that is still on the battlefield")
        void recordedReturns() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.rememberReturnedPermanent(bears.getId());
            entry.rememberReturnedPermanent(giant.getId());

            assertThat(permanents(entry, returnedThisResolution())).containsExactly(bears, giant);

            leaveBattlefield(giant);

            assertThat(permanents(entry, returnedThisResolution())).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("returnedThisResolutionOrSource()")
    class ReturnedThisResolutionOrSource {

        @Test
        @DisplayName("Is the permanent the entry recorded as returned, not the source")
        void recordedReturn() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent returned = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, source.getId());
            entry.rememberReturnedPermanent(returned.getId());

            assertThat(permanents(entry, returnedThisResolutionOrSource())).containsExactly(returned);
            assertThat(subjects.permanentIds(gd, entry, EFFECT, returnedThisResolutionOrSource()))
                    .containsExactly(returned.getId());
        }

        @Test
        @DisplayName("Is the source when nothing returned; a verb on permanents finds it only while it is there")
        void sourceWhenNothingReturned() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(permanents(entry, returnedThisResolutionOrSource())).containsExactly(source);

            leaveBattlefield(source);

            assertThat(permanents(entry, returnedThisResolutionOrSource())).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, returnedThisResolutionOrSource()))
                    .containsExactly(source.getId());
        }
    }

    @Nested
    @DisplayName("exiledThisResolution()")
    class ExiledThisResolution {

        @Test
        @DisplayName("Names no permanent on the battlefield, only the id of the entry's target as it left")
        void namesTheExiledTargetsId() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, bears.getId(), null);
            harness.getPermanentRemovalService().removePermanentToExile(gd, bears);

            assertThat(permanents(entry, exiledThisResolution())).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, exiledThisResolution()))
                    .containsExactly(bears.getId());
        }
    }

    @Nested
    @DisplayName("flippedFor(heads)")
    class FlippedFor {

        @Test
        @DisplayName("Names the permanents the last flip's coins came up heads or tails for, only those still there")
        void recordedFlips() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent other = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.FLIP, StepOutcome.ofFlips(1, List.of(player1.getId()), List.of(
                    new StepOutcome.Flip(bears.getId(), false),
                    new StepOutcome.Flip(giant.getId(), false),
                    new StepOutcome.Flip(other.getId(), true))));
            leaveBattlefield(giant);

            assertThat(permanents(entry, Subjects.flippedFor(false))).containsExactly(bears);
            assertThat(permanents(entry, Subjects.flippedFor(true))).containsExactly(other);
            assertThat(permanents(entry(player1, null, null), Subjects.flippedFor(false))).isEmpty();
            assertThat(Subjects.flippedFor(false).declaresTarget()).isFalse();
        }
    }

    @Nested
    @DisplayName("nthChosenByEach(position)")
    class NthChosenByEach {

        @Test
        @DisplayName("Names each chooser's choice at that place in the order they chose, only those still there")
        void eachChoosersNthChoice() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent opponentBears = addCreatureReady(player2, new GrizzlyBears());
            Permanent opponentGiant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofChoices(List.of(
                    new StepOutcome.Choice(player1.getId(), giant.getId()),
                    new StepOutcome.Choice(player1.getId(), bears.getId()),
                    new StepOutcome.Choice(player2.getId(), opponentBears.getId()),
                    new StepOutcome.Choice(player2.getId(), opponentGiant.getId())),
                    List.of(player1.getId(), player2.getId())));

            assertThat(permanents(entry, Subjects.nthChosenByEach(1))).containsExactly(giant, opponentBears);
            assertThat(permanents(entry, Subjects.nthChosenByEach(2))).containsExactly(bears, opponentGiant);

            leaveBattlefield(opponentGiant);

            assertThat(permanents(entry, Subjects.nthChosenByEach(2))).containsExactly(bears);
        }

        @Test
        @DisplayName("Names nothing for a chooser who chose fewer, and reads one player's lone choice as theirs")
        void fewerChoicesAndALoneChooser() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(bears.getId(), giant.getId()),
                    List.of(player1.getId())));

            assertThat(permanents(entry, Subjects.nthChosenByEach(2))).containsExactly(giant);
            assertThat(permanents(entry, Subjects.nthChosenByEach(3))).isEmpty();
            assertThat(permanents(entry(player1, null, null), Subjects.nthChosenByEach(1))).isEmpty();
            assertThat(Subjects.nthChosenByEach(1).declaresTarget()).isFalse();
            assertThatThrownBy(() -> Subjects.nthChosenByEach(0)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("departedThisWay(kind)")
    class DepartedThisWay {

        @Test
        @DisplayName("Names the recorded permanents that left the battlefield, none still there, and duplicates each as it last was")
        void recordedDepartures() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DESTROY, StepOutcome.ofObjects(List.of(bears.getId(), giant.getId()),
                    List.of(player2.getId())));
            leaveBattlefield(bears);

            assertThat(permanents(entry, departedThisWay(StepKind.DESTROY))).isEmpty();
            assertThat(subjects.permanentIds(gd, entry, EFFECT, departedThisWay(StepKind.DESTROY)))
                    .containsExactly(bears.getId());
            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, departedThisWay(StepKind.DESTROY)))
                    .extracting(Card::getName)
                    .containsExactly("Grizzly Bears");
        }

        @Test
        @DisplayName("controllerOf names who controlled each permanent a shuffle step moved, as it last existed")
        void controllersOfShuffledPermanents() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.SHUFFLE_INTO_LIBRARY, StepOutcome.ofObjects(List.of(bears.getId()),
                    List.of(player2.getId())));
            leaveBattlefield(bears);

            assertThat(players(entry, controllerOf(departedThisWay(StepKind.SHUFFLE_INTO_LIBRARY))))
                    .containsExactly(player2.getId());
        }

        @Test
        @DisplayName("controllerOf names who controlled each permanent a destroy step destroyed, from its departure")
        void controllersOfDestroyedPermanentsFromTheirDepartures() {
            UUID destroyedId = UUID.randomUUID();
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DESTROY, StepOutcome.ofObjects(List.of(destroyedId), List.of(player2.getId())));
            entry.recordDestroyDepartures(List.of(new com.github.laxika.magicalvibes.model.DepartureResult(destroyedId,
                    Zone.GRAVEYARD, player2.getId(), null, null, null, true, false, player2.getId())));

            assertThat(players(entry, controllerOf(departedThisWay(StepKind.DESTROY))))
                    .containsExactly(player2.getId());
            assertThat(subjects.controllerOf(gd, entry, EFFECT, destroyedId)).isEqualTo(player2.getId());
        }

        @Test
        @DisplayName("Is only for a step that moves permanents off the battlefield, and declares no target")
        void onlyRemovalSteps() {
            assertThat(departedThisWay(StepKind.RETURN).declaresTarget()).isFalse();
            assertThat(departedThisWay(StepKind.SHUFFLE_INTO_LIBRARY).declaresTarget()).isFalse();
            assertThatThrownBy(() -> departedThisWay(StepKind.DEAL_DAMAGE))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("targetDeclaredElsewhere()")
    class TargetDeclaredElsewhere {

        @Test
        @DisplayName("Is the entry's target without declaring one, and duplicates it as it last was once it left")
        void readsTheTargetWithoutDeclaring() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, bears.getId(), null);

            assertThat(targetDeclaredElsewhere().declaresTarget()).isFalse();
            assertThat(permanents(entry, targetDeclaredElsewhere())).containsExactly(bears);

            entry.rememberLastKnownPermanentCard(bears.getId(), bears.getCard());
            leaveBattlefield(bears);

            assertThat(permanents(entry, targetDeclaredElsewhere())).isEmpty();
            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, targetDeclaredElsewhere()))
                    .extracting(Card::getName)
                    .containsExactly("Grizzly Bears");
        }
    }

    @Nested
    @DisplayName("attachedCreature()")
    class AttachedCreature {

        @Test
        @DisplayName("Is the creature the source Aura is attached to")
        void enchantedCreature() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);

            assertThat(permanents(entry(player1, null, pacifism.getId()), attachedCreature())).containsExactly(bears);
        }

        @Test
        @DisplayName("Names a host that is not a creature only as \"enchanted permanent\", not as \"enchanted creature\"")
        void noncreatureHost() {
            Permanent forest = addCreatureReady(player2, new Forest());
            Permanent pacifism = attach(player1, new Pacifism(), forest);
            StackEntry entry = entry(player1, null, pacifism.getId());

            assertThat(permanents(entry, attachedCreature())).isEmpty();
            assertThat(permanents(entry, attached())).containsExactly(forest);
        }
    }

    @Nested
    @DisplayName("triggeringAttackers()")
    class TriggeringAttackers {

        @Test
        @DisplayName("Is every attacker the entry recorded as the ability triggered, those still on the battlefield")
        void recordedAttackers() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setAttackingPermanentSnapshots(List.of(new Permanent(bears), new Permanent(giant)));

            assertThat(permanents(entry, triggeringAttackers())).containsExactly(bears, giant);
            assertThat(triggeringAttackers().declaresTarget()).isFalse();

            leaveBattlefield(giant);

            assertThat(permanents(entry, triggeringAttackers())).containsExactly(bears);
        }

        @Test
        @DisplayName("With a filter, is only the recorded attackers that match it as it resolves")
        void filteredAttackers() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            bears.setAttacking(true);
            StackEntry entry = entry(player1, null, null);
            entry.setAttackingPermanentSnapshots(List.of(new Permanent(bears), new Permanent(giant)));

            assertThat(permanents(entry, triggeringAttackers(new PermanentIsAttackingPredicate())))
                    .containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("triggeringSpellTargets()")
    class TriggeringSpellTargets {

        @Test
        @DisplayName("Is the targets of the triggering spell as it is on the stack")
        void spellOnTheStack() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry spell = entry(player1, giant.getId(), null);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCardId(spell.getTargetableId());
            entry.setTriggeringSpellTargetIds(List.of(bears.getId()));

            assertThat(permanents(entry, triggeringSpellTargets())).containsExactly(giant);
        }

        @Test
        @DisplayName("Is the targets the entry recorded once the spell left the stack, and declares no target")
        void recordedTargets() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringSpellTargetIds(List.of(bears.getId()));

            assertThat(permanents(entry, triggeringSpellTargets())).containsExactly(bears);
            assertThat(triggeringSpellTargets().declaresTarget()).isFalse();
        }
    }

    @Nested
    @DisplayName("createdThisResolution()")
    class CreatedThisResolution {

        @Test
        @DisplayName("Is every permanent the entry recorded as created that is still on the battlefield")
        void recordedTokens() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.getCreatedPermanentIds().add(bears.getId());
            entry.getCreatedPermanentIds().add(giant.getId());

            assertThat(permanents(entry, createdThisResolution())).containsExactly(bears, giant);

            leaveBattlefield(bears);

            assertThat(permanents(entry, createdThisResolution())).containsExactly(giant);
        }

        @Test
        @DisplayName("Includes the tokens a replacement added, which createdByEffectThisResolution() leaves out")
        void replacementAddedTokens() {
            Permanent germ = addCreatureReady(player1, new GrizzlyBears());
            Permanent squirrel = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.getCreatedPermanentIds().add(germ.getId());
            entry.getCreatedPermanentIds().add(squirrel.getId());
            entry.recordAddedByReplacement(squirrel.getId());

            assertThat(permanents(entry, createdThisResolution())).containsExactly(germ, squirrel);
            assertThat(permanents(entry, Subjects.createdByEffectThisResolution())).containsExactly(germ);
        }
    }

    @Nested
    @DisplayName("bandmatesOf(source())")
    class BandmatesOf {

        @Test
        @DisplayName("Is the other attacking creatures in the source's band, not the source or other attackers")
        void otherBandMembers() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent bandmate = addCreatureReady(player1, new HillGiant());
            Permanent loneAttacker = addCreatureReady(player1, new GrizzlyBears());
            UUID band = UUID.randomUUID();
            for (Permanent attacker : List.of(source, bandmate, loneAttacker)) {
                attacker.setAttacking(true);
            }
            source.setBandId(band);
            bandmate.setBandId(band);
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(permanents(entry, bandmatesOf(source()))).containsExactly(bandmate);
        }

        @Test
        @DisplayName("Is nothing when the source is not attacking in a band")
        void notInABand() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent attacker = addCreatureReady(player1, new HillGiant());
            attacker.setAttacking(true);
            attacker.setBandId(UUID.randomUUID());

            assertThat(permanents(entry(player1, null, source.getId()), bandmatesOf(source()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("pairedWith(target())")
    class PairedWith {

        @Test
        @DisplayName("Is the creature the target is paired with, and nothing once the pair is broken")
        void pairedCreature() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            bears.setPairedWithId(giant.getId());
            giant.setPairedWithId(bears.getId());
            StackEntry entry = entry(player1, bears.getId(), null);

            assertThat(permanents(entry, pairedWith(target()))).containsExactly(giant);
            assertThat(pairedWith(target()).declaresTarget()).isFalse();

            leaveBattlefield(giant);

            assertThat(permanents(entry, pairedWith(target()))).isEmpty();
        }

        @Test
        @DisplayName("Is nothing for an unpaired creature")
        void unpaired() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getId(), null), pairedWith(target()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("topCardsOfGraveyard(you(), count)")
    class TopCardsOfGraveyard {

        @Test
        @DisplayName("Is the last cards put into the graveyard, topmost first, fewer when it holds fewer")
        void topCards() {
            Card bottom = new GrizzlyBears();
            Card middle = new HillGiant();
            Card top = new RuneclawBear();
            harness.setGraveyard(player1, List.of(bottom, middle, top));
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT, topCardsOfGraveyard(you(), 2))).containsExactly(top, middle);
            assertThat(subjects.cards(gd, entry, EFFECT, topCardsOfGraveyard(you(), 5)))
                    .containsExactly(top, middle, bottom);
        }
    }

    @Nested
    @DisplayName("colors(subject)")
    class Colors {

        @Test
        @DisplayName("Is the colors of the source as it is, and as it last existed once it left")
        void sourceColors() {
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, giant.getId());
            entry.setSourcePermanentSnapshot(new Permanent(giant));

            assertThat(subjects.colors(gd, entry, EFFECT, source())).containsExactly(CardColor.RED);

            leaveBattlefield(giant);

            assertThat(subjects.colors(gd, entry, EFFECT, source())).containsExactly(CardColor.RED);
        }
    }

    @Nested
    @DisplayName("withCreaturesSharingAColor(target())")
    class WithCreaturesSharingAColor {

        @Test
        @DisplayName("Is the target creature and every creature sharing a color with it, and declares the target")
        void targetAndSharingCreatures() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new HillGiant());

            assertThat(permanents(entry(player1, bears.getId(), null), withCreaturesSharingAColor(target())))
                    .containsExactlyInAnyOrder(bears, otherBears);
            assertThat(withCreaturesSharingAColor(target()).declaresTarget()).isTrue();
        }

        @Test
        @DisplayName("Is nothing once the target left the battlefield")
        void targetLeft() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, bears.getId(), null);
            leaveBattlefield(bears);

            assertThat(permanents(entry, withCreaturesSharingAColor(target()))).isEmpty();
        }
    }

    @Nested
    @DisplayName("otherCreaturesSharing(target(), quality) and otherPermanentsSharing(target(), quality, filter)")
    class OtherPermanentsSharing {

        @Test
        @DisplayName("A color: every other creature sharing a color with the target, not the target, and declares no target")
        void color() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
            Permanent runeclaw = addCreatureReady(player1, new RuneclawBear());
            addCreatureReady(player1, new HillGiant());
            PermanentSubject subject = otherCreaturesSharing(target(), SharedQuality.COLOR);

            assertThat(permanents(entry(player1, bears.getId(), null), subject))
                    .containsExactlyInAnyOrder(otherBears, runeclaw);
            assertThat(subject.declaresTarget()).isFalse();
        }

        @Test
        @DisplayName("A name: only the other creatures with the target's name")
        void name() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new RuneclawBear());

            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherCreaturesSharing(target(), SharedQuality.NAME))).containsExactly(otherBears);
        }

        @Test
        @DisplayName("A creature type: the other creatures sharing one of the target's creature types")
        void creatureType() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent runeclaw = addCreatureReady(player1, new RuneclawBear());
            addCreatureReady(player1, new HillGiant());

            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherCreaturesSharing(target(), SharedQuality.CREATURE_TYPE))).containsExactly(runeclaw);
        }

        @Test
        @DisplayName("Reads a named permanent that left the battlefield as it last existed there")
        void targetLeft() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, bears.getId(), null);
            leaveBattlefield(bears);

            assertThat(permanents(entry, otherCreaturesSharing(target(), SharedQuality.NAME)))
                    .containsExactly(otherBears);
        }

        @Test
        @DisplayName("Reads a departed permanent's last-known colors, not its card's")
        void departedPermanentKeepsItsLastKnownColors() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player1, new RuneclawBear());
            Permanent hillGiant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, bears.getId(), null);
            leaveBattlefield(bears);
            gd.turnRecords.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> snapshot.getId().equals(bears.getId()))
                    .forEach(snapshot -> snapshot.setLastKnownColors(Set.of(CardColor.RED)));

            assertThat(permanents(entry, otherCreaturesSharing(target(), SharedQuality.COLOR)))
                    .containsExactly(hillGiant);
        }

        @Test
        @DisplayName("Names nothing for a departed permanent when only its controller's others count")
        void departedPermanentWithSameControllerNamesNothing() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, bears.getId(), null);
            leaveBattlefield(bears);

            assertThat(permanents(entry, Subjects.othersItsControllerControlsSharing(target(), SharedQuality.NAME,
                    new PermanentIsCreaturePredicate()))).isEmpty();
        }

        @Test
        @DisplayName("A mana value: the other permanents matching the filter with the target's mana value")
        void manaValue() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent runeclaw = addCreatureReady(player1, new RuneclawBear());
            addCreatureReady(player1, new HillGiant());
            addCreatureReady(player1, new Forest());

            assertThat(permanents(entry(player1, bears.getId(), null), otherPermanentsSharing(target(),
                    SharedQuality.MANA_VALUE, new PermanentNotPredicate(new PermanentIsLandPredicate()))))
                    .containsExactly(runeclaw);
        }

        @Test
        @DisplayName("A card type: the other permanents matching the filter that have one of the target's card types")
        void cardType() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            addCreatureReady(player1, new Forest());
            addCreatureReady(player1, new Bonesplitter());

            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherPermanentsSharing(target(), SharedQuality.CARD_TYPE, new PermanentTruePredicate())))
                    .containsExactly(giant);
        }

        @Test
        @DisplayName("Any permanent: the other lands with a land target's name")
        void nameOfALand() {
            Permanent forest = addCreatureReady(player2, new Forest());
            Permanent otherForest = addCreatureReady(player1, new Forest());
            addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, forest.getId(), null),
                    otherPermanentsSharing(target(), SharedQuality.NAME, new PermanentIsLandPredicate())))
                    .containsExactly(otherForest);
        }

        @Test
        @DisplayName("Names only the other permanents the filter matches")
        void filterNarrowsTheOthers() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            bears.tap();
            addCreatureReady(player1, new GrizzlyBears());
            Permanent tappedBears = addCreatureReady(player1, new GrizzlyBears());
            tappedBears.tap();

            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherPermanentsSharing(target(), SharedQuality.NAME, new PermanentIsTappedPredicate())))
                    .containsExactly(tappedBears);
        }

        @Test
        @DisplayName("Judges the filter on the others only: an untapped permanent names its tapped namesakes")
        void filterJudgesTheOthersOnly() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());

            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherPermanentsSharing(target(), SharedQuality.NAME, new PermanentIsTappedPredicate()))).isEmpty();
            otherBears.tap();
            assertThat(permanents(entry(player1, bears.getId(), null),
                    otherPermanentsSharing(target(), SharedQuality.NAME, new PermanentIsTappedPredicate())))
                    .containsExactly(otherBears);
        }

        @Test
        @DisplayName("Names no permanent when the named one shares its name with nothing the filter matches")
        void namedPermanentOutsideTheFilter() {
            Permanent forest = addCreatureReady(player2, new Forest());
            addCreatureReady(player1, new Forest());

            assertThat(permanents(entry(player1, forest.getId(), null),
                    otherCreaturesSharing(target(), SharedQuality.NAME))).isEmpty();
        }
    }

    @Nested
    @DisplayName("oneOf(...)")
    class OneOf {

        @Test
        @DisplayName("Is a choice the verb's handler makes, so the resolver refuses it")
        void refusedByTheResolver() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());

            assertThatThrownBy(() -> permanents(entry, oneOf(source(), target())))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("controlledBy(...) and allOf(...)")
    class Sets {

        @Test
        @DisplayName("\"Each other creature\" leaves out the entry's target permanent as the effect resolves")
        void otherThanTheTarget() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());

            assertThat(permanents(entry(player1, bears.getId(), null), controlledBy(eachPlayer(),
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentNotPredicate(new PermanentIsTargetCardPredicate()))))))
                    .containsExactly(giant);
        }

        @Test
        @DisplayName("With a player target, \"each other creature\" leaves out the permanent of the card the rider was handed")
        void otherThanTheHandedTargetCard() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, player2.getId(), null);
            entry.setTargetCardIds(List.of(bears.getOriginalCard().getId()));

            assertThat(permanents(entry, controlledBy(Subjects.targetPlayer(),
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentNotPredicate(new PermanentIsTargetCardPredicate()))))))
                    .containsExactly(giant);
        }

        @Test
        @DisplayName("Finds every matching permanent the players control")
        void controlledByPlayers() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            attach(player2, new Pacifism(), giant);
            StackEntry entry = entry(player1, null, null);

            assertThat(permanents(entry, controlledBy(you(), new PermanentIsCreaturePredicate())))
                    .containsExactly(bears);
            assertThat(permanents(entry, controlledBy(eachOpponent(), new PermanentIsCreaturePredicate())))
                    .containsExactly(giant);
            assertThat(permanents(entry, controlledBy(eachPlayer(), new PermanentIsCreaturePredicate())))
                    .containsExactlyInAnyOrder(bears, giant);
        }

        @Test
        @DisplayName("A set's filter knows the triggering player (\"all lands that player controls\")")
        void filterReadsTriggeringPlayer() {
            Permanent ownForest = addCreatureReady(player1, new Forest());
            Permanent theirForest = addCreatureReady(player2, new Forest());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPlayerId(player2.getId());

            assertThat(permanents(entry, controlledBy(eachPlayer(), new PermanentAllOfPredicate(List.of(
                    new PermanentIsLandPredicate(), new PermanentControlledByTriggeringPlayerPredicate())))))
                    .containsExactly(theirForest)
                    .doesNotContain(ownForest);
        }

        @Test
        @DisplayName("A set's filter knows the triggering permanent as it last existed once it has left")
        void filterReadsTriggeringPermanentAsItLastExisted() {
            Permanent entering = addCreatureReady(player1, new GrizzlyBears());
            Permanent otherBear = addCreatureReady(player1, new RuneclawBear());
            addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(entering.getId());
            leaveBattlefield(entering);

            assertThat(permanents(entry, controlledBy(you(), new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentSharesCreatureTypeWithTriggeringPermanentPredicate())))))
                    .containsExactly(otherBear);
        }

        @Test
        @DisplayName("A set's filter knows the defending player of the attack")
        void filterReadsDefendingPlayer() {
            addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.setAttackedTargetId(player2.getId());

            assertThat(permanents(entry, controlledBy(eachPlayer(), new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentControlledByDefendingPlayerPredicate())))))
                    .containsExactly(giant);
        }

        @Test
        @DisplayName("Joins subjects, each permanent once")
        void allOfSubjects() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, giant.getId(), bears.getId());

            assertThat(permanents(entry, allOf(source(), target()))).containsExactly(bears, giant);
            assertThat(permanents(entry, allOf(source(), controlledBy(you())))).containsExactly(bears);
        }
    }

    @Nested
    @DisplayName("lastingRule: a set as a rule that reaches later arrivals")
    class LastingRule {

        private boolean matches(PermanentPredicate rule, Permanent permanent) {
            return GameTestEngineContext.get().getBean(PredicateEvaluationService.class)
                    .matchesPermanentPredicate(gd, permanent, rule);
        }

        private PermanentPredicate rule(StackEntry entry, PermanentSubject set) {
            return subjects.lastingRule(gd, entry, EFFECT, (PermanentSubject.ControlledBy) set);
        }

        @Test
        @DisplayName("Binds the target player now and judges the filter later, on creatures entering afterwards")
        void bindsPlayersAndCoversLaterArrivals() {
            StackEntry entry = entry(player1, player2.getId(), null);

            PermanentPredicate rule = rule(entry, controlledBy(targetPlayer(), new PermanentIsCreaturePredicate()));
            Permanent laterGiant = addCreatureReady(player2, new HillGiant());
            Permanent ownBears = addCreatureReady(player1, new GrizzlyBears());
            Permanent theirForest = addCreatureReady(player2, new Forest());

            assertThat(matches(rule, laterGiant)).isTrue();
            assertThat(matches(rule, ownBears)).isFalse();
            assertThat(matches(rule, theirForest)).isFalse();
        }

        @Test
        @DisplayName("Every player's set binds no player: the rule is the set's filter")
        void eachPlayerBindsNoPlayer() {
            StackEntry entry = entry(player1, null, null);
            PermanentPredicate creature = new PermanentIsCreaturePredicate();

            assertThat(rule(entry, controlledBy(eachPlayer(), creature))).isSameAs(creature);
        }

        @Test
        @DisplayName("Binds \"other than the target\" to the target permanent (\"other creatures that player controls\")")
        void bindsTheTarget() {
            Permanent marked = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, marked.getId(), null);

            PermanentPredicate rule = rule(entry, controlledBy(controllerOf(target()), new PermanentAllOfPredicate(
                    List.of(new PermanentIsCreaturePredicate(),
                            new PermanentNotPredicate(new PermanentIsTargetCardPredicate())))));
            Permanent laterGiant = addCreatureReady(player2, new HillGiant());

            assertThat(matches(rule, marked)).isFalse();
            assertThat(matches(rule, laterGiant)).isTrue();
        }

        @Test
        @DisplayName("Leaves out what an exception names now, and keeps reaching later arrivals (\"other creatures they control\")")
        void leavesOutTheExceptionFoundNow() {
            Permanent chosen = addCreatureReady(player2, new GrizzlyBears());
            Permanent other = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, player2.getId(), null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(chosen.getId()), List.of(player2.getId())));

            PermanentPredicate rule = subjects.lastingRule(gd, entry, EFFECT, (PermanentSubject.Except) except(
                    controlledBy(targetPlayer(), new PermanentIsCreaturePredicate()),
                    Subjects.thisWay(StepKind.CHOOSE)));
            Permanent laterBears = addCreatureReady(player2, new GrizzlyBears());

            assertThat(matches(rule, chosen)).isFalse();
            assertThat(matches(rule, other)).isTrue();
            assertThat(matches(rule, laterBears)).isTrue();
        }

        @Test
        @DisplayName("Counts the counters a power is compared with now, inside a compound filter too")
        void bindsTheCounterThreshold() {
            Permanent own = addCreatureReady(player1, new GrizzlyBears());
            own.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            var threshold = new PermanentPowerAtMostControlledCreatureCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE);
            StackEntry entry = entry(player1, null, null);

            assertThat(rule(entry, controlledBy(eachPlayer(), threshold)))
                    .isEqualTo(new PermanentPowerAtMostPredicate(2));
            assertThat(rule(entry, controlledBy(eachPlayer(), new PermanentAllOfPredicate(
                    List.of(new PermanentIsCreaturePredicate(), threshold))))).isEqualTo(new PermanentAllOfPredicate(
                    List.of(new PermanentIsCreaturePredicate(), new PermanentPowerAtMostPredicate(2))));
        }

        @Test
        @DisplayName("Is null when the set names no player")
        void namesNoPlayer() {
            StackEntry entry = entry(player1, null, null);

            assertThat(rule(entry, controlledBy(targetPlayer()))).isNull();
        }
    }

    @Nested
    @DisplayName("Player subjects")
    class Players {

        @Test
        @DisplayName("you(), targetPlayer() and the active player")
        void youTargetAndActive() {
            StackEntry entry = entry(player1, player2.getId(), null);

            assertThat(players(entry, you())).containsExactly(player1.getId());
            assertThat(players(entry, targetPlayer())).containsExactly(player2.getId());
            assertThat(players(entry, activePlayer())).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("The gift's opponent is the controller's opponent, whatever the entry targets, and isn't a target")
        void giftOpponentIsTheControllersOpponent() {
            assertThat(players(entry(player1, player1.getId(), null), Subjects.giftOpponent()))
                    .containsExactly(player2.getId());
            assertThat(players(entry(player2, null, null), Subjects.giftOpponent()))
                    .containsExactly(player1.getId());
            assertThat(Subjects.giftOpponent().declaresTarget()).isFalse();
        }

        @Test
        @DisplayName("A target player declared elsewhere is read from the entry without declaring a target")
        void targetPlayerDeclaredElsewhereVariant() {
            StackEntry entry = entry(player1, player2.getId(), null);

            assertThat(players(entry, targetPlayerDeclaredElsewhere())).containsExactly(player2.getId());
            assertThat(targetPlayerDeclaredElsewhere().declaresTarget()).isFalse();
            assertThat(targetPlayer().declaresTarget()).isTrue();
        }

        @Test
        @DisplayName("A union of players names a target player itself and a targeted permanent's controller, without declaring a target")
        void allOfPlayersVariant() {
            Permanent giant = addCreatureReady(player2, new HillGiant());
            PlayerSubject playerOrController = allOf(targetPlayerDeclaredElsewhere(), controllerOf(target()));

            assertThat(players(entry(player1, player2.getId(), null), playerOrController))
                    .containsExactly(player2.getId());
            assertThat(players(entry(player1, giant.getId(), null), playerOrController))
                    .containsExactly(player2.getId());
            assertThat(playerOrController.declaresTarget()).isFalse();
            assertThatThrownBy(() -> allOf(targetPlayer(), you()))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Opponents of a player are every other player, and nobody when that player is unknown")
        void opponentsOfVariant() {
            StackEntry baked = entry(player1, player2.getId(), null);
            StackEntry none = entry(player1, null, null);

            assertThat(players(baked, opponentsOf(triggeringPlayer()))).containsExactly(player1.getId());
            assertThat(players(none, opponentsOf(triggeringPlayer()))).isEmpty();
        }

        @Test
        @DisplayName("Each player starts with the active player (APNAP order)")
        void eachPlayerInApnapOrder() {
            harness.forceActivePlayer(player2);
            StackEntry entry = entry(player1, null, null);

            assertThat(players(entry, eachPlayer())).containsExactly(player2.getId(), player1.getId());
            assertThat(players(entry, eachOpponent())).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A filtered set keeps only the players matching the filter as it resolves, ties included")
        void matchingPlayers() {
            harness.addToBattlefield(player2, new Forest());
            StackEntry entry = entry(player1, null, null);
            PlayerSubject mostLands = matching(eachPlayer(), new PlayerControlsMostLandsPredicate());

            assertThat(players(entry, mostLands)).containsExactly(player2.getId());

            harness.addToBattlefield(player1, new Forest());

            assertThat(players(entry, mostLands)).containsExactly(player1.getId(), player2.getId());
        }

        @Test
        @DisplayName("\"That player\" is the recorded triggering player, else the entry's non-targeting player")
        void triggeringPlayerVariant() {
            StackEntry baked = entry(player1, player2.getId(), null);
            StackEntry recorded = entry(player1, null, null);
            recorded.setTriggeringPlayerId(player2.getId());

            assertThat(players(baked, triggeringPlayer())).containsExactly(player2.getId());
            assertThat(players(recorded, triggeringPlayer())).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("Defending player is the player the attack named, or the attacked planeswalker's controller")
        void defendingPlayerVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.setAttackedTargetId(player2.getId());

            assertThat(players(entry, defendingPlayer())).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("Enchanted player is the player the source Curse is attached to, as it is or last was")
        void enchantedPlayerVariant() {
            Permanent curse = addCreatureReady(player1, new CurseOfStalkedPrey());
            curse.setAttachedTo(player2.getId());
            StackEntry entry = entry(player1, null, curse.getId());

            assertThat(players(entry, enchantedPlayer())).containsExactly(player2.getId());
            assertThat(subjects.players(gd, curse, enchantedPlayer())).containsExactly(player2.getId());

            leaveBattlefield(curse);

            assertThat(players(entry, enchantedPlayer())).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("The chosen player is the one the source remembered as it entered")
        void chosenPlayerVariant() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            bears.setRememberedTargetPlayerId(player2.getId());

            assertThat(players(entry(player1, null, bears.getId()), chosenPlayer())).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A spell's chosen player is the player an earlier effect of the spell chose onto the entry")
        void spellsChosenPlayer() {
            assertThat(players(entry(player1, player2.getId(), null), chosenPlayer()))
                    .containsExactly(player2.getId());
            assertThat(players(entry(player1, null, null), chosenPlayer())).isEmpty();
        }

        @Test
        @DisplayName("Accepted players are those who said yes this resolution; the opponents among them exclude you")
        void acceptedPlayersVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.setAcceptedPlayerIds(List.of(player1.getId(), player2.getId()));

            assertThat(players(entry, acceptedPlayers())).containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, except(acceptedPlayers(), you()))).containsExactly(player2.getId());
            assertThat(players(entry(player1, null, null), acceptedPlayers())).isEmpty();
        }

        @Test
        @DisplayName("The players flipped for are those the last flip recorded a heads or tails coin for, in APNAP order")
        void playersFlippedForVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.FLIP, StepOutcome.ofFlips(1, List.of(player1.getId(), player2.getId()), List.of(
                    new StepOutcome.Flip(player2.getId(), false),
                    new StepOutcome.Flip(player1.getId(), false))));

            assertThat(players(entry, Subjects.playersFlippedFor(false)))
                    .containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, Subjects.playersFlippedFor(true))).isEmpty();
            assertThat(players(entry(player1, null, null), Subjects.playersFlippedFor(false))).isEmpty();
        }

        @Test
        @DisplayName("The players who chose an option are those the last option choice recorded choosing it, in APNAP order")
        void playersWhoChoseVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE_OPTION, StepOutcome.ofOptionChoices(List.of(
                    StepOutcome.Choice.ofOption(player2.getId(), "Fame"),
                    StepOutcome.Choice.ofOption(player1.getId(), "Fame"))));
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(UUID.randomUUID()),
                    List.of(player2.getId())));

            assertThat(players(entry, Subjects.playersWhoChose("Fame")))
                    .containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, Subjects.playersWhoChose("Fortune"))).isEmpty();
            assertThat(players(entry(player1, null, null), Subjects.playersWhoChose("Fame"))).isEmpty();
        }

        @Test
        @DisplayName("The players with the greatest and the least part of a step are all those tied for it, in APNAP order")
        void playersByAmountVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE_NUMBER, StepOutcome.ofAmount(2, List.of(player2.getId(), player1.getId()))
                    .withAmountByPlayer(Map.of(player1.getId(), 0, player2.getId(), 3)));

            assertThat(players(entry, Subjects.playersWithGreatest(StepKind.CHOOSE_NUMBER)))
                    .containsExactly(player2.getId());
            assertThat(players(entry, Subjects.playersWithLeast(StepKind.CHOOSE_NUMBER)))
                    .containsExactly(player1.getId());

            entry.recordStep(StepKind.CHOOSE_NUMBER, StepOutcome.ofAmount(2, List.of(player2.getId(), player1.getId()))
                    .withAmountByPlayer(Map.of(player1.getId(), 0, player2.getId(), 0)));

            assertThat(players(entry, Subjects.playersWithGreatest(StepKind.CHOOSE_NUMBER)))
                    .containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, Subjects.playersWithLeast(StepKind.PAY_MANA))).isEmpty();
        }

        @Test
        @DisplayName("Its chooser names every player who chose in the last permanent choice, in APNAP order")
        void itsChooserVariant() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofChoices(List.of(
                    new StepOutcome.Choice(player2.getId(), first),
                    new StepOutcome.Choice(player1.getId(), second)), List.of(player1.getId(), player2.getId())));

            assertThat(players(entry, Subjects.itsChooser())).containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry(player1, null, null), Subjects.itsChooser())).isEmpty();
        }

        @Test
        @DisplayName("Its chooser for one permanent is the player who chose it, else the controller after a lone choice")
        void itsChooserForOnePermanent() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofChoices(List.of(
                    new StepOutcome.Choice(player2.getId(), first),
                    new StepOutcome.Choice(player1.getId(), second)), List.of(player1.getId(), player2.getId())));
            StackEntry lone = entry(player1, null, null);
            lone.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(first), List.of(player2.getId())));

            assertThat(subjects.playersFor(gd, entry, EFFECT, Subjects.itsChooser(), first))
                    .containsExactly(player2.getId());
            assertThat(subjects.playersFor(gd, entry, EFFECT, Subjects.itsChooser(), second))
                    .containsExactly(player1.getId());
            assertThat(subjects.playersFor(gd, entry, EFFECT, Subjects.itsChooser(), UUID.randomUUID())).isEmpty();
            assertThat(subjects.playersFor(gd, lone, EFFECT, Subjects.itsChooser(), first))
                    .containsExactly(player1.getId());
            assertThat(subjects.playersFor(gd, entry, EFFECT, Subjects.eachPlayer(), first))
                    .containsExactly(player1.getId(), player2.getId());
        }

        @Test
        @DisplayName("The mode chooser is the opponent the entry recorded as choosing its mode, else no one")
        void modeChooserVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.setModeChooserId(player2.getId());

            assertThat(players(entry, Subjects.modeChooser())).containsExactly(player2.getId());
            assertThat(players(entry(player1, null, null), Subjects.modeChooser())).isEmpty();
        }

        @Test
        @DisplayName("The facing player is the player the entry recorded as facing its villainous choice, else no one")
        void facingPlayerVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.setFacingPlayerId(player2.getId());

            assertThat(players(entry, Subjects.facingPlayer())).containsExactly(player2.getId());
            assertThat(players(entry(player1, null, null), Subjects.facingPlayer())).isEmpty();
        }

        @Test
        @DisplayName("Players dealt damage this resolution are those the entry recorded, in APNAP order")
        void playersDealtDamageVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.recordPlayerDealtDamage(player2.getId());
            entry.recordPlayerDealtDamage(player1.getId());

            assertThat(players(entry, playersDealtDamageThisResolution()))
                    .containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry(player1, null, null), playersDealtDamageThisResolution())).isEmpty();
        }

        @Test
        @DisplayName("Subgame winners are read from the entry's subgame result; without one it is an engine error")
        void subgameWinnersVariant() {
            StackEntry entry = entry(player1, null, null);
            entry.setSubgameResult(new SubgameResult(Set.of(player2.getId())));

            assertThat(players(entry, subgameWinners())).containsExactly(player2.getId());
            assertThat(players(entry, except(eachPlayer(), subgameWinners()))).containsExactly(player1.getId());
            assertThatThrownBy(() -> players(entry(player1, null, null), subgameWinners()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("\"That spell's controller\" is read from the stack, else as it was countered; it names no permanent")
        void targetSpellController() {
            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2.getId(),
                    spellCard.getName(), List.of());
            gd.stack.add(spell);
            StackEntry entry = entry(player1, spell.getTargetableId(), null);

            assertThat(players(entry, controllerOf(targetSpell()))).containsExactly(player2.getId());
            assertThat(subjects.permanents(gd, entry, EFFECT, targetSpell())).isEmpty();

            gd.stack.remove(spell);
            assertThat(players(entry, controllerOf(targetSpell()))).isEmpty();
            entry.setCounteredSpellControllerId(player2.getId());
            assertThat(players(entry, controllerOf(targetSpell()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("\"That permanent\" of a target ability is its source, from the stack or as it was countered")
        void targetAbilitySourceVariant() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, bears.getCard(), player2.getId(),
                    "ability", List.of(), null, bears.getId());
            gd.stack.add(ability);
            StackEntry entry = entry(player1, ability.getTargetableId(), null);

            assertThat(subjects.permanents(gd, entry, EFFECT, targetAbilitySource())).containsExactly(bears);
            assertThat(subjects.permanents(gd, entry, EFFECT,
                    targetAbilitySource(new PermanentIsArtifactPredicate()))).isEmpty();

            gd.stack.remove(ability);
            assertThat(subjects.permanents(gd, entry, EFFECT, targetAbilitySource())).isEmpty();
            entry.setCounteredAbilitySourceId(bears.getId());
            assertThat(subjects.permanents(gd, entry, EFFECT, targetAbilitySource())).containsExactly(bears);

            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2.getId(),
                    spellCard.getName(), List.of());
            gd.stack.add(spell);
            assertThat(subjects.permanents(gd, entry(player1, spell.getTargetableId(), null), EFFECT,
                    targetAbilitySource())).isEmpty();
        }

        @Test
        @DisplayName("\"That spell's controller\" of a trigger is the controller of the spell the trigger was about")
        void triggeringSpellController() {
            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2.getId(),
                    spellCard.getName(), List.of());
            gd.stack.add(spell);
            StackEntry entry = entry(player1, null, null);

            assertThat(players(entry, controllerOf(triggeringSpell()))).isEmpty();

            entry.setTriggeringCardId(spellCard.getId());
            assertThat(players(entry, controllerOf(triggeringSpell()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("The spell a spell subject names is the target spell or the triggering spell while it is on the stack")
        void spellOnStackVariants() {
            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2.getId(),
                    spellCard.getName(), List.of());
            gd.stack.add(spell);
            StackEntry targeting = entry(player1, spell.getTargetableId(), null);
            StackEntry triggered = entry(player1, null, null);
            triggered.setTriggeringCardId(spellCard.getId());

            assertThat(subjects.spellOnStack(gd, targeting, targetSpell())).isSameAs(spell);
            assertThat(subjects.spellOnStack(gd, triggered, triggeringSpell())).isSameAs(spell);
            assertThat(subjects.spellOnStack(gd, entry(player1, null, null), triggeringSpell())).isNull();

            gd.stack.remove(spell);
            assertThat(subjects.spellOnStack(gd, targeting, targetSpell())).isNull();
            assertThat(subjects.spellOnStack(gd, triggered, triggeringSpell())).isNull();
        }

        @Test
        @DisplayName("The chosen players are every player the source remembered, and the other one excludes that player")
        void chosenPlayersAndExcept() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            bears.recordAsEntersPlayerChoice(player1.getId(), List.of(player2.getId(), player1.getId()));
            StackEntry entry = entry(player1, null, bears.getId());
            entry.setTriggeringPlayerId(player2.getId());

            assertThat(players(entry, chosenPlayers())).containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, except(chosenPlayers(), triggeringPlayer()))).containsExactly(player1.getId());

            leaveBattlefield(bears);

            assertThat(players(entry, except(chosenPlayers(), triggeringPlayer()))).containsExactly(player1.getId());
        }
    }

    @Nested
    @DisplayName("controllerOf(...) and ownerOf(...)")
    class ControllerAndOwner {

        @Test
        @DisplayName("Its controller is the current controller, then the controller it had as it left")
        void controllerAfterControlChangeAndDeath() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(bears.getId());
            entry.setTriggeringPermanentControllerId(player1.getId());
            setOwnerAndController(bears, player1, player2);

            assertThat(players(entry, controllerOf(triggering()))).containsExactly(player2.getId());

            leaveBattlefield(bears);

            assertThat(players(entry, controllerOf(triggering()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A source that left is controlled by the player it had as it left, not the one recorded at activation")
        void sourceControllerAsItLeft() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());
            entry.setSourcePermanentControllerId(player1.getId());
            setOwnerAndController(bears, player1, player2);

            leaveBattlefield(bears);

            assertThat(players(entry, controllerOf(source()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A source gone with no record of its departure is controlled by the player recorded at activation")
        void sourceControllerRecordedAtActivation() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());
            entry.setSourcePermanentControllerId(player2.getId());

            gd.playerBattlefields.get(player1.getId()).remove(bears);

            assertThat(players(entry, controllerOf(source()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A targeted permanent's controller is read without the effect declaring a target")
        void controllerOfTarget() {
            Permanent giant = addCreatureReady(player2, new HillGiant());

            assertThat(players(entry(player1, giant.getId(), null), controllerOf(target())))
                    .containsExactly(player2.getId());
        }

        @Test
        @DisplayName("Its owner is the card's owner, even while another player controls it")
        void ownerOfStolenPermanent() {
            Card card = new GrizzlyBears();
            card.setOwnerId(player1.getId());
            Permanent bears = addCreatureReady(player1, card);
            setOwnerAndController(bears, player1, player2);

            assertThat(players(entry(player2, null, bears.getId()), ownerOf(source())))
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("The triggering card's owner is read from the card, whoever played it")
        void ownerOfTriggeringCard() {
            Card card = new GrizzlyBears();
            card.setOwnerId(player2.getId());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCards(List.of(card));

            assertThat(players(entry, ownerOf(triggeringCard()))).containsExactly(player2.getId());
            assertThat(permanents(entry, triggeringCard())).isEmpty();
        }

        @Test
        @DisplayName("Without a triggering spell or land, the triggering card's owner is the recorded owner, else the triggering permanent's owner")
        void ownerOfTriggeringCardFallsBackToTheTriggeringPermanent() {
            StackEntry recorded = entry(player1, null, null);
            recorded.setTriggeringPermanentOwnerId(player2.getId());

            assertThat(players(recorded, ownerOf(triggeringCard()))).containsExactly(player2.getId());

            Card card = new GrizzlyBears();
            card.setOwnerId(player2.getId());
            Permanent bears = addCreatureReady(player2, card);
            StackEntry entered = entry(player1, null, null);
            entered.setTriggeringPermanentId(bears.getId());

            assertThat(players(entered, ownerOf(triggeringCard()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A departed triggering permanent's owner is read from the card of the snapshot the entry recorded")
        void ownerOfDepartedTriggeringPermanentFromItsSnapshot() {
            Card card = new GrizzlyBears();
            card.setOwnerId(player2.getId());
            Permanent bears = addCreatureReady(player1, card);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(bears.getId());
            entry.setTriggeringPermanentControllerId(player1.getId());
            entry.setTriggeringPermanent(bears);

            leaveBattlefield(bears);

            assertThat(players(entry, ownerOf(triggering()))).containsExactly(player2.getId());
        }

        @Test
        @DisplayName("An owner the card doesn't record is the player it entered under, then its last controller")
        void unrecordedOwner() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(bears.getId());

            assertThat(players(entry, ownerOf(triggering()))).containsExactly(player2.getId());

            leaveBattlefield(bears);

            assertThat(players(entry, ownerOf(triggering()))).containsExactly(player2.getId());
        }
    }

    @Nested
    @DisplayName("The static entry point")
    class StaticEntryPoint {

        @Test
        @DisplayName("Resolves the source and what it is attached to")
        void staticSourceAndAttached() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent pacifism = attach(player1, new Pacifism(), bears);

            assertThat(subjects.permanents(gd, pacifism, source())).containsExactly(pacifism);
            assertThat(subjects.permanents(gd, pacifism, attached())).containsExactly(bears);
            assertThat(subjects.players(gd, pacifism, you())).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("Resolves a set for a source off the battlefield whose controller the caller names (an emblem)")
        void staticSourceWithKnownController() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player1, new HillGiant());
            Permanent standIn = new Permanent(new Forest());

            assertThat(subjects.permanents(gd, standIn, player2.getId(), controlledBy(you()))).containsExactly(bears);
        }

        @Test
        @DisplayName("Rejects a subject that reads a stack entry")
        void rejectsStackSubjects() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThatThrownBy(() -> subjects.permanents(gd, bears, target()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> subjects.players(gd, bears, controllerOf(triggering())))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("The static entry point asked about one permanent")
    class StaticMembership {

        private StaticEffectSupport reads;

        @BeforeEach
        void setUpReads() {
            reads = GameTestEngineContext.get().getBean(StaticEffectSupport.class);
        }

        private boolean names(Permanent source, Permanent target, PermanentSubject subject,
                              PermanentPredicate filter) {
            UUID controllerId = gd.findControllerOf(source);
            StaticEffectContext context = new StaticEffectContext(source, target, controllerId,
                    controllerId.equals(gd.findControllerOf(target)), gd);
            return subjects.names(context, subject, filter, reads);
        }

        @Test
        @DisplayName("Names the source and what the source is attached to, nothing else")
        void sourceAndAttached() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent pacifism = attach(player1, new Pacifism(), bears);

            assertThat(names(pacifism, pacifism, source(), null)).isTrue();
            assertThat(names(pacifism, bears, source(), null)).isFalse();
            assertThat(names(pacifism, bears, attached(), null)).isTrue();
            assertThat(names(pacifism, giant, attached(), null)).isFalse();
        }

        @Test
        @DisplayName("Names a set's permanents by whose battlefield they are on, its own predicate and the filter")
        void sets() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Permanent forest = addCreatureReady(player1, new Forest());
            Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
            PermanentSubject otherCreaturesYouControl = controlledBy(you(),
                    new PermanentAllOfPredicate(List.of(new PermanentNotPredicate(
                            new PermanentIsSourcePermanentPredicate()), new PermanentIsCreaturePredicate())));

            assertThat(names(bears, giant, otherCreaturesYouControl, null)).isTrue();
            assertThat(names(bears, bears, otherCreaturesYouControl, null)).isFalse();
            assertThat(names(bears, forest, otherCreaturesYouControl, null)).isFalse();
            assertThat(names(bears, opposingBears, otherCreaturesYouControl, null)).isFalse();
            assertThat(names(bears, opposingBears, controlledBy(eachOpponent(), new PermanentIsCreaturePredicate()),
                    null)).isTrue();
            assertThat(names(bears, forest, controlledBy(eachPlayer(), new PermanentIsLandPredicate()), null))
                    .isTrue();
            assertThat(names(bears, giant, controlledBy(you()), new PermanentNotPredicate(
                    new PermanentIsSourcePermanentPredicate()))).isTrue();
            assertThat(names(bears, bears, controlledBy(you()), new PermanentNotPredicate(
                    new PermanentIsSourcePermanentPredicate()))).isFalse();
        }

        @Test
        @DisplayName("A tapped-creatures set follows the permanent's tapped state")
        void tapped() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            PermanentSubject tappedCreaturesYouControl = controlledBy(you(), new PermanentAllOfPredicate(List.of(
                    new PermanentIsTappedPredicate(), new PermanentIsCreaturePredicate())));

            assertThat(names(bears, giant, tappedCreaturesYouControl, null)).isFalse();
            giant.tap();
            assertThat(names(bears, giant, tappedCreaturesYouControl, null)).isTrue();
        }

        @Test
        @DisplayName("Names the creatures of the player a Curse enchants")
        void enchantedPlayersCreatures() {
            Permanent curse = addCreatureReady(player1, new CurseOfStalkedPrey());
            curse.setAttachedTo(player2.getId());
            Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
            Permanent ownBears = addCreatureReady(player1, new GrizzlyBears());
            PermanentSubject enchantedPlayersCreatures = controlledBy(enchantedPlayer(),
                    new PermanentIsCreaturePredicate());

            assertThat(names(curse, opposingBears, enchantedPlayersCreatures, null)).isTrue();
            assertThat(names(curse, ownBears, enchantedPlayersCreatures, null)).isFalse();
        }

        @Test
        @DisplayName("Agrees with the set the static entry point lists, for every permanent on the battlefield")
        void agreesWithTheList() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            addCreatureReady(player1, new HillGiant()).tap();
            addCreatureReady(player1, new Forest());
            addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player2, new Forest());
            List<Permanent> board = gd.playerBattlefields.values().stream().flatMap(List::stream).toList();

            List<PermanentSubject> staticSubjects = List.of(Subjects.source(), Subjects.attached(),
                    Subjects.attachedCreature(), Subjects.sourceAndPaired(), Subjects.creaturesYouControl(),
                    Subjects.otherCreaturesYouControl(), Subjects.otherTappedCreaturesYouControl(),
                    Subjects.otherUntappedCreaturesYouControl(), Subjects.creaturesYourOpponentsControl(),
                    Subjects.permanentsYouControl(), Subjects.otherPermanentsYouControl(), Subjects.allCreatures(),
                    Subjects.otherCreatures(), Subjects.allPermanents(), Subjects.otherPermanents(),
                    Subjects.creaturesEnchantedPlayerControls(), Subjects.landsYouControl(),
                    Subjects.landsYourOpponentsControl(), Subjects.allLands(), Subjects.otherLands());
            for (PermanentSubject subject : staticSubjects) {
                List<Permanent> listed = subjects.permanents(gd, bears, subject);
                for (Permanent permanent : board) {
                    assertThat(names(bears, permanent, subject, null))
                            .as("%s on %s", subject, permanent.getCard().getName())
                            .isEqualTo(listed.contains(permanent));
                }
            }
        }

        @Test
        @DisplayName("Rejects a subject that reads a stack entry")
        void rejectsStackSubjects() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            assertThatThrownBy(() -> names(bears, bears, target(), null))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> names(bears, bears, controlledBy(targetPlayer()), null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("The static entry point told whose battlefield the permanent is on")
    class StaticMembershipByBattlefield {

        private StaticEffectSupport reads;

        @BeforeEach
        void setUpReads() {
            reads = GameTestEngineContext.get().getBean(StaticEffectSupport.class);
        }

        @Test
        @DisplayName("Names a creature still entering by the battlefield it is entering")
        void enteringCreature() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent entering = new Permanent(new HillGiant());
            PermanentSubject creaturesYouControl = controlledBy(you(), new PermanentIsCreaturePredicate());

            assertThat(subjects.names(gd, bears, player1.getId(), player1.getId(), entering, creaturesYouControl,
                    reads)).isTrue();
            assertThat(subjects.names(gd, bears, player1.getId(), player2.getId(), entering, creaturesYouControl,
                    reads)).isFalse();
        }

        @Test
        @DisplayName("Names the creatures of the enchanted player by their controller")
        void enchantedPlayersCreatures() {
            Permanent curse = addCreatureReady(player1, new CurseOfStalkedPrey());
            curse.setAttachedTo(player2.getId());
            Permanent entering = new Permanent(new GrizzlyBears());
            PermanentSubject enchantedPlayersCreatures = controlledBy(enchantedPlayer(),
                    new PermanentIsCreaturePredicate());

            assertThat(subjects.names(gd, curse, player1.getId(), player2.getId(), entering,
                    enchantedPlayersCreatures, reads)).isTrue();
            assertThat(subjects.names(gd, curse, player1.getId(), player1.getId(), entering,
                    enchantedPlayersCreatures, reads)).isFalse();
        }

        @Test
        @DisplayName("Names the permanents its controller controls but doesn't own by their owner")
        void controlledButNotOwned() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent owned = addCreatureReady(player1, new GrizzlyBears());
            GrizzlyBears borrowedCard = new GrizzlyBears();
            borrowedCard.setOwnerId(player2.getId());
            Permanent borrowed = addCreatureReady(player1, borrowedCard);
            PermanentSubject controlledNotOwned = controlledBy(you(),
                    new PermanentNotPredicate(new PermanentOwnedBySourceControllerPredicate()));

            assertThat(subjects.names(gd, source, player1.getId(), player1.getId(), borrowed, controlledNotOwned,
                    reads)).isTrue();
            assertThat(subjects.names(gd, source, player1.getId(), player1.getId(), owned, controlledNotOwned,
                    reads)).isFalse();
        }

        @Test
        @DisplayName("With no source permanent, names its controller's set and never a source or attachment")
        void noSourcePermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
            PermanentSubject otherCreaturesYouControl = Subjects.otherCreaturesYouControl();

            assertThat(subjects.names(gd, null, player1.getId(), player1.getId(), bears, otherCreaturesYouControl,
                    reads)).isTrue();
            assertThat(subjects.names(gd, null, player1.getId(), player2.getId(), opposingBears,
                    otherCreaturesYouControl, reads)).isFalse();
            assertThat(subjects.names(gd, null, player1.getId(), player1.getId(), bears, source(), reads))
                    .isFalse();
            assertThat(subjects.names(gd, null, player1.getId(), player1.getId(), bears, attached(), reads))
                    .isFalse();
        }

        @Test
        @DisplayName("A known creature or land answers only that part of a set")
        void knownCharacteristic() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent entering = new Permanent(new HillGiant());
            PermanentSubject creaturesYouControl = controlledBy(you(), new PermanentIsCreaturePredicate());
            PermanentSubject landsYouControl = controlledBy(you(), new PermanentIsLandPredicate());

            assertThat(subjects.names(gd, bears, player1.getId(), player1.getId(), entering, creaturesYouControl,
                    SubjectResolutionService.StaticReads.knownCreature())).isTrue();
            assertThat(subjects.names(gd, bears, player1.getId(), player1.getId(), entering, landsYouControl,
                    SubjectResolutionService.StaticReads.knownCreature())).isFalse();
            assertThat(subjects.names(gd, bears, player1.getId(), player1.getId(), entering, landsYouControl,
                    SubjectResolutionService.StaticReads.knownLand())).isTrue();
            assertThat(subjects.names(gd, bears, player1.getId(), player1.getId(), entering, creaturesYouControl,
                    SubjectResolutionService.StaticReads.knownLand())).isFalse();
        }
    }

    @Nested
    @DisplayName("playersThisWay(kind, filter)")
    class FilteredPlayersThisWay {

        @Test
        @DisplayName("A card filter names the players whose recorded cards match it, wherever the cards went")
        void cardFilterNamesPlayersOfMatchingCards() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(forest));
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DISCARD, StepOutcome.ofObjects(
                    List.of(forest.getId(), giant.getCard().getId(), bears.getId()),
                    List.of(player1.getId(), player2.getId())));
            CardPredicate nonland = new com.github.laxika.magicalvibes.model.filter.CardNotPredicate(
                    new CardTypePredicate(CardType.LAND));

            assertThat(players(entry, Subjects.playersThisWay(StepKind.DISCARD, nonland)))
                    .containsExactly(player2.getId());
            assertThat(players(entry, except(eachPlayer(), Subjects.playersThisWay(StepKind.DISCARD, nonland))))
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("A permanent filter names the controllers of the recorded permanents that match it")
        void permanentFilterNamesControllersOfMatchingPermanents() {
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.TAP, StepOutcome.ofObjects(List.of(forest.getId(), bears.getId()),
                    List.of(player1.getId(), player2.getId())));

            assertThat(players(entry, Subjects.playersThisWay(StepKind.TAP, new PermanentIsLandPredicate())))
                    .containsExactly(player1.getId());
            assertThat(players(entry, Subjects.playersThisWay(StepKind.TAP)))
                    .containsExactly(player1.getId(), player2.getId());
        }

        @Test
        @DisplayName("A minimum card count names only the players with at least that many matching recorded cards")
        void minimumCardsNamesPlayersWithEnoughMatchingCards() {
            Card shock = new Shock();
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(shock, bears));
            harness.setGraveyard(player2, List.of(giant, forest));
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DISCARD, StepOutcome.ofObjects(
                    List.of(shock.getId(), bears.getId(), giant.getId(), forest.getId()),
                    List.of(player1.getId(), player2.getId())));
            CardPredicate nonland = new com.github.laxika.magicalvibes.model.filter.CardNotPredicate(
                    new CardTypePredicate(CardType.LAND));

            assertThat(players(entry, Subjects.playersThisWay(StepKind.DISCARD, nonland, 2)))
                    .containsExactly(player1.getId());
            assertThat(players(entry, except(eachPlayer(), Subjects.playersThisWay(StepKind.DISCARD, nonland, 2))))
                    .containsExactly(player2.getId());
        }

        @Test
        @DisplayName("A minimum card count below one is refused")
        void minimumCardsBelowOneRefused() {
            assertThatThrownBy(() -> Subjects.playersThisWay(StepKind.DISCARD, new CardTypePredicate(CardType.LAND), 0))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A card filter is refused for a step whose players don't own its objects")
        void cardFilterRefusedForPermanentSteps() {
            assertThatThrownBy(() -> Subjects.playersThisWay(StepKind.SACRIFICE, new CardTypePredicate(CardType.LAND)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("ownedBy names only the cards of the players it names, a card exiled instead of discarded too")
        void ownedByNarrowsToOwners() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(bears));
            gd.addToExile(player1.getId(), giant);
            harness.setGraveyard(player2, List.of(forest));
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DISCARD, StepOutcome.ofObjects(
                    List.of(bears.getId(), giant.getId(), forest.getId()), List.of(player1.getId(), player2.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.ownedBy(Subjects.cardsThisWay(StepKind.DISCARD), you())))
                    .containsExactly(bears, giant);
            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.ownedBy(Subjects.cardsThisWay(StepKind.DISCARD), eachOpponent())))
                    .containsExactly(forest);
        }
    }

    @Nested
    @DisplayName("targetCard(filter, scope)")
    class TargetCardSubject {

        @Test
        @DisplayName("Names each target card in a graveyard of its scope that matches its filter")
        void namesEachMatchingTargetCard() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player2, List.of(bears, forest));
            StackEntry entry = entry(player1, null, null);
            entry.setTargetCardIds(List.of(bears.getId(), forest.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.targetCard(
                    new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.OPPONENT_GRAVEYARD)))
                    .containsExactly(bears);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.targetCard(
                    null, GraveyardSearchScope.OPPONENT_GRAVEYARD)))
                    .containsExactly(bears, forest);
        }

        @Test
        @DisplayName("Doesn't name a target card outside its scope or no longer in a graveyard")
        void skipsCardsOutsideTheScopeOrGone() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            StackEntry entry = entryTargetingCard(bears);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.targetCard(
                    null, GraveyardSearchScope.OPPONENT_GRAVEYARD))).isEmpty();
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.targetCard(
                    null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))).containsExactly(bears);

            harness.setGraveyard(player1, List.of());

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.targetCard(
                    null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))).isEmpty();
        }

        @Test
        @DisplayName("With several target-card subjects, each reads only the target given to it")
        void eachSubjectReadsItsOwnTarget() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(bears, forest));
            CardSubject creatureSlot = Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
            CardSubject anySlot = Subjects.targetCard(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
            CastCardEffect castCreature = CastCardEffect.of(creatureSlot);
            CastCardEffect castAny = CastCardEffect.of(anySlot);
            StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Test ability",
                    List.of(castCreature, castAny), (UUID) null, (UUID) null);
            gd.stack.add(entry);
            entry.setTargetCardIds(List.of(bears.getId(), forest.getId()));
            entry.setTargetCardIdsByEffect(Map.of(castCreature, List.of(bears.getId()), castAny,
                    List.of(forest.getId())));

            assertThat(subjects.cards(gd, entry, castCreature, creatureSlot)).containsExactly(bears);
            assertThat(subjects.cards(gd, entry, castAny, anySlot)).containsExactly(forest);
        }

        @Test
        @DisplayName("Judges \"with mana value X\" of a triggered ability by its event value")
        void bindsTheEventValue() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            StackEntry entry = entryTargetingCard(bears);
            CardSubject subject = Subjects.targetCard(new CardManaValueEqualsEventValuePredicate(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD);

            entry.setEventValue(2);
            assertThat(subjects.cards(gd, entry, EFFECT, subject)).containsExactly(bears);

            entry.setEventValue(3);
            assertThat(subjects.cards(gd, entry, EFFECT, subject)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Card subjects")
    class CardSubjects {

        @Test
        @DisplayName("inAGraveyard names the milled cards in any graveyard, not one a replacement exiled instead")
        void milledCardsInAGraveyard() {
            Card ownMilled = new GrizzlyBears();
            Card opponentMilled = new HillGiant();
            Card exiledInstead = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(ownMilled));
            harness.setGraveyard(player2, List.of(opponentMilled));
            gd.addToExile(player2.getId(), exiledInstead);
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(
                    List.of(ownMilled.getId(), opponentMilled.getId(), exiledInstead.getId()),
                    List.of(player1.getId(), player2.getId(), player2.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.MILL)))
                    .containsExactlyInAnyOrder(ownMilled, opponentMilled, exiledInstead);
            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.inAGraveyard(Subjects.cardsThisWay(StepKind.MILL))))
                    .containsExactlyInAnyOrder(ownMilled, opponentMilled);
        }

        @Test
        @DisplayName("lastOf names only the last of the cards a step moved, and nothing when it moved none")
        void lastOfTheCards() {
            Card first = new GrizzlyBears();
            Card last = new HillGiant();
            harness.setGraveyard(player1, List.of(last, first));
            StackEntry entry = entry(player1, null, null);
            CardSubject lastMilled = Subjects.lastOf(Subjects.cardsThisWay(StepKind.MILL));

            assertThat(subjects.cards(gd, entry, EFFECT, lastMilled)).isEmpty();
            entry.recordStep(StepKind.MILL, StepOutcome.ofObjects(List.of(first.getId(), last.getId()), List.of()));

            assertThat(subjects.cards(gd, entry, EFFECT, lastMilled)).containsExactly(last);
        }

        @Test
        @DisplayName("A filter over the cards an exile step exiled face down sees no characteristics")
        void faceDownExiledCardMatchesNoFilter() {
            Card bears = new GrizzlyBears();
            gd.addToExile(player2.getId(), bears, null, true);
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(bears.getId()), List.of(player2.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.EXILE))).containsExactly(bears);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.EXILE,
                    new CardTypePredicate(CardType.CREATURE)))).isEmpty();
        }

        @Test
        @DisplayName("exiledCards judges a face-down card without characteristics, even one its controller may look at")
        void exiledCardsJudgesFaceDownCardWithoutCharacteristics() {
            Card bears = new GrizzlyBears();
            gd.addToExile(player1.getId(), bears, null, true);
            gd.grantExileLookPermission(bears.getId(), player1.getId());
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.exiledCards(you(), new CardTypePredicate(CardType.CREATURE)))).isEmpty();
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledCards(you(), null))).containsExactly(bears);
        }

        @Test
        @DisplayName("exiledCardsAsYouSeeThem judges a face-down card its controller may look at by its face (CR 406.3)")
        void exiledCardsAsYouSeeThemJudgesLookedAtFaceDownCardByFace() {
            Card bears = new GrizzlyBears();
            gd.addToExile(player1.getId(), bears, null, true);
            gd.grantExileLookPermission(bears.getId(), player1.getId());
            gd.addExiledCardCounters(bears.getId(), CounterType.HATCHING, 1);
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledCardsAsYouSeeThem(you(),
                    new CardTypePredicate(CardType.CREATURE)))).containsExactly(bears);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledCardsAsYouSeeThem(you(),
                    new CardHasCounterInExilePredicate(CounterType.HATCHING)))).containsExactly(bears);
        }

        @Test
        @DisplayName("exiledCardsAsYouSeeThem still judges a face-down card its controller may not look at without characteristics (CR 406.3a)")
        void exiledCardsAsYouSeeThemHidesFaceDownCardsTheControllerMayNotLookAt() {
            Card hidden = new GrizzlyBears();
            Card seenByOpponent = new HillGiant();
            gd.addToExile(player1.getId(), hidden, null, true);
            gd.addToExile(player1.getId(), seenByOpponent, null, true);
            gd.grantExileLookPermission(seenByOpponent.getId(), player2.getId());
            Card faceUp = new HillGiant();
            gd.addToExile(player1.getId(), faceUp);
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledCardsAsYouSeeThem(you(),
                    new CardTypePredicate(CardType.CREATURE)))).containsExactly(faceUp);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledCardsAsYouSeeThem(you(), null)))
                    .containsExactlyInAnyOrder(hidden, seenByOpponent, faceUp);
        }

        @Test
        @DisplayName("The cards an exile step recorded are named while they are in exile, and not once they left")
        void exiledCardsWhileInExile() {
            Card bears = new GrizzlyBears();
            gd.addToExile(player2.getId(), bears);
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(bears.getId()), List.of(player2.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.EXILE))).containsExactly(bears);

            gd.removeFromExile(bears.getId());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.EXILE))).isEmpty();
        }

        @Test
        @DisplayName("A destroy step names the card its permanent became in the graveyard, and nothing once it moved on")
        void destroyedPermanentsCard() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            UUID permanentId = UUID.randomUUID();
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DESTROY, StepOutcome.ofObjects(List.of(permanentId), List.of(player2.getId()),
                    List.of(new MovedCard(permanentId, bears.getId(), Zone.GRAVEYARD, player2.getId()))));

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DESTROY)))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.GRAVEYARD, player2.getId()));

            gd.playerGraveyards.get(player2.getId()).remove(bears);
            gd.addToExile(player2.getId(), bears);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DESTROY))).isEmpty();
        }

        @Test
        @DisplayName("A destroyed token, which became no card, is not named")
        void destroyedTokenNamesNothing() {
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DESTROY, StepOutcome.ofObjects(List.of(UUID.randomUUID()),
                    List.of(player2.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DESTROY))).isEmpty();
        }

        @Test
        @DisplayName("A discarded card is named in its graveyard, or in exile where a replacement put it")
        void discardedCard() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            harness.setGraveyard(player1, List.of(bears));
            gd.addToExile(player1.getId(), giant);
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DISCARD, StepOutcome.ofObjects(List.of(bears.getId(), giant.getId()),
                    List.of(player1.getId())));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DISCARD)))
                    .containsExactly(bears, giant);
        }

        @Test
        @DisplayName("A step that moved no card names none, and a kind that moves no card is refused")
        void nothingRecordedAndRefusedKinds() {
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.EXILE))).isEmpty();
            assertThatThrownBy(() -> Subjects.cardsThisWay(StepKind.CREATE_TOKEN))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A drawn card is named in the hand it was drawn into only when no replacement changed its draw")
        void drawnCardOfAnUnreplacedDraw() {
            Card drawn = new GrizzlyBears();
            Card replacementDrawn = new HillGiant();
            harness.setHand(player1, List.of(drawn, replacementDrawn));
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.DRAW, StepOutcome.ofObjects(List.of(drawn.getId(), replacementDrawn.getId()),
                    List.of(player1.getId()),
                    List.of(gd.boundToStay(new MovedCard(drawn.getId(), drawn.getId(), Zone.HAND, player1.getId())))));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DRAW)))
                    .containsExactly(drawn);
            assertThat(Subjects.cardsThisWay(StepKind.DRAW).inHiddenZone()).isTrue();

            gd.playerHands.get(player1.getId()).remove(drawn);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.DRAW))).isEmpty();
        }

        @Test
        @DisplayName("A countered spell's card is named where the counter put it, and nothing once it moved on")
        void counteredSpellsCard() {
            Card bears = new GrizzlyBears();
            gd.addToExile(player2.getId(), bears);
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.COUNTER_SPELL, StepOutcome.ofObjects(List.of(bears.getId()),
                    List.of(player2.getId()), List.of(new MovedCard(bears.getId(), bears.getId(), Zone.EXILE,
                            player2.getId()))));

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.COUNTER_SPELL)))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.EXILE, player2.getId()));

            gd.removeFromExile(bears.getId());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsThisWay(StepKind.COUNTER_SPELL))).isEmpty();
        }

        @Test
        @DisplayName("The topmost matching card of a library is the first match from the top, in that library only")
        void topmostCardInYourLibrary() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            harness.setLibrary(player1, List.of(forest, bears, giant));
            harness.setLibrary(player2, List.of(new GrizzlyBears()));
            StackEntry entry = entry(player1, null, null);
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.topmostCardInYourLibrary(creature)))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.LIBRARY, player1.getId()));
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topmostCardInYourLibrary(null)))
                    .containsExactly(forest);

            harness.setLibrary(player1, List.of(forest));
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topmostCardInYourLibrary(creature))).isEmpty();
        }

        @Test
        @DisplayName("The top card of each named player's library is named, none for an empty library")
        void topCardOfLibrary() {
            Card forest = new Forest();
            Card giant = new HillGiant();
            harness.setLibrary(player1, List.of(forest, new GrizzlyBears()));
            harness.setLibrary(player2, List.of(giant, new Forest()));
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.topCardOfLibrary(Subjects.eachPlayer())))
                    .containsExactlyInAnyOrder(
                            new SubjectResolutionService.LocatedCard(forest, Zone.LIBRARY, player1.getId()),
                            new SubjectResolutionService.LocatedCard(giant, Zone.LIBRARY, player2.getId()));

            harness.setLibrary(player2, List.of());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topCardOfLibrary(Subjects.eachOpponent()))).isEmpty();
        }

        @Test
        @DisplayName("The cards an event put into a hand are named while there; a duplicate reads one that left as last known")
        void triggeringCardsInHand() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            harness.setHand(player1, List.of(bears, giant));
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCards(List.of(bears, giant));

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.triggeringCardsInHand()))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.HAND, player1.getId()),
                            new SubjectResolutionService.LocatedCard(giant, Zone.HAND, player1.getId()));

            harness.setHand(player1, List.of(giant));
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.triggeringCardsInHand())).containsExactly(giant);
            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.triggeringCardsInHand()))
                    .extracting(SubjectResolutionService.LocatedCard::card).containsExactly(bears, giant);
        }

        @Test
        @DisplayName("The cards a player owns are named in every zone, a permanent's as its physical card, no token")
        void cardsYouOwn() {
            Card inLibrary = new GrizzlyBears();
            Card inHand = new GrizzlyBears();
            Card inGraveyard = new GrizzlyBears();
            Card inExile = new GrizzlyBears();
            Card opponents = new GrizzlyBears();
            Card land = new Forest();
            harness.setLibrary(player1, List.of(inLibrary, land));
            harness.setHand(player1, List.of(inHand));
            harness.setGraveyard(player1, List.of(inGraveyard));
            harness.setGraveyard(player2, List.of(opponents));
            gd.addToExile(player1.getId(), inExile);
            Permanent onBattlefield = addCreatureReady(player1, new HillGiant());
            Card tokenCard = new GrizzlyBears();
            tokenCard.setToken(true);
            addCreatureReady(player1, tokenCard);
            StackEntry entry = entry(player1, null, null);
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsYouOwn(creature)))
                    .containsExactlyInAnyOrder(
                            new SubjectResolutionService.LocatedCard(inLibrary, Zone.LIBRARY, player1.getId()),
                            new SubjectResolutionService.LocatedCard(inHand, Zone.HAND, player1.getId()),
                            new SubjectResolutionService.LocatedCard(inGraveyard, Zone.GRAVEYARD, player1.getId()),
                            new SubjectResolutionService.LocatedCard(inExile, Zone.EXILE, player1.getId()),
                            new SubjectResolutionService.LocatedCard(onBattlefield.getOriginalCard(), Zone.BATTLEFIELD,
                                    player1.getId()));
        }

        @Test
        @DisplayName("A permanent that is a copy is judged as the copy and named as its own physical card")
        void cardsYouOwnNamesACopysPhysicalCard() {
            harness.setLibrary(player1, List.of());
            harness.setHand(player1, List.of());
            Card forest = new Forest();
            Permanent copying = harness.addToBattlefieldAndReturn(player1, forest);
            copying.setCard(new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.locatedCards(gd, entry, EFFECT,
                    Subjects.cardsYouOwn(new CardTypePredicate(CardType.CREATURE))))
                    .containsExactly(new SubjectResolutionService.LocatedCard(forest, Zone.BATTLEFIELD,
                            player1.getId()));
        }

        @Test
        @DisplayName("A target card is named while it is in a graveyard of its scope and matches its filter")
        void targetCard() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(bears, forest));
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);

            StackEntry onBears = entryTargetingCard(bears);
            assertThat(subjects.cards(gd, onBears, EFFECT,
                    Subjects.targetCard(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))).containsExactly(bears);
            assertThat(subjects.cards(gd, onBears, EFFECT,
                    Subjects.targetCard(creature, GraveyardSearchScope.OPPONENT_GRAVEYARD))).isEmpty();

            StackEntry onForest = entryTargetingCard(forest);
            assertThat(subjects.cards(gd, onForest, EFFECT,
                    Subjects.targetCard(creature, GraveyardSearchScope.CONTROLLERS_GRAVEYARD))).isEmpty();
        }

        @Test
        @DisplayName("Of several target groups moved together, each card is named only while its own group's text describes it")
        void severalTargetGroupsOfGraveyardCards() {
            Card forest = new Forest();
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(forest, bears));
            CardSubject both = Subjects.allOf(
                    Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                            GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly(),
                    Subjects.targetGraveyardCards(new CardTypePredicate(CardType.LAND),
                            GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1));
            CardEffect effect = new PutCardsIntoHandEffect(both);
            StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Two groups", List.of(effect));

            entry.setTargetCardIds(List.of(bears.getId(), forest.getId()));
            entry.setTargetCardGroupSizes(List.of(1, 1));
            assertThat(subjects.cards(gd, entry, effect, both)).containsExactly(bears, forest);

            entry.setTargetCardIds(List.of(forest.getId(), bears.getId()));
            assertThat(subjects.cards(gd, entry, effect, both)).isEmpty();
        }

        @Test
        @DisplayName("Target graveyard cards are every target still in a graveyard of the scope and matching, declaring no target")
        void targetGraveyardCards() {
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            Card giant = new HillGiant();
            Card left = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears, forest));
            harness.setGraveyard(player2, List.of(giant));
            gd.addToExile(player1.getId(), left);
            StackEntry entry = entry(player1, null, null);
            entry.setTargetCardIds(List.of(bears.getId(), forest.getId(), giant.getId(), left.getId()));
            CardPredicate creature = new CardTypePredicate(CardType.CREATURE);

            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 4)))
                    .containsExactly(bears, forest, giant);
            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.targetGraveyardCards(creature, GraveyardSearchScope.ALL_GRAVEYARDS, 4)))
                    .containsExactly(bears, giant);
            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 4)))
                    .containsExactly(bears, forest);
            assertThat(Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 4).declaresTarget())
                    .isFalse();
        }

        @Test
        @DisplayName("X target cards from target player's graveyard are the targets still in that graveyard and matching")
        void xTargetCardsFromTargetPlayersGraveyard() {
            Card forest = new Forest();
            Card giant = new HillGiant();
            Card left = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(forest, giant));
            gd.addToExile(player2.getId(), left);
            StackEntry entry = entry(player1, player2.getId(), null);
            entry.setTargetCardIds(List.of(forest.getId(), giant.getId(), left.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.xTargetCardsFromTargetPlayersGraveyard(null)))
                    .containsExactly(forest, giant);
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.xTargetCardsFromTargetPlayersGraveyard(
                    new CardTypePredicate(CardType.CREATURE)))).containsExactly(giant);
            assertThat(Subjects.xTargetCardsFromTargetPlayersGraveyard(null).declaresTarget()).isFalse();
        }

        @Test
        @DisplayName("Target graveyard cards name nothing while cards in graveyards can't be targeted")
        void targetGraveyardCardsNameNothingUnderGroundSeal() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears));
            harness.addToBattlefield(player2, new GroundSeal());
            StackEntry entry = entry(player1, null, null);
            entry.setTargetCardIds(List.of(bears.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT,
                    Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 4))).isEmpty();
        }

        @Test
        @DisplayName("The cards in your graveyard sharing a name with the target card include it and declare no target")
        void cardsInYourGraveyardSharingNameWithTargetCard() {
            Card bears = new GrizzlyBears();
            Card otherBears = new GrizzlyBears();
            Card giant = new HillGiant();
            Card opponentsBears = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(bears, giant, otherBears));
            harness.setGraveyard(player2, List.of(opponentsBears));
            StackEntry entry = entry(player1, null, null);
            entry.setTargetCardIds(List.of(bears.getId()));
            CardSubject sameName = Subjects.cardsInYourGraveyardSharingNameWith(
                    Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                            GraveyardSearchScope.CONTROLLERS_GRAVEYARD));

            assertThat(subjects.cards(gd, entry, EFFECT, sameName)).containsExactly(bears, otherBears);
            assertThat(sameName.declaresTarget()).isFalse();

            gd.playerGraveyards.get(player1.getId()).remove(bears);
            assertThat(subjects.cards(gd, entry, EFFECT, sameName)).isEmpty();
        }

        @Test
        @DisplayName("The cards an activated ability's cost exiled are named while they are in exile")
        void exiledAsCostNamesEveryCostExiledCard() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            gd.addToExile(player1.getId(), bears);
            gd.addToExile(player1.getId(), giant);
            StackEntry entry = entry(player1, null, null);
            entry.setActivatedAbilityExiledCardIds(List.of(bears.getId(), giant.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledAsCost())).containsExactly(bears, giant);

            gd.removeFromExile(bears.getId());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledAsCost())).containsExactly(giant);
        }

        @Test
        @DisplayName("An exception names a set's permanents but the excluded ones")
        void exceptExcludesPermanents() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(permanents(entry, except(controlledBy(you(), new PermanentIsCreaturePredicate()), source())))
                    .containsExactly(giant);
            assertThatThrownBy(() -> except(controlledBy(you(), new PermanentIsCreaturePredicate()), target()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("cardsToDuplicate()")
    class CardsToDuplicate {

        @Test
        @DisplayName("A permanent's card, else the card the entry last knew, and never a token")
        void permanentsCardElseLastKnown() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player1, new HillGiant());
            Card tokenCard = new Forest();
            tokenCard.setToken(true);
            Permanent token = harness.addToBattlefieldAndReturn(player1, tokenCard);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentIds(List.of(bears.getId(), giant.getId(), token.getId()));
            entry.rememberLastKnownPermanentCard(giant.getId(), giant.getCard());
            gd.playerBattlefields.get(player1.getId()).remove(giant);

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, triggeringAll()))
                    .containsExactly(bears.getCard(), giant.getCard());
        }

        @Test
        @DisplayName("A trigger event's permanent that has died since is read from the entry's snapshot of it")
        void diedTriggeringPermanentIsReadFromItsSnapshot() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentId(bears.getId());
            entry.setTriggeringPermanent(bears);
            gd.playerBattlefields.get(player1.getId()).remove(bears);

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, triggering())).singleElement()
                    .satisfies(card -> assertThat(card.getName()).isEqualTo("Grizzly Bears"));
        }

        @Test
        @DisplayName("cardsOf(triggeringSpell()) is the spell on the stack, else as it last existed there (CR 608.2h)")
        void triggeringSpellOnTheStackElseAsItLastExisted() {
            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player1.getId(),
                    spellCard.getName(), List.of());
            gd.stack.add(spell);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCardId(spellCard.getId());
            entry.setTriggeringSpell(spell);
            CardSubject thatSpell = Subjects.cardsOf(Subjects.triggeringSpell());

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, thatSpell)).singleElement()
                    .satisfies(located -> {
                        assertThat(located.card()).isSameAs(spellCard);
                        assertThat(located.zone()).isEqualTo(Zone.STACK);
                    });

            gd.stack.remove(spell);

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, thatSpell)).singleElement()
                    .satisfies(located -> {
                        assertThat(located.card().getName()).isEqualTo("Hill Giant");
                        assertThat(located.zone()).isEqualTo(Zone.STACK);
                    });
            assertThat(subjects.locatedCards(gd, entry, EFFECT, thatSpell)).isEmpty();
        }

        @Test
        @DisplayName("cardsOf(triggeringSpell()) of a spell cast face down has only its face-down values")
        void triggeringSpellCastFaceDown() {
            Card spellCard = new HillGiant();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player1.getId(),
                    spellCard.getName(), List.of());
            spell.setCastFaceDown(true);
            gd.stack.add(spell);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCardId(spellCard.getId());

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.cardsOf(Subjects.triggeringSpell())))
                    .singleElement()
                    .satisfies(located -> {
                        assertThat(located.card().getName()).isEmpty();
                        assertThat(located.card().getPower()).isEqualTo(2);
                        assertThat(located.card().getToughness()).isEqualTo(2);
                    });
        }

        @Test
        @DisplayName("cardsOf(triggeringSpell()) of a copy of a spell is its copiable values, also once it has left (CR 707.10)")
        void triggeringSpellThatIsACopy() {
            Card copyCard = new HillGiant();
            StackEntry copy = new StackEntry(StackEntryType.CREATURE_SPELL, copyCard, player2.getId(),
                    copyCard.getName(), List.of());
            copy.setCopy(true);
            gd.stack.add(copy);
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCardId(copyCard.getId());
            entry.setTriggeringSpell(copy);
            CardSubject thatSpell = Subjects.cardsOf(Subjects.triggeringSpell());

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, thatSpell)).singleElement()
                    .satisfies(located -> {
                        assertThat(located.card()).isSameAs(copyCard);
                        assertThat(located.ownerId()).isEqualTo(player2.getId());
                    });

            gd.stack.remove(copy);

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, thatSpell)).singleElement()
                    .satisfies(located -> {
                        assertThat(located.card().getName()).isEqualTo("Hill Giant");
                        assertThat(located.ownerId()).isEqualTo(player2.getId());
                    });
        }

        @Test
        @DisplayName("A face-down permanent's card has only its face-down values")
        void faceDownPermanentHasItsFaceDownValues() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            bears.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringPermanentIds(List.of(bears.getId()));

            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, triggeringAll())).singleElement()
                    .satisfies(card -> {
                        assertThat(card.getName()).isEmpty();
                        assertThat(card.getPower()).isEqualTo(2);
                        assertThat(card.getToughness()).isEqualTo(2);
                        assertThat(card).isNotSameAs(bears.getCard());
                    });
        }
    }

    @Nested
    @DisplayName("mostVoted() / votedFor() / mostVotedCards() / playersWithNoVotes()")
    class Voted {

        private void recordVotes(StackEntry entry, StepOutcome.Vote... votes) {
            entry.recordStep(StepKind.VOTE, StepOutcome.ofVotes(List.of(votes)));
        }

        private StepOutcome.Vote permanentVote(Player voter, Permanent permanent) {
            return new StepOutcome.Vote(voter.getId(), StepOutcome.Vote.PERMANENT + permanent.getId(),
                    permanent.getId());
        }

        @Test
        @DisplayName("mostVoted() is every permanent tied for the most votes, still on the battlefield")
        void mostVotedIsEveryPermanentTiedForMost() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent other = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            recordVotes(entry, permanentVote(player1, bears), permanentVote(player2, giant));

            assertThat(permanents(entry, Subjects.mostVoted())).containsExactly(bears, giant);

            recordVotes(entry, permanentVote(player1, bears), permanentVote(player2, bears),
                    permanentVote(player2, giant));

            assertThat(permanents(entry, Subjects.mostVoted())).containsExactly(bears);
            assertThat(permanents(entry, Subjects.votedFor())).containsExactly(bears, giant).doesNotContain(other);

            leaveBattlefield(bears);

            assertThat(permanents(entry, Subjects.mostVoted())).isEmpty();
        }

        @Test
        @DisplayName("Nothing has the most votes when no vote was cast")
        void noVotesNamesNothing() {
            addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            recordVotes(entry);

            assertThat(permanents(entry, Subjects.mostVoted())).isEmpty();
            assertThat(players(entry, Subjects.playersWithNoVotes()))
                    .containsExactly(player1.getId(), player2.getId());
        }

        @Test
        @DisplayName("playersWithNoVotes() is every player in the game no vote named")
        void playersWithNoVotes() {
            StackEntry entry = entry(player1, null, null);
            recordVotes(entry,
                    new StepOutcome.Vote(player1.getId(), StepOutcome.Vote.PLAYER + player2.getId(), player2.getId()),
                    new StepOutcome.Vote(player2.getId(), StepOutcome.Vote.PLAYER + player2.getId(), player2.getId()));

            assertThat(players(entry, Subjects.playersWithNoVotes())).containsExactly(player1.getId());
        }

        @Test
        @DisplayName("mostVotedCards() names the most-voted cards while they are still in the graveyard")
        void mostVotedCardsStayInTheGraveyard() {
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            harness.setGraveyard(player1, List.of(bears, giant));
            StackEntry entry = entry(player1, null, null);
            recordVotes(entry,
                    new StepOutcome.Vote(player1.getId(), StepOutcome.Vote.CARD + bears.getId(), bears.getId()),
                    new StepOutcome.Vote(player2.getId(), StepOutcome.Vote.CARD + bears.getId(), bears.getId()),
                    new StepOutcome.Vote(player2.getId(), StepOutcome.Vote.CARD + giant.getId(), giant.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.mostVotedCards())).containsExactly(bears);

            gd.playerGraveyards.get(player1.getId()).remove(bears);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.mostVotedCards())).isEmpty();
        }
    }

    @Nested
    @DisplayName("enchantedCard(): the graveyard card the source Aura enchants")
    class EnchantedCard {

        private Permanent auraOn(Card enchanted) {
            Permanent aura = harness.addToBattlefieldAndReturn(player1, new Pacifism());
            aura.setAttachedTo(enchanted.getId());
            return aura;
        }

        @Test
        @DisplayName("Names the enchanted card in its graveyard, and nothing once it has left")
        void namesTheEnchantedCardInItsGraveyard() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            Permanent aura = auraOn(bears);
            StackEntry entry = entry(player1, null, aura.getId());

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.enchantedCard()))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.GRAVEYARD, player2.getId()));

            gd.playerGraveyards.get(player2.getId()).remove(bears);

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.enchantedCard())).isEmpty();
        }

        @Test
        @DisplayName("Reads an Aura that left from its last-known attachment; a copy reads a card that left as last known")
        void auraThatLeftStillIdentifiesTheCard() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            Permanent aura = auraOn(bears);
            StackEntry entry = entry(player1, null, aura.getId());
            entry.setSourcePermanentSnapshot(aura);
            gd.playerBattlefields.get(player1.getId()).remove(aura);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.enchantedCard())).containsExactly(bears);

            gd.playerGraveyards.get(player2.getId()).remove(bears);
            gd.addToExile(player2.getId(), bears);

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.enchantedCard())).isEmpty();
            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.enchantedCard()))
                    .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.GRAVEYARD, player2.getId()));
        }

        @Test
        @DisplayName("An Aura that enchanted nothing names no card")
        void unattachedAuraNamesNothing() {
            Card bears = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(bears));
            Permanent aura = harness.addToBattlefieldAndReturn(player1, new Pacifism());
            StackEntry entry = entry(player1, null, aura.getId());

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.enchantedCard())).isEmpty();
            assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.enchantedCard())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Static card subjects")
    class StaticCardSubjects {

        private static final SubjectResolutionService.ExiledCardReads TYPE_READS = (card, ownerId, filter) ->
                filter instanceof CardTypePredicate type && card.hasType(type.cardType());

        private List<Card> named(Permanent source, CardSubject cards) {
            return SubjectResolutionService.namedCards(gd, source, player1.getId(), cards, TYPE_READS).stream()
                    .map(SubjectResolutionService.LocatedCard::card)
                    .toList();
        }

        private void linkExile(Card card, String abilityLink) {
            gd.exiledCards.replaceAll(exiled -> exiled.card().getId().equals(card.getId())
                    ? exiled.withAbilityLink(abilityLink) : exiled);
        }

        @Test
        @DisplayName("exiledCardsAsYouSeeThem has no static form")
        void exiledCardsAsYouSeeThemHasNoStaticForm() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            gd.addToExile(player1.getId(), new HillGiant());

            assertThatThrownBy(() -> named(source, Subjects.exiledCardsAsYouSeeThem(you(), null)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("exiledWithSourceBy names only the cards the linked ability exiled with the source (CR 607.2a)")
        void exiledWithSourceByReadsOneLinkedAbility() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card printed = new HillGiant();
            Card gained = new GrizzlyBears();
            Card elsewhere = new RuneclawBear();
            gd.addToExile(player2.getId(), printed, source.getId());
            gd.addToExile(player2.getId(), gained, source.getId());
            gd.addToExile(player2.getId(), elsewhere);
            linkExile(printed, "printed");
            linkExile(gained, "gained:printed");

            assertThat(named(source, Subjects.exiledWithSourceBy("printed", null))).containsExactly(printed);
            assertThat(named(source, Subjects.exiledWithSource())).containsExactlyInAnyOrder(printed, gained);
        }

        @Test
        @DisplayName("lastChosenExiledWithSource names the card the linked choice last chose while it is still exiled with the source")
        void lastChosenExiledWithSourceNamesTheChosenCardWhileExiled() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card chosen = new HillGiant();
            Card other = new GrizzlyBears();
            gd.addToExile(player2.getId(), chosen, source.getId());
            gd.addToExile(player2.getId(), other, source.getId());

            assertThat(named(source, Subjects.lastChosenExiledWithSource())).isEmpty();

            source.setLinkedChoice(LinkedChoice.CHOSEN_EXILED_CARD, chosen.getId());

            assertThat(named(source, Subjects.lastChosenExiledWithSource())).containsExactly(chosen);

            gd.removeFromExile(chosen.getId());

            assertThat(named(source, Subjects.lastChosenExiledWithSource())).isEmpty();
        }

        @Test
        @DisplayName("lastChosenExiledWithSource of a gained ability names only the card chosen under its gain")
        void lastChosenExiledWithSourceOfGainedAbilityReadsItsGainOnly() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card ownChoice = new HillGiant();
            Card gainedChoice = new GrizzlyBears();
            gd.addToExile(player2.getId(), ownChoice, source.getId());
            gd.addToExile(player2.getId(), gainedChoice, source.getId());
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            source.setLinkedChoice(LinkedChoice.CHOSEN_EXILED_CARD, ownChoice.getId());
            source.setLinkedChoice(LinkedChoice.CHOSEN_EXILED_CARD, gainedChoice.getId(), gainLink);
            StackEntry own = entry(player1, null, source.getId());
            StackEntry gained = entry(player1, null, source.getId());
            gained.setGainLink(gainLink);
            StackEntry gainedElsewhere = entry(player1, null, source.getId());
            gainedElsewhere.setGainLink(LinkedScope.gainLink(UUID.randomUUID()));

            assertThat(subjects.cards(gd, own, EFFECT, Subjects.lastChosenExiledWithSource()))
                    .containsExactly(ownChoice);
            assertThat(subjects.cards(gd, gained, EFFECT, Subjects.lastChosenExiledWithSource()))
                    .containsExactly(gainedChoice);
            assertThat(subjects.cards(gd, gainedElsewhere, EFFECT, Subjects.lastChosenExiledWithSource())).isEmpty();
        }

        @Test
        @DisplayName("topOf names the first of the cards exiled with the source, in exile order, and none from an empty pile")
        void topOfNamesTheFirstCardOfThePile() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card top = new HillGiant();
            Card below = new GrizzlyBears();
            gd.addToExile(player2.getId(), new RuneclawBear());
            gd.addToExile(player2.getId(), top, source.getId());
            gd.addToExile(player2.getId(), below, source.getId());
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topOf(Subjects.exiledWithSource())))
                    .containsExactly(top);
            gd.removeFromExile(top.getId());
            gd.removeFromExile(below.getId());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.topOf(Subjects.exiledWithSource()))).isEmpty();
        }

        @Test
        @DisplayName("exiledWithSourceUnlinked names only the cards exiled with the source under no ability link")
        void exiledWithSourceUnlinkedSkipsLinkedCards() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card imprinted = new HillGiant();
            Card linked = new GrizzlyBears();
            Card elsewhere = new RuneclawBear();
            gd.addToExile(player2.getId(), imprinted, source.getId());
            gd.addToExile(player2.getId(), linked, source.getId());
            gd.addToExile(player2.getId(), elsewhere);
            linkExile(linked, "gained");
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledWithSourceUnlinked(null)))
                    .containsExactly(imprinted);
            assertThat(named(source, Subjects.exiledWithSourceUnlinked(null))).containsExactly(imprinted);
        }

        @Test
        @DisplayName("exiledWithSource names only the cards exiled under the reading ability's copy effect (CR 707.7)")
        void exiledWithSourceReadsOnlyItsCopyEffect() {
            UUID copyScope = UUID.randomUUID();
            Card asCopy = new GrizzlyBears();
            asCopy.setCopyScopeId(copyScope);
            Permanent source = addCreatureReady(player1, asCopy);
            Card beforeTheCopy = new HillGiant();
            Card byTheCopy = new RuneclawBear();
            gd.addToExile(player2.getId(), beforeTheCopy, source.getId());
            gd.addToExile(player2.getId(), byTheCopy, source.getId());
            gd.exiledCards.replaceAll(exiled -> exiled.card() == beforeTheCopy
                    ? exiled.withSource(source.getId(), null) : exiled);

            assertThat(named(source, Subjects.exiledWithSource())).containsExactly(byTheCopy);
            assertThat(subjects.cards(gd, entry(player1, null, source.getId()), EFFECT, Subjects.exiledWithSource()))
                    .containsExactly(byTheCopy);
            StackEntry fromBeforeTheCopy = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(),
                    "Test ability", List.of(EFFECT), null, source.getId());
            assertThat(subjects.cards(gd, fromBeforeTheCopy, EFFECT, Subjects.exiledWithSource()))
                    .containsExactly(beforeTheCopy);
        }

        @Test
        @DisplayName("A resolving exiledWithSourceBy reads the same link")
        void resolvingExiledWithSourceByReadsTheLink() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card printed = new HillGiant();
            Card gained = new GrizzlyBears();
            gd.addToExile(player2.getId(), printed, source.getId());
            gd.addToExile(player2.getId(), gained, source.getId());
            linkExile(printed, "printed");
            StackEntry entry = entry(player1, null, source.getId());

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.exiledWithSourceBy("printed", null)))
                    .containsExactly(printed);
        }

        @Test
        @DisplayName("cardsInYourGraveyard names the matching cards in the controller's graveyard only")
        void graveyardSetOfTheController() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card bears = new GrizzlyBears();
            Card forest = new Forest();
            harness.setGraveyard(player1, List.of(bears, forest));
            harness.setGraveyard(player2, List.of(new HillGiant()));

            assertThat(named(source, Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE))))
                    .containsExactly(bears);
        }

        @Test
        @DisplayName("cardsInGraveyards of the triggering spell's name names the cards of every graveyard with that name")
        void graveyardSetWithTheTriggeringSpellsName() {
            Permanent source = addCreatureReady(player1, new HillGiant());
            Card mine = new GrizzlyBears();
            Card theirs = new GrizzlyBears();
            harness.setGraveyard(player1, List.of(mine, new HillGiant()));
            harness.setGraveyard(player2, List.of(theirs, new Forest()));
            StackEntry entry = entry(player1, null, source.getId());
            entry.setTriggeringSpell(new StackEntry(new GrizzlyBears(), player2.getId()));

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.cardsInGraveyards(Subjects.eachPlayer(),
                    new CardSharesNameWithTriggeringSpellPredicate()))).containsExactlyInAnyOrder(mine, theirs);
        }

        @Test
        @DisplayName("cardsInGraveyards over each player names the matching cards of every graveyard")
        void graveyardSetOfEachPlayer() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card bears = new GrizzlyBears();
            Card giant = new HillGiant();
            harness.setGraveyard(player1, List.of(bears));
            harness.setGraveyard(player2, List.of(giant, new Forest()));

            assertThat(named(source, Subjects.cardsInGraveyards(Subjects.eachPlayer(),
                    new CardTypePredicate(CardType.CREATURE)))).containsExactlyInAnyOrder(bears, giant);
        }

        @Test
        @DisplayName("topmostCardInYourLibrary with no filter names the top card of the controller's library")
        void topCardOfTheControllersLibrary() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card forest = new Forest();
            harness.setLibrary(player1, List.of(forest, new GrizzlyBears()));
            harness.setLibrary(player2, List.of(new HillGiant()));

            assertThat(named(source, Subjects.topmostCardInYourLibrary(null))).containsExactly(forest);
        }

        @Test
        @DisplayName("A subject that reads a stack entry has no static form")
        void stackSubjectHasNoStaticForm() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());

            assertThatThrownBy(() -> named(source, Subjects.cardsThisWay(StepKind.EXILE)))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("bindChosenValues")
    class BindChosenValues {

        private PredicateEvaluationService predicates() {
            return GameTestEngineContext.get().getBean(PredicateEvaluationService.class);
        }

        @Test
        @DisplayName("Writes the type this resolution chose into a permanent filter, which keeps it after the resolution")
        void bindsTheTypeChosenThisResolution() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.setChosenSubtype(CardSubtype.BEAR);

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentHasTypeChosenThisResolutionPredicate())));
            gd.stack.remove(entry);

            assertThat(predicates().matchesPermanentPredicate(gd, bears, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, giant, bound)).isFalse();
        }

        @Test
        @DisplayName("Writes the color chosen earlier in the resolution into a permanent filter, which keeps it once the entry is gone")
        void bindsTheColorChosenThisResolution() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.getChosenColors().put(player1.getId(), CardColor.RED);

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    new PermanentHasChosenSpellColorPredicate());
            gd.stack.remove(entry);

            assertThat(predicates().matchesPermanentPredicate(gd, giant, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, bears, bound)).isFalse();
        }

        @Test
        @DisplayName("Writes every type the players chose into a permanent filter: \"of a type chosen this way\"")
        void bindsEachPlayersChosenType() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent giant = addCreatureReady(player2, new HillGiant());
            Permanent elf = addCreatureReady(player1, new LlanowarElves());
            StackEntry entry = entry(player1, null, null);
            entry.getChosenSubtypes().put(player1.getId(), CardSubtype.BEAR);
            entry.getChosenSubtypes().put(player2.getId(), CardSubtype.GIANT);

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    new PermanentHasTypeChosenThisResolutionPredicate());
            gd.stack.remove(entry);

            assertThat(predicates().matchesPermanentPredicate(gd, bears, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, giant, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, elf, bound)).isFalse();
        }

        @Test
        @DisplayName("Writes the color each controller chose into a permanent filter, each permanent judged by its own controller's")
        void bindsTheColorItsControllerChose() {
            Permanent yourBears = addCreatureReady(player1, new GrizzlyBears());
            Permanent theirBears = addCreatureReady(player2, new GrizzlyBears());
            Permanent theirGiant = addCreatureReady(player2, new HillGiant());
            StackEntry entry = entry(player1, null, null);
            entry.getChosenColors().put(player1.getId(), CardColor.GREEN);
            entry.getChosenColors().put(player2.getId(), CardColor.RED);

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    PermanentHasChosenSpellColorPredicate.chosenByItsController());

            assertThat(predicates().matchesPermanentPredicate(gd, yourBears, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, theirGiant, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, theirBears, bound)).isFalse();
        }

        @Test
        @DisplayName("A color leaf with no color chosen matches nothing")
        void unchosenColorMatchesNothing() {
            Permanent giant = addCreatureReady(player2, new HillGiant());

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry(player1, null, null), EFFECT,
                    new PermanentHasChosenSpellColorPredicate());

            assertThat(predicates().matchesPermanentPredicate(gd, giant, bound)).isFalse();
        }

        @Test
        @DisplayName("A type leaf with nothing chosen matches nothing")
        void unchosenTypeMatchesNothing() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry(player1, null, null), EFFECT,
                    new PermanentHasTypeChosenThisResolutionPredicate());

            assertThat(predicates().matchesPermanentPredicate(gd, bears, bound)).isFalse();
        }

        @Test
        @DisplayName("Binds the players a subject names now: a creature that player gains later matches, another's doesn't")
        void bindsTheChosenPlayer() {
            Permanent yours = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, null);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofAmount(1, List.of(player2.getId())));

            PermanentPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    new PermanentControlledByPlayersPredicate(Subjects.playersThisWay(StepKind.CHOOSE)));
            Permanent later = addCreatureReady(player2, new HillGiant());

            assertThat(predicates().matchesPermanentPredicate(gd, later, bound)).isTrue();
            assertThat(predicates().matchesPermanentPredicate(gd, yours, bound)).isFalse();
        }

        @Test
        @DisplayName("Reads the source's chosen card type as it last existed once the source has left")
        void bindsTheSourcesChosenCardTypeFromItsSnapshot() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            source.setChosenCardType(CardType.CREATURE);
            StackEntry entry = entry(player1, null, source.getId());
            entry.setSourcePermanentSnapshot(new Permanent(source));
            leaveBattlefield(source);

            CardPredicate bound = subjects.bindChosenValues(gd, entry, EFFECT,
                    new CardHasSourceChosenCardTypePredicate());

            assertThat(predicates().matchesCardPredicate(new HillGiant(), bound, null, gd, player1.getId())).isTrue();
            assertThat(predicates().matchesCardPredicate(new Forest(), bound, null, gd, player1.getId())).isFalse();
        }

        @Test
        @DisplayName("Reads the source's chosen subtype into a card filter")
        void bindsTheSourcesChosenSubtype() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            source.setChosenSubtype(CardSubtype.GIANT);

            CardPredicate bound = subjects.bindChosenValues(gd, entry(player1, null, source.getId()), EFFECT,
                    new CardHasSourceChosenSubtypePredicate(false));

            assertThat(predicates().matchesCardPredicate(new HillGiant(), bound, null, gd, player1.getId())).isTrue();
            assertThat(predicates().matchesCardPredicate(new GrizzlyBears(), bound, null, gd, player1.getId())).isFalse();
        }
    }

    @Nested
    @DisplayName("cardsOf() and sourceObjectCard(): a perpetual change's \"it\" (CR 400.7)")
    class PerpetualObjects {

        @Test
        @DisplayName("cardsOf(source()) names the source permanent's card while it is that permanent, nothing once it left")
        void cardsOfSourcePermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsOf(source())))
                    .singleElement()
                    .satisfies(located -> {
                        assertThat(located.card()).isSameAs(bears.getCard());
                        assertThat(located.zone()).isEqualTo(Zone.BATTLEFIELD);
                    });

            leaveBattlefield(bears);

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsOf(source()))).isEmpty();
        }

        @Test
        @DisplayName("cardsOf(triggeringSpell()) names nothing once the spell has left the stack")
        void cardsOfTriggeringSpellThatLeft() {
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringCardId(new GrizzlyBears().getId());

            assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.cardsOf(Subjects.triggeringSpell())))
                    .isEmpty();
        }

        @Test
        @DisplayName("sourceObjectCard() names a battlefield ability's card while it is the permanent, not the card it became in a graveyard")
        void sourceObjectCardOfBattlefieldAbility() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            StackEntry entry = entry(player1, null, bears.getId());

            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.sourceObjectCard())).containsExactly(bears.getCard());

            leaveBattlefield(bears);

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
            assertThat(subjects.cards(gd, entry, EFFECT, Subjects.sourceObjectCard())).isEmpty();
        }
    }

    @Nested
    @DisplayName("namesCardOutsideTheBattlefield and namesCardsOf")
    class CardsOutsideTheBattlefield {

        private static final SubjectResolutionService.ExiledCardReads TYPE_READS = (card, ownerId, filter) ->
                filter instanceof CardTypePredicate type && card.hasType(type.cardType());

        private final CardSubject creatures = Subjects.cardsOutsideTheBattlefield(you(), you(),
                new CardTypePredicate(CardType.CREATURE));

        private boolean names(Permanent source, Card card, Zone zone, UUID ownerId, UUID spellControllerId,
                              CardSubject cards) {
            return SubjectResolutionService.namesCardOutsideTheBattlefield(source, player1.getId(), card, zone,
                    ownerId, spellControllerId, cards, TYPE_READS);
        }

        @Test
        @DisplayName("Names a matching card the controller owns in any zone but the battlefield")
        void namesOwnedCardOffTheBattlefield() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card bears = new GrizzlyBears();

            assertThat(names(source, bears, null, player1.getId(), null, creatures)).isTrue();
            assertThat(names(source, bears, Zone.LIBRARY, player1.getId(), null, creatures)).isTrue();
            assertThat(names(source, bears, Zone.BATTLEFIELD, player1.getId(), null, creatures)).isFalse();
            assertThat(names(source, new Forest(), null, player1.getId(), null, creatures)).isFalse();
            assertThat(names(source, bears, null, player2.getId(), null, creatures)).isFalse();
        }

        @Test
        @DisplayName("Names a spell by its controller or its card by its owner")
        void namesSpellByControllerOrOwner() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card bears = new GrizzlyBears();
            CardSubject spellsOnly = Subjects.cardsOutsideTheBattlefield(null, you(), null);
            CardSubject cardsOnly = Subjects.cardsOutsideTheBattlefield(you(), null, null);

            assertThat(names(source, bears, Zone.STACK, player2.getId(), player1.getId(), spellsOnly)).isTrue();
            assertThat(names(source, bears, Zone.STACK, player1.getId(), player2.getId(), spellsOnly)).isFalse();
            assertThat(names(source, bears, Zone.STACK, player1.getId(), player2.getId(), cardsOnly)).isTrue();
            assertThat(names(source, bears, Zone.STACK, player2.getId(), player1.getId(), cardsOnly)).isFalse();
        }

        @Test
        @DisplayName("A token is named only as a spell, never as a card")
        void tokenNamedOnlyAsSpell() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Card token = new GrizzlyBears();
            token.setToken(true);

            assertThat(names(source, token, Zone.STACK, player1.getId(), player1.getId(),
                    Subjects.cardsOutsideTheBattlefield(you(), null, null))).isFalse();
            assertThat(names(source, token, Zone.STACK, player1.getId(), player1.getId(),
                    Subjects.cardsOutsideTheBattlefield(null, you(), null))).isTrue();
        }

        @Test
        @DisplayName("cardsInYourLibrary names only a matching card in its owner's library")
        void inLibraryNamesOnlyLibraryCards() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            CardSubject lands = Subjects.cardsInYourLibrary(new CardTypePredicate(CardType.LAND));

            assertThat(names(source, new Forest(), Zone.LIBRARY, player1.getId(), null, lands)).isTrue();
            assertThat(names(source, new Forest(), null, player1.getId(), null, lands)).isFalse();
            assertThat(names(source, new Forest(), Zone.LIBRARY, player2.getId(), null, lands)).isFalse();
        }

        @Test
        @DisplayName("namesCardsOf judges a player as an owner or a spell controller")
        void namesCardsOfJudgesPlayers() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());

            assertThat(SubjectResolutionService.namesCardsOf(source, player1.getId(), player1.getId(), creatures))
                    .isTrue();
            assertThat(SubjectResolutionService.namesCardsOf(source, player1.getId(), player2.getId(), creatures))
                    .isFalse();
            assertThat(SubjectResolutionService.namesCardsOf(source, player1.getId(), player2.getId(),
                    Subjects.allCardsOutsideTheBattlefield())).isTrue();
        }
    }

    @Nested
    @DisplayName("lockDuration(duration)")
    class LockDuration {

        @Test
        @DisplayName("Locks a tracked permanent and a measured-from player to what they name now")
        void locksWhatTheSubjectsNameNow() {
            Permanent source = addCreatureReady(player1, new GrizzlyBears());
            Permanent tracked = addCreatureReady(player2, new GrizzlyBears());
            StackEntry entry = entry(player1, tracked.getId(), source.getId());
            Duration written = Duration.WHILE_SOURCE_CONTROLLED.tracking(Subjects.target())
                    .measuredFrom(Subjects.controllerOf(Subjects.target()));

            Duration locked = subjects.lockDuration(gd, entry, EFFECT, written);

            assertThat(locked).isEqualTo(Duration.WHILE_SOURCE_CONTROLLED.locked(tracked.getId(), player2.getId()));
            assertThat(locked.unanchored()).isEqualTo(Duration.WHILE_SOURCE_CONTROLLED);
        }

        @Test
        @DisplayName("A duration with no anchor, or a locked one, stays as it is")
        void unanchoredAndLockedDurationsStay() {
            StackEntry entry = entry(player1, null, null);
            Duration locked = Duration.UNTIL_YOUR_NEXT_TURN.locked(null, player2.getId());

            assertThat(subjects.lockDuration(gd, entry, EFFECT, Duration.UNTIL_END_OF_TURN))
                    .isSameAs(Duration.UNTIL_END_OF_TURN);
            assertThat(subjects.lockDuration(gd, entry, EFFECT, locked)).isSameAs(locked);
        }

        @Test
        @DisplayName("Names nothing when the tracked permanent can't be found: the duration never starts")
        void tracksNothingWhenTheSubjectNamesNone() {
            StackEntry entry = entry(player1, null, null);

            assertThat(subjects.lockDuration(gd, entry, EFFECT,
                    Duration.WHILE_SOURCE_REMAINS_TAPPED.tracking(Subjects.triggering()))).isNull();
        }
    }

    @Nested
    @DisplayName("votedForAChoiceYouVotedFor(players) / votedForAChoiceYouDidNotVoteFor(players)")
    class VotedForAChoice {

        private StackEntry afterVote(Map<UUID, Set<String>> votes) {
            StackEntry entry = entry(player1, null, null);
            entry.setTriggeringVotingResult(new VotingResult(votes));
            return entry;
        }

        @Test
        @DisplayName("Names an opponent who voted for the controller's choice only among those who voted with them")
        void sharedChoice() {
            StackEntry entry = afterVote(Map.of(player1.getId(), Set.of("time"), player2.getId(), Set.of("time")));

            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(eachOpponent())))
                    .containsExactly(player2.getId());
            assertThat(players(entry, Subjects.votedForAChoiceYouDidNotVoteFor(eachOpponent()))).isEmpty();
        }

        @Test
        @DisplayName("Names an opponent who voted for another choice only among those who voted against the controller")
        void differentChoice() {
            StackEntry entry = afterVote(Map.of(player1.getId(), Set.of("time"), player2.getId(), Set.of("knowledge")));

            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(eachOpponent()))).isEmpty();
            assertThat(players(entry, Subjects.votedForAChoiceYouDidNotVoteFor(eachOpponent())))
                    .containsExactly(player2.getId());
        }

        @Test
        @DisplayName("Names an opponent with votes for both kinds of choice in both sets")
        void severalVotes() {
            StackEntry entry = afterVote(Map.of(player1.getId(), Set.of("time"),
                    player2.getId(), Set.of("time", "knowledge")));

            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(eachOpponent())))
                    .containsExactly(player2.getId());
            assertThat(players(entry, Subjects.votedForAChoiceYouDidNotVoteFor(eachOpponent())))
                    .containsExactly(player2.getId());
        }

        @Test
        @DisplayName("Names only players of its set, the controller among them when the set includes them")
        void onlyPlayersOfItsSet() {
            StackEntry entry = afterVote(Map.of(player1.getId(), Set.of("time"), player2.getId(), Set.of("time")));

            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(eachPlayer())))
                    .containsExactly(player1.getId(), player2.getId());
            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(you())))
                    .containsExactly(player1.getId());
        }

        @Test
        @DisplayName("Names no player who didn't vote, and nobody without a triggering vote")
        void nonVotersAndNoVote() {
            StackEntry entry = afterVote(Map.of(player1.getId(), Set.of("time")));

            assertThat(players(entry, Subjects.votedForAChoiceYouVotedFor(eachOpponent()))).isEmpty();
            assertThat(players(entry, Subjects.votedForAChoiceYouDidNotVoteFor(eachOpponent()))).isEmpty();
            assertThat(players(entry(player1, null, null), Subjects.votedForAChoiceYouVotedFor(eachPlayer())))
                    .isEmpty();
        }
    }

    @Test
    @DisplayName("A set of the players a resolution fixed names their creatures only, without a source to ask")
    void staticSetOfFixedPlayers() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentSubject oneFixed = Subjects.controlledBy(Subjects.player(player2.getId()),
                new PermanentIsCreaturePredicate());
        PermanentSubject bothFixed = Subjects.controlledBy(new PlayerSubject.AllOf(List.of(
                Subjects.player(player1.getId()), Subjects.player(player2.getId()))), new PermanentIsCreaturePredicate());

        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), player2.getId(), theirs, oneFixed)).isTrue();
        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), player1.getId(), own, oneFixed)).isFalse();
        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), null, theirs, oneFixed)).isTrue();
        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), null, own, oneFixed)).isFalse();
        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), player1.getId(), own, bothFixed)).isTrue();
        assertThat(gqs.staticSubjectNames(gd, null, player1.getId(), player2.getId(), theirs, bothFixed)).isTrue();
    }

    @Test
    @DisplayName("Each spell and ability your opponents control: theirs on the stack, and the players who control them")
    void spellsAndAbilitiesOnTheStack() {
        StackEntry resolving = entry(player1, null, null);
        StackEntry own = entry(player1, null, null);
        StackEntry ability = entry(player2, null, null);
        StackEntry spell = new StackEntry(com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                new Shock(), player2.getId(), "Shock", List.of());
        gd.stack.add(spell);
        PermanentSubject theirs = Subjects.spellsAndAbilitiesControlledBy(eachOpponent());

        assertThat(subjects.permanentIds(gd, resolving, EFFECT, theirs))
                .containsExactlyInAnyOrder(ability.getTargetableId(), spell.getTargetableId())
                .doesNotContain(own.getTargetableId());
        assertThat(permanents(resolving, theirs)).isEmpty();
        assertThat(players(resolving, controllerOf(theirs))).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("A card a search found is copied from wherever a later step put it, and named as \"that card\" only while in the library")
    void foundCardIsCopiedWhereItIs() {
        Card bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).add(bears);
        StackEntry entry = entry(player1, null, null);
        entry.recordStep(StepKind.SEARCH, StepOutcome.ofObjects(List.of(bears.getId()), List.of(player1.getId()),
                List.of(new MovedCard(bears.getId(), bears.getId(), Zone.LIBRARY, player1.getId()))));

        assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.foundThisWay()))
                .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.LIBRARY, player1.getId()));

        gd.playerDecks.get(player1.getId()).remove(bears);
        gd.playerGraveyards.get(player1.getId()).add(bears);

        assertThat(subjects.cardsToDuplicate(gd, entry, EFFECT, Subjects.foundThisWay()))
                .containsExactly(new SubjectResolutionService.LocatedCard(bears, Zone.GRAVEYARD, player1.getId()));
        assertThat(subjects.locatedCards(gd, entry, EFFECT, Subjects.foundThisWay())).isEmpty();
    }
}
