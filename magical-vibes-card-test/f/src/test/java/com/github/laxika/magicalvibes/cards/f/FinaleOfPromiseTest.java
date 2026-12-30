package com.github.laxika.magicalvibes.cards.f;

import java.util.ArrayList;
import java.util.UUID;
import com.github.laxika.magicalvibes.cards.i.IcefallRegent;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.a.AvenEternal;
import com.github.laxika.magicalvibes.cards.d.DiscoveryDispersal;
import com.github.laxika.magicalvibes.cards.g.GrimReturn;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.j.JayasGreeting;
import com.github.laxika.magicalvibes.cards.m.MemorysJourney;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SparkHarvest;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.VillageRites;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FinaleOfPromise.class, Shock.class, CounselOfTheSoratami.class, DiscoveryDispersal.class,
        JayasGreeting.class, SparkHarvest.class, AvenEternal.class})
class FinaleOfPromiseTest extends BaseCardTest {

    @Test
    @DisplayName("Asks for an instant card, then a sorcery card, each with mana value X or less")
    void graveyardTargetsAreLimitedByXAndByCardType() {
        Shock shock = new Shock();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();

        assertThat(cardsAskedFor(1, shock, counsel)).containsExactly(List.of(shock.getId()));
    }

    @Test
    @DisplayName("At X 3 a sorcery card with mana value 3 is offered beside the instant card")
    void aGreaterXOffersTheSorceryToo() {
        Shock shock = new Shock();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();

        assertThat(cardsAskedFor(3, shock, counsel))
                .containsExactly(List.of(shock.getId()), List.of(counsel.getId()));
    }

    @Test
    @DisplayName("A split card that is an instant and a sorcery can be the target of both")
    void splitInstantSorceryMayFillBothTargetSlots() {
        DiscoveryDispersal splitCard = new DiscoveryDispersal();

        assertThat(cardsAskedFor(7, splitCard)).containsExactly(List.of(splitCard.getId()), List.of(splitCard.getId()));
    }

    /** The cards offered for each target as a Finale of Promise with {@code x} is cast, the first of them being chosen. */
    private List<List<UUID>> cardsAskedFor(int x, Card... graveyard) {
        harness.setHand(player1, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player1, List.of(graveyard));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, x + 2);

