package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.b.BlackerLotus;
import com.github.laxika.magicalvibes.cards.b.BlurryVisionary;
import com.github.laxika.magicalvibes.cards.b.BrazenBorrower;
import com.github.laxika.magicalvibes.cards.d.DelverOfSecrets;
import com.github.laxika.magicalvibes.cards.e.EpicExperiment;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Helvault;
import com.github.laxika.magicalvibes.cards.i.IntangibleVibes;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shahrazad;
import com.github.laxika.magicalvibes.cards.t.ThousandYearStorm;
import com.github.laxika.magicalvibes.cards.t.TimeSidewalk;
import com.github.laxika.magicalvibes.cards.w.Werewhat;
import com.github.laxika.magicalvibes.cards.z.ZoneOfFlame;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleEffect;
import com.github.laxika.magicalvibes.model.effect.IgnoreLegendRuleWhenExactlyTwoSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the fuzz-test invariants: each check must fire on a state that violates it
 * and stay silent on legitimate states, because a buggy invariant makes every fuzz batch
 * noisy. Violating states are built directly on the game data — the point is to verify the
 * detectors, not the engine paths that would normally prevent these states.
 */
@Tag("scryfall")
class FuzzInvariantsTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private FuzzInvariants invariants;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of());
    }

    /** Two-strike rule: a violation must be observed on two consecutive polls to be reported. */
    private String checkTwice() {
        invariants.check(gd);
        return invariants.check(gd);
    }

    private static Card creature(String name, int power, int toughness) {
        Card c = new Card();
        c.setName(name);
        c.setType(CardType.CREATURE);
        c.setManaCost("{1}");
        c.setPower(power);
        c.setToughness(toughness);
        return c;
    }

    private static Card legendaryCreature(String name) {
        Card c = creature(name, 2, 2);
        c.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        return c;
    }

    private static Card brothersYamazaki() {
        Card c = legendaryCreature("Brothers Yamazaki");
        c.addStaticEffect(new IgnoreLegendRuleWhenExactlyTwoSameNameEffect());
        return c;
    }

    private static Card aura(String name) {
        Card c = new Card();
        c.setName(name);
        c.setType(CardType.ENCHANTMENT);
        c.setManaCost("{1}");
        c.setSubtypes(List.of(CardSubtype.AURA));
        return c;
    }

    private static Card equipment(String name) {
        Card c = new Card();
        c.setName(name);
        c.setType(CardType.ARTIFACT);
        c.setManaCost("{1}");
        c.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        return c;
    }

    private StackEntry stackEntry(String cardName) {
        return TestStackDoor.triggered(creature(cardName, 1, 1),
                player1.getId(), "test entry", new ArrayList<>());
    }

    // ------------------------------------------------------------------
    // Baseline
    // ------------------------------------------------------------------

    @Test
    void cleanStateHasNoViolations() {
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).isNull();
    }

    // ------------------------------------------------------------------
    // Game-over SBA (CR 704.5a-c)
    // ------------------------------------------------------------------

    @Test
    void lifeAtZeroWithEmptyStackMustEndTheGame() {
        harness.setLife(player2, 0);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("loss SBA has not ended the game");
    }

    @Test
    void transientZeroLifeIsNotReported() {
        harness.setLife(player2, 0);
        assertThat(invariants.check(gd)).isNull();
        harness.setLife(player2, 5);
        assertThat(invariants.check(gd)).isNull();
    }

    @Test
    void zeroLifeIsNotReportedOnceTheGameIsFinished() {
        harness.setLife(player2, -3);
        gd.status = GameStatus.FINISHED;
        assertThat(checkTwice()).isNull();
    }

    @Test
    void gameOverCheckWaitsForAnEmptyStack() {
        harness.setLife(player2, 0);
        gd.stack.add(stackEntry("On Stack"));
        assertThat(checkTwice()).isNull();
    }

    @Test
    void gameOverCheckIsSuppressedWhileAwaitingInput() {
        harness.setLife(player2, 0);
        gd.interaction.beginInteraction(
                new PendingInteraction.XValueChoice(player1.getId(), 3, "Pick X", "Test"));
        assertThat(checkTwice()).isNull();
    }

    // ------------------------------------------------------------------
    // Dangling pendingEffectResolutionEntry
    // ------------------------------------------------------------------

    @Test
    void danglingPendingEffectResolutionEntryIsReported() {
        gd.pendingEffectResolutionEntry = stackEntry("Parked Spell");
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Parked Spell");
    }

    @Test
    void parkedEntryIsAllowedWhileAnInteractionIsActive() {
        gd.pendingEffectResolutionEntry = stackEntry("Parked Spell");
        gd.interaction.beginInteraction(
                new PendingInteraction.XValueChoice(player1.getId(), 3, "Pick X", "Test"));
        assertThat(checkTwice()).isNull();
    }

    @Test
    void parkedEntryIsAllowedWhileAnInteractionIsQueued() {
        gd.pendingEffectResolutionEntry = stackEntry("Parked Spell");
        gd.pendingInteractions.add(
                new PendingInteraction.XValueChoice(player1.getId(), 3, "Pick X", "Test"));
        assertThat(checkTwice()).isNull();
    }

    // ------------------------------------------------------------------
    // Legend rule (CR 704.5j)
    // ------------------------------------------------------------------

    @Test
    void duplicateLegendariesUnderOneControllerAreReported() {
        harness.addToBattlefield(player1, legendaryCreature("Isamaru, Hound of Konda"));
        harness.addToBattlefield(player1, legendaryCreature("Isamaru, Hound of Konda"));
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Isamaru, Hound of Konda");
    }

    @Test
    void sameLegendUnderDifferentControllersIsLegal() {
        harness.addToBattlefield(player1, legendaryCreature("Isamaru, Hound of Konda"));
        harness.addToBattlefield(player2, legendaryCreature("Isamaru, Hound of Konda"));
        assertThat(checkTwice()).isNull();
    }

    @Test
    void duplicateNonLegendariesAreLegal() {
        harness.addToBattlefield(player1, creature("Grizzly Bears", 2, 2));
        harness.addToBattlefield(player1, creature("Grizzly Bears", 2, 2));
        assertThat(checkTwice()).isNull();
    }

    @Test
    void exactlyTwoBrothersYamazakiAreLegal() {
        harness.addToBattlefield(player1, brothersYamazaki());
        harness.addToBattlefield(player1, brothersYamazaki());
        assertThat(checkTwice()).isNull();
    }

    @Test
    void thirdBrothersYamazakiRestoresLegendRuleViolation() {
        harness.addToBattlefield(player1, brothersYamazaki());
        harness.addToBattlefield(player1, brothersYamazaki());
        harness.addToBattlefield(player2, brothersYamazaki());
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Brothers Yamazaki");
    }

    @Test
    void globalLegendRuleExemptionMakesDuplicateLegendariesLegal() {
        Card mirrorGallery = creature("Mirror Gallery", 0, 0);
        mirrorGallery.setType(CardType.ARTIFACT);
        mirrorGallery.addStaticEffect(new IgnoreLegendRuleEffect());
        harness.addToBattlefield(player2, mirrorGallery);
        harness.addToBattlefield(player1, legendaryCreature("Test Legend"));
        harness.addToBattlefield(player1, legendaryCreature("Test Legend"));
        assertThat(checkTwice()).isNull();
    }

    private static Card councilOfReeds() {
        Card c = legendaryCreature("Council of Reeds");
        c.addStaticEffect(new IgnoreLegendRuleEffect(Subjects.creaturesYouControl()));
        return c;
    }

    @Test
    @DisplayName("Duplicate legendary creatures are legal under their controller's creatures-you-control exemption")
    void creaturesYouControlExemptionMakesDuplicateLegendaryCreaturesLegal() {
        harness.addToBattlefield(player1, councilOfReeds());
        harness.addToBattlefield(player1, councilOfReeds());
        harness.addToBattlefield(player1, councilOfReeds());
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("An opponent's creatures-you-control exemption does not cover your duplicate legendaries")
    void opponentsCreaturesYouControlExemptionDoesNotCoverYourLegendaries() {
        harness.addToBattlefield(player2, councilOfReeds());
        harness.addToBattlefield(player1, legendaryCreature("Test Legend"));
        harness.addToBattlefield(player1, legendaryCreature("Test Legend"));
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Test Legend");
    }

    @Test
    @DisplayName("A creatures-you-control exemption does not cover duplicate legendary noncreature permanents")
    void creaturesYouControlExemptionDoesNotCoverLegendaryNoncreatures() {
        harness.addToBattlefield(player1, councilOfReeds());
        Card relic = creature("Test Relic", 0, 0);
        relic.setType(CardType.ARTIFACT);
        relic.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        Card otherRelic = creature("Test Relic", 0, 0);
        otherRelic.setType(CardType.ARTIFACT);
        otherRelic.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        harness.addToBattlefield(player1, relic);
        harness.addToBattlefield(player1, otherRelic);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Test Relic");
    }

    // ------------------------------------------------------------------
    // Attachment existence (CR 704.5m/n/q)
    // ------------------------------------------------------------------

    @Test
    void auraAttachedToNothingIsReported() {
        harness.addToBattlefield(player1, aura("Loose Aura"));
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Loose Aura");
    }

    @Test
    void auraAttachedToDepartedPermanentIsReported() {
        Permanent orphan = harness.addToBattlefieldAndReturn(player1, aura("Orphan Aura"));
        orphan.setAttachedTo(UUID.randomUUID());
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Orphan Aura");
    }

    @Test
    void auraAttachedToExistingPermanentOrPlayerIsLegal() {
        Permanent host = harness.addToBattlefieldAndReturn(player1, creature("Host", 2, 2));
        Permanent creatureAura = harness.addToBattlefieldAndReturn(player1, aura("Creature Aura"));
        creatureAura.setAttachedTo(host.getId());
        Permanent curse = harness.addToBattlefieldAndReturn(player1, aura("Player Curse"));
        curse.setAttachedTo(player2.getId());
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("An aura enchanting a card in a graveyard is attached to an existing object")
    void auraAttachedToGraveyardCardIsLegal() {
        Card instant = new Card();
        instant.setName("Graveyard Instant");
        instant.setType(CardType.INSTANT);
        instant.setManaCost("{1}");
        gd.playerGraveyards.get(player2.getId()).add(instant);
        Permanent volute = harness.addToBattlefieldAndReturn(player1, aura("Graveyard Aura"));
        volute.setAttachedTo(instant.getId());
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("An aura whose enchanted graveyard card left the graveyard is reported")
    void auraAttachedToCardThatLeftGraveyardIsReported() {
        Card instant = new Card();
        instant.setName("Graveyard Instant");
        instant.setType(CardType.INSTANT);
        instant.setManaCost("{1}");
        gd.playerGraveyards.get(player2.getId()).add(instant);
        Permanent volute = harness.addToBattlefieldAndReturn(player1, aura("Graveyard Aura"));
        volute.setAttachedTo(instant.getId());
        gd.playerGraveyards.get(player2.getId()).remove(instant);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Graveyard Aura");
    }

    @Test
    @DisplayName("A face-down Aura card is a subtypeless creature that needs no host")
    void faceDownAuraCardAttachedToNothingIsLegal() {
        Permanent cloaked = harness.addToBattlefieldAndReturn(player1, aura("Cloaked Aura"));
        cloaked.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("An aura that enchants a zone stays on the battlefield without a host")
    void zoneAuraAttachedToNothingIsLegal() {
        harness.castFromHand(player1, new ZoneOfFlame(), "{4}{R}{R}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .singleElement()
                .satisfies(zone -> assertThat(zone.isAttached()).isFalse());
        assertThat(checkTwice()).isNull();
    }

    @Test
    void unattachedEquipmentIsLegal() {
        harness.addToBattlefield(player1, equipment("Spare Sword"));
        assertThat(checkTwice()).isNull();
    }

    @Test
    void equipmentAttachedToDepartedPermanentIsReported() {
        Permanent sword = harness.addToBattlefieldAndReturn(player1, equipment("Lost Sword"));
        sword.setAttachedTo(UUID.randomUUID());
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Lost Sword");
    }

    @Test
    void tokenCardInHandIsReported() {
        Card token = creature("Saproling", 1, 1);
        token.setToken(true);
        gd.playerHands.get(player1.getId()).add(token);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Saproling").contains("hand");
    }

    @Test
    void tokenCardInLibraryIsReported() {
        Card token = creature("Saproling", 1, 1);
        token.setToken(true);
        gd.playerDecks.get(player1.getId()).add(token);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Saproling").contains("library");
    }

    @Test
    void tokenCardInGraveyardIsReported() {
        Card token = creature("Saproling", 1, 1);
        token.setToken(true);
        gd.playerGraveyards.get(player1.getId()).add(token);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Saproling").contains("graveyard");
    }

    @Test
    void tokenCardInExileIsReported() {
        Card token = creature("Saproling", 1, 1);
        token.setToken(true);
        gd.addToExile(player1.getId(), token);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Saproling").contains("exile");
    }

    @Test
    @DisplayName("Time Walk token cards from Time Sidewalk may stay in a library, hand, graveyard or exile")
    void timeWalkTokenCardsPersistOutsideTheBattlefield() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        gd = harness.getGameData();
        harness.setHand(player1, List.of(new TimeSidewalk()));
        harness.setLibrary(player1, List.of());
        harness.skipMulligan();
        harness.handleMayAbilityChosen(player1, true);
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of());

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).extracting(Card::getName).containsOnly("Time Walk").hasSize(4);
        gd.playerHands.get(player1.getId()).add(library.removeFirst());
        gd.playerGraveyards.get(player1.getId()).add(library.removeFirst());
        gd.addToExile(player1.getId(), library.removeFirst());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(checkTwice()).isNull();
    }

    // ------------------------------------------------------------------
    // Moved pre-existing checks (regression guards for the extraction)
    // ------------------------------------------------------------------

    @Test
    void vanishedCardIsReportedByConservation() {
        Card tracked = creature("Vanisher", 2, 2);
        gd.playerHands.get(player1.getId()).add(tracked);
        invariants = new FuzzInvariants(harness.getGameQueryService(),
                Map.of(tracked.getId(), tracked.getName()));
        assertThat(checkTwice()).isNull();

        gd.playerHands.get(player1.getId()).remove(tracked);
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Vanisher").contains("found 0 times");
    }

    @Test
    void phasedOutPermanentIsCountedByConservation() {
        Card tracked = creature("Crystal Golem", 3, 3);
        Permanent permanent = new Permanent(tracked);
        gd.phasedOutPermanents.put(player1.getId(), new ArrayList<>(List.of(permanent)));
        invariants = new FuzzInvariants(harness.getGameQueryService(),
                Map.of(tracked.getId(), tracked.getName()));

        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card that moved to its owner's command zone is counted by conservation")
    void commandZoneCardIsCountedByConservation() {
        Card tracked = new Card();
        tracked.setName("Essence of Ajani");
        tracked.setType(CardType.SORCERY);
        tracked.setManaCost("{W}");
        gd.playerCommandZones.computeIfAbsent(player1.getId(), ignored -> new ArrayList<>()).add(tracked);
        invariants = new FuzzInvariants(harness.getGameQueryService(),
                Map.of(tracked.getId(), tracked.getName()));

        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card in both a command zone and a hand is reported by conservation")
    void cardInCommandZoneAndHandIsReportedByConservation() {
        Card tracked = new Card();
        tracked.setName("Essence of Ajani");
        tracked.setType(CardType.SORCERY);
        tracked.setManaCost("{W}");
        gd.playerCommandZones.computeIfAbsent(player1.getId(), ignored -> new ArrayList<>()).add(tracked);
        gd.playerHands.get(player1.getId()).add(tracked);
        invariants = new FuzzInvariants(harness.getGameQueryService(),
                Map.of(tracked.getId(), tracked.getName()));

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Essence of Ajani").contains("found 2 times");
    }

    @Test
    @DisplayName("A card cast as its Adventure is counted while the Adventure is on the stack and after it resolves")
    void adventureSpellIsCountedByConservation() {
        Card borrower = castPettyTheftFromHand();

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Petty Theft"));
        assertThat(checkTwice()).isNull();

        harness.passBothPriorities();

        assertThat(gd.findExiledCard(borrower.getId())).isNotNull();
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card cast as its Adventure that vanishes from the stack is reported by conservation")
    void vanishedAdventureSpellIsReportedByConservation() {
        castPettyTheftFromHand();

        gd.stack.clear();

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Brazen Borrower").contains("found 0 times");
    }

    @Test
    @DisplayName("A card Epic Experiment casts as its Adventure is counted while Thousand-Year Storm copies the spell")
    void copiedAdventureSpellCastFromExileIsCountedByConservation() {
        Card borrower = new BrazenBorrower();
        Card experiment = new EpicExperiment();
        harness.addToBattlefield(player1, new ThousandYearStorm());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(borrower));
        harness.setHand(player1, List.of(experiment));
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of(
                borrower.getId(), borrower.getName(), experiment.getId(), experiment.getName()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0, 2);
        while (!gd.interaction.isAwaitingInput() && !gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        harness.castInTurn(player1, List.of(borrower.getId()));
        harness.handlePermanentChosen(player1, target.getId());
        assertThat(checkTwice()).isNull();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).extracting(StackEntry::isCopy).containsExactly(false, true);
        assertThat(checkTwice()).isNull();

        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card Blurry Visionary fuses behind another as its back face is counted by conservation")
    void cardFusedAsBackFaceIsCountedByConservation() {
        Card front = new GrizzlyBears();
        Card back = new LlanowarElves();
        fuseTopTwoWithBlurryVisionary(front, back);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).containsExactly(front.getId());
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A fused card's back face is still counted after its front face is cast onto the battlefield")
    void fusedBackFaceIsCountedOnTheBattlefield() {
        Card front = new GrizzlyBears();
        Card back = new LlanowarElves();
        fuseTopTwoWithBlurryVisionary(front, back);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card that is both a fused back face and a separate card is reported by conservation")
    void fusedBackFaceAlsoInAnotherZoneIsReported() {
        Card front = new GrizzlyBears();
        Card back = new LlanowarElves();
        fuseTopTwoWithBlurryVisionary(front, back);

        gd.playerGraveyards.get(player1.getId()).add(back);

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Llanowar Elves").contains("found 2 times");
    }

    @Test
    @DisplayName("A card Werewhat exiled as its back face is counted once, on the battlefield and after both cards leave")
    void werewhatBackFaceIsCountedOnce() {
        Card bears = new GrizzlyBears();
        enterWerewhatExiling(bears);

        assertThat(checkTwice()).isNull();

        returnWerewhatToHand();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(bears.getId());
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A double-faced card giving Werewhat its other face is still counted once")
    void werewhatBackFaceFromADoubleFacedCardIsCountedOnce() {
        enterWerewhatExiling(new DelverOfSecrets());
        harness.handleListChoice(player1, "Insectile Aberration");

        assertThat(checkTwice()).isNull();

        returnWerewhatToHand();

        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card that is both Werewhat's back face and in exile is reported by conservation")
    void werewhatBackFaceAlsoInExileIsReported() {
        Card bears = new GrizzlyBears();
        enterWerewhatExiling(bears);

        gd.addToExile(player1.getId(), bears);

        assertThat(checkTwice()).contains("Grizzly Bears").contains("found 2 times");
    }

    /** Casts a tracked Werewhat that exiles {@code companion} from its controller's graveyard as it enters. */
    private void enterWerewhatExiling(Card companion) {
        Card werewhat = new Werewhat();
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of(
                werewhat.getId(), werewhat.getName(), companion.getId(), companion.getName()));
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(companion));
        harness.castFromHand(player1, werewhat, "{3}{G}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(companion.getId()));
    }

    private void returnWerewhatToHand() {
        Permanent werewhat = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, werewhat));
    }

    @Test
    @DisplayName("A card Blacker Lotus tears up and removes from the game is not reported by conservation")
    void cardRemovedFromGameIsNotReportedByConservation() {
        tearUpBlackerLotus();

        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card removed from the game that turns up in a zone again is reported by conservation")
    void cardRemovedFromGameFoundInAZoneIsReported() {
        Card lotus = tearUpBlackerLotus();

        gd.playerGraveyards.get(player1.getId()).add(lotus);

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Blacker Lotus").contains("found 1 times");
    }

    @Test
    @DisplayName("A creature card Intangible Vibes made a token is not reported by conservation once Helvault exiles it")
    void exiledEffectMadeTokenIsNotReportedByConservation() {
        exileCreatureUnderIntangibleVibes();

        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card that ceased to exist but turns up in a zone again is reported by conservation")
    void ceasedCardFoundInAZoneIsReported() {
        Card bears = exileCreatureUnderIntangibleVibes();

        gd.addToExile(player2.getId(), bears);

        assertThat(checkTwice()).contains("Grizzly Bears").contains("found 1 times");
    }

    /** Exiles a tracked creature card with Helvault while Intangible Vibes makes it a token, and returns the card. */
    private Card exileCreatureUnderIntangibleVibes() {
        Card bears = new GrizzlyBears();
        harness.addToBattlefield(player1, new Helvault());
        harness.addToBattlefield(player2, new IntangibleVibes());
        Permanent target = harness.addToBattlefieldAndReturn(player2, bears);
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of(bears.getId(), bears.getName()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        return bears;
    }

    /** Activates a tracked Blacker Lotus, removing it from the game, and returns its card. */
    private Card tearUpBlackerLotus() {
        Card lotus = new BlackerLotus();
        harness.addToBattlefield(player1, lotus);
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of(lotus.getId(), lotus.getName()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        harness.assertNotOnBattlefield(player1, "Blacker Lotus");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        return lotus;
    }

    /** Casts a tracked Brazen Borrower from hand as its Adventure, targeting an opponent's creature, and returns it. */
    private Card castPettyTheftFromHand() {
        Card borrower = new BrazenBorrower();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(borrower));
        invariants = new FuzzInvariants(harness.getGameQueryService(),
                Map.of(borrower.getId(), borrower.getName()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAdventure(player1, 0, target.getId());
        return borrower;
    }

    /** Resolves Blurry Visionary over a two-card library, putting {@code front} in front of {@code back}. */
    private void fuseTopTwoWithBlurryVisionary(Card front, Card back) {
        harness.setLibrary(player1, List.of(front, back));
        harness.setHand(player1, List.of());
        Card visionary = new BlurryVisionary();
        invariants = new FuzzInvariants(harness.getGameQueryService(), Map.of(
                visionary.getId(), visionary.getName(),
                front.getId(), front.getName(),
                back.getId(), back.getName()));

        harness.castFromHand(player1, visionary, "{3}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Libraries lent to a subgame are conserved while it runs and after it ends")
    void subgameConservesTheCardsOfTheWholeSession() {
        GameData subgame = startTrackedSubgame();
        assertThat(checkTwice()).isNull();

        harness.getGameService().keepHand(subgame, player1);
        harness.getGameService().keepHand(subgame, player2);
        assertThat(checkTwice()).isNull();

        harness.getGameService().surrender(subgame, player2);
        assertThat(gd.session.active()).isSameAs(gd);
        assertThat(checkTwice()).isNull();
    }

    @Test
    @DisplayName("A card lost from a subgame's library is reported")
    void cardLostFromSubgameIsReported() {
        GameData subgame = startTrackedSubgame();
        Card lost = subgame.playerDecks.get(player1.getId()).removeFirst();

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("found 0 times").contains(lost.getId().toString());
    }

    @Test
    @DisplayName("A card lost from a game suspended by a subgame is reported")
    void cardLostFromSuspendedGameIsReported() {
        startTrackedSubgame();
        Card lost = gd.playerHands.get(player2.getId()).removeFirst();

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("found 0 times").contains(lost.getId().toString());
    }

    @Test
    @DisplayName("A card in both a subgame and the game it suspended is reported")
    void cardInBothSubgameAndSuspendedGameIsReported() {
        GameData subgame = startTrackedSubgame();
        Card duplicated = subgame.playerDecks.get(player1.getId()).getFirst();
        gd.playerDecks.get(player1.getId()).add(duplicated);

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("found 2 times").contains(duplicated.getId().toString());
    }

    @Test
    @DisplayName("State-based action checks follow the subgame being played")
    void unfinishedSubgameLossIsReported() {
        GameData subgame = startTrackedSubgame();
        harness.getGameService().keepHand(subgame, player1);
        harness.getGameService().keepHand(subgame, player2);
        subgame.playerLifeTotals.put(player2.getId(), 0);

        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("loss SBA has not ended the game");
    }

    /** Resolves Shahrazad with every card of the main game tracked, and returns the subgame it starts. */
    private GameData startTrackedSubgame() {
        Card shahrazad = new Shahrazad();
        List<Card> tracked = new ArrayList<>(List.of(shahrazad));
        for (Player player : List.of(player1, player2)) {
            List<Card> library = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                library.add(new Plains());
            }
            harness.setLibrary(player, library);
            tracked.addAll(library);
        }
        Card held = new Plains();
        harness.setHand(player2, List.of(held));
        tracked.add(held);
        Map<UUID, String> names = new HashMap<>();
        tracked.forEach(card -> names.put(card.getId(), card.getName()));
        invariants = new FuzzInvariants(harness.getGameQueryService(), names);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.castFromHand(player1, shahrazad, "{W}{W}");
        harness.passBothPriorities();

        GameData subgame = gd.session.active();
        assertThat(subgame).isNotSameAs(gd);
        return subgame;
    }

    @Test
    void permanentOnTwoBattlefieldsIsReported() {
        Permanent shared = harness.addToBattlefieldAndReturn(player1, creature("Cloned Bear", 2, 2));
        gd.playerBattlefields.get(player2.getId()).add(shared);

        assertThat(invariants.check(gd)).contains("Cloned Bear").contains("two zones at once");
    }

    @Test
    void permanentBothOnTheBattlefieldAndPhasedOutIsReported() {
        Permanent shared = harness.addToBattlefieldAndReturn(player1, creature("Half Phased", 2, 2));
        gd.phasedOutPermanents.put(player1.getId(), new ArrayList<>(List.of(shared)));

        assertThat(invariants.check(gd)).contains("Half Phased").contains("two zones at once");
    }

    @Test
    void zeroToughnessCreatureSurvivingSbaIsReported() {
        harness.addToBattlefield(player1, creature("Doomed", 0, 0));
        assertThat(invariants.check(gd)).isNull();
        assertThat(invariants.check(gd)).contains("Doomed");
    }
}