        harness.castSorcery(player1, 0, x);
        List<List<UUID>> asked = new ArrayList<>();
        while (gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class) != null) {
            List<UUID> offered = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                    .validCardIds();
            asked.add(offered);
            harness.handleMultipleCardsChosen(player1, List.of(offered.getFirst()));
        }
        return asked;
    }

    @Test
    void castsTheChosenInstantForFreeAndExilesIt() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock).doesNotContain(finale);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(finale);
    }

    @Test
    @DisplayName("Choosing only a sorcery doesn't log that no card can be cast for the empty instant target")
    void anEmptyTargetSlotLogsNothing() {
        FinaleOfPromise finale = new FinaleOfPromise();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(counsel));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castSorcery(player1, 0, 3, List.of(counsel.getId()));
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .noneMatch(entry -> entry.contains("no card can be cast this way"));
    }

    @Test
    void atTenCopiesTheChosenInstantTwice() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(14);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock).doesNotContain(finale);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(finale);
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class})
    @DisplayName("At ten a chosen spell that pauses for its graveyard card targets is still copied twice")
    void atTenCopiesASpellThatPausedForItsGraveyardTargets() {
        FinaleOfPromise finale = new FinaleOfPromise();
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(journey, bears));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals(journey.getName())).hasSize(3);
        assertThat(gd.stack).filteredOn(entry -> entry.isCopy()).hasSize(2)
                .allSatisfy(copy -> assertThat(copy.getTargetCardIds()).containsExactly(bears.getId()));
    }

    @Test
    @CardUsed({GrimReturn.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("A copy of a chosen spell that targets only a graveyard card can have another card as its target")
    void copiesOfASpellWithOnlyAGraveyardTargetMayGetNewTargets() {
        GrimReturn grimReturn = new GrimReturn();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, bears));
        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, giant));
        gd.playerGraveyards.get(player1.getId()).add(grimReturn);
        harness.setHand(player1, List.of(new FinaleOfPromise()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(grimReturn.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getCard().getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, giant.getCard().getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).filteredOn(StackEntry::isCopy).flatExtracting(StackEntry::getTargetCardIds)
                .containsExactlyInAnyOrder(giant.getCard().getId(), bears.getCard().getId());
    }

    @Test
    @CardUsed({VillageRites.class, GrizzlyBears.class})
    @DisplayName("At ten a chosen spell without targets that pauses for its sacrifice is still copied twice")
    void atTenCopiesAnUntargetedSpellThatPausedForItsSacrifice() {
        FinaleOfPromise finale = new FinaleOfPromise();
        VillageRites rites = new VillageRites();
        Card sacrificed = new GrizzlyBears();
        Card kept = new GrizzlyBears();
        harness.addToBattlefield(player1, sacrificed);
        harness.addToBattlefield(player1, kept);
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(rites));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(rites.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() == sacrificed).findFirst().orElseThrow().getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard()).containsExactly(kept);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals(rites.getName())).hasSize(3);
        assertThat(gd.stack).filteredOn(entry -> entry.isCopy()).hasSize(2);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(entry -> entry.equals("Alice casts Village Rites."));
    }

    @Test
    @CardUsed({BoneSplinters.class, GrizzlyBears.class, AshnodsAltar.class, ThaliaGuardianOfThraben.class})
    @DisplayName("A chosen spell's cost increase paid after its sacrifice became impossible is refunded when it isn't cast")
    void costIncreasePaidForASpellThatThenCantBeCastIsRefunded() {
        FinaleOfPromise finale = new FinaleOfPromise();
        BoneSplinters splinters = new BoneSplinters();
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AshnodsAltar());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent thalia = harness.addToBattlefieldAndReturn(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(splinters));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castSorcery(player1, 0, 1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, thalia.getId());
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(altar), null, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(splinters);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(thalia);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    void mayResolveWithoutChoosingAnyTargetsAtZero() {
        FinaleOfPromise finale = new FinaleOfPromise();
        harness.setHand(player1, List.of(finale));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(finale);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(finale);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void atTenCopiesTheChosenSorceryTwice() {
        FinaleOfPromise finale = new FinaleOfPromise();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(counsel));
        harness.setLibrary(player1, List.of(new Shock(), new Shock(), new Shock(),
                new Shock(), new Shock(), new Shock()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(counsel).doesNotContain(finale);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(finale);
    }

    @Test
    void belowTenDoesNotCopyTheChosenSpell() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 11);

        harness.castSorcery(player1, 0, 9, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A split card declined in the instant slot is never offered again through the sorcery slot")
    void eachSlotOffersOnlyItsOwnTarget() {
        FinaleOfPromise finale = new FinaleOfPromise();
        DiscoveryDispersal splitCard = new DiscoveryDispersal();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(splitCard, counsel));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 9);

        harness.castSorcery(player1, 0, 7, List.of(splitCard.getId(), counsel.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                .contains(splitCard.getName());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                .contains(counsel.getName())
                .doesNotContain(splitCard.getName());
        assertThat(gd.pendingMayAbilities)
                .noneMatch(pending -> pending.sourceCard().getId().equals(splitCard.getId()));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(splitCard, counsel);
    }

    @Test
    void copiesWaitUntilBothChosenSpellsHaveBeenCast() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock, counsel));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(shock.getId(), counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getCard() != finale).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(counsel);
    }

    @Test
    void mayChooseADifferentTargetForOneCopy() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
    }

    @Test
    void mayDeclineBothChosenCardsEvenAtTen() {
        FinaleOfPromise finale = new FinaleOfPromise();
        Shock shock = new Shock();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(shock, counsel));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 12);

        harness.castSorcery(player1, 0, 10, List.of(shock.getId(), counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(finale, shock, counsel);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(finale, shock, counsel);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void aChosenSpellWithNoLegalTargetsStaysInTheGraveyard() {
        FinaleOfPromise finale = new FinaleOfPromise();
        JayasGreeting greeting = new JayasGreeting();
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(greeting));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castSorcery(player1, 0, 2, List.of(greeting.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(greeting);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(greeting);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotCastAChosenSpellWithoutPayingItsMandatoryAdditionalCost() {
        FinaleOfPromise finale = new FinaleOfPromise();
        SparkHarvest harvest = new SparkHarvest();
        AvenEternal creature = new AvenEternal();
        harness.addToBattlefield(player2, creature);
        harness.setHand(player1, List.of(finale));
        harness.setGraveyard(player1, List.of(harvest));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 1, List.of(harvest.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(harvest);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(harvest);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == harvest);
    }

    @Test
    @CardUsed({IcefallRegent.class})
    @DisplayName("A spell that can't pay Icefall Regent's tax is logged once as not cast")
    void unpayableTaxIsLoggedOnce() {
        Permanent regent = harness.addToBattlefieldAndReturn(player2, new IcefallRegent());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, 1, List.of(shock.getId()));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, regent.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .filteredOn(line -> line.contains("can't be cast") || line.contains("isn't cast")
                        || line.contains("declines"))
                .containsExactly("Shock isn't cast. It stays in " + player1.getUsername() + "'s graveyard.");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("Not casting a chosen spell at its payment after its target is logged once, as not cast")
    void decliningTheCostIncreaseAfterTheTargetLogsOneLine() {
        Shock shock = new Shock();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new FinaleOfPromise()));
        harness.setGraveyard(player1, List.of(shock));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new Mountain());
        harness.addMana(player1, ManaColor.RED, 4); // {X}{R}{R} with X=1, plus Thalia's {1}
        harness.castSorcery(player1, 0, 1, List.of(shock.getId()));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .filteredOn(line -> line.contains("doesn't pay") || line.contains("can't be cast")
                        || line.contains("isn't cast") || line.contains("declines"))
                .containsExactly("Shock isn't cast. It stays in " + player1.getUsername() + "'s graveyard.");
    }
}
