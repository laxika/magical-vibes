package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.FieryConclusion;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.ReaveSoul;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TalentOfTheTelepath.class, CounselOfTheSoratami.class, GrizzlyBears.class,
        Shock.class, FieryConclusion.class, ReaveSoul.class})
class TalentOfTheTelepathTest extends BaseCardTest {

    private void castTalentTargetingOpponent() {
        harness.setHand(player1, new ArrayList<>(List.of(new TalentOfTheTelepath())));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    private List<Card> topSeven(Card... top) {
        List<Card> library = new ArrayList<>(List.of(top));
        while (library.size() < 7) {
            library.add(new GrizzlyBears());
        }
        return library;
    }

    /** Two instants in the controller's graveyard turn spell mastery on. */
    private void enableSpellMastery() {
        harness.setGraveyard(player1, List.of(new Shock(), new Shock()));
    }

    @Test
    @CardUsed(ThaliaGuardianOfThraben.class)
    @DisplayName("A revealed spell cast without paying its mana cost pays its cost increase from the pool")
    void revealedCastPaysCostIncrease() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setLibrary(player2, topSeven(counsel));
        harness.setHand(player1, new ArrayList<>(List.of(new TalentOfTheTelepath())));
        harness.addMana(player1, ManaColor.BLUE, 6); // {2}{U}{U} plus Thalia's {1}, then {1} for Counsel
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == counsel);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Seven cards leave the opponent's library and the uncast rest hit their graveyard")
    void revealsSevenAndDumpsTheRest() {
        harness.setLibrary(player2, topSeven());
        int deckBefore = gd.playerDecks.get(player2.getId()).size();

        castTalentTargetingOpponent();

        assertThat(deckBefore - gd.playerDecks.get(player2.getId()).size()).isEqualTo(7);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A revealed sorcery goes directly to the stack and resolves into its owner's graveyard")
    void castsRevealedSorceryForFree() {
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami()));

        castTalentTargetingOpponent();

        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.assertNotInGraveyard(player2, "Counsel of the Soratami");
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(6);
        harness.passBothPriorities(); // resolve Counsel of the Soratami

        assertThat(gd.playerHands.get(player1.getId()).size() - handBefore).isEqualTo(2);
        harness.assertInGraveyard(player2, "Counsel of the Soratami");
        harness.assertNotInGraveyard(player1, "Counsel of the Soratami");
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
    }

    @Test
    @DisplayName("A revealed targeted instant is cast for free and prompts for its target")
    void castsRevealedTargetedInstant() {
        harness.setLibrary(player2, topSeven(new Shock()));
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

        castTalentTargetingOpponent();

        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handlePermanentChosen(player1, bearsId);
        harness.passBothPriorities(); // resolve Shock

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getCard().getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Declining every offer puts all revealed cards into the opponent's graveyard")
    void decliningDumpsEverything() {
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami()));

        castTalentTargetingOpponent();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getName().equals("Counsel of the Soratami"));
    }

    @Test
    @DisplayName("Without spell mastery only one revealed spell may be cast")
    void onlyOneSpellWithoutSpellMastery() {
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami(), new CounselOfTheSoratami()));

        castTalentTargetingOpponent();

        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId()).size() - handBefore).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
    }

    @Test
    @DisplayName("Spell mastery lets a second revealed spell be cast")
    void spellMasteryCastsTwo() {
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami(), new CounselOfTheSoratami()));
        enableSpellMastery();

        castTalentTargetingOpponent();

        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()).size() - handBefore).isEqualTo(4);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
    }

    @Test
    @DisplayName("No offer when none of the revealed cards is an instant or sorcery")
    void noOfferWithoutInstantOrSorcery() {
        harness.setLibrary(player2, topSeven());

        castTalentTargetingOpponent();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A spell whose mandatory sacrifice cost can't be paid isn't offered")
    void cannotCastFieryConclusionWithoutCreatureToSacrifice() {
        harness.setLibrary(player2, topSeven(new FieryConclusion()));
        harness.addToBattlefield(player2, new GrizzlyBears());

        castTalentTargetingOpponent();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Fiery Conclusion");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A spell with no legal target isn't offered, and another revealed spell still may be cast")
    void uncastableSpellDoesNotPreventCastingAnotherRevealedSpell() {
        harness.setLibrary(player2, topSeven(new ReaveSoul(), new CounselOfTheSoratami()));

        castTalentTargetingOpponent();

        PendingInteraction.LibrarySearch offer =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(offer.params().cards()).extracting(Card::getName).containsExactly("Counsel of the Soratami");
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
        harness.assertInGraveyard(player2, "Reave Soul");
    }

    @Test
    @DisplayName("A library with fewer than seven cards reveals only the available cards")
    void shortLibraryDoesNotDrawOrLoseTheGame() {
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));

        castTalentTargetingOpponent();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Talent itself does not count for spell mastery while resolving")
    void oneGraveyardSpellDoesNotEnableSpellMastery() {
        harness.setGraveyard(player1, List.of(new Shock()));
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami(), new CounselOfTheSoratami()));

        castTalentTargetingOpponent();
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
    }

    @Test
    @DisplayName("Spell mastery permits declining the second spell")
    void spellMasteryMayCastOnlyOne() {
        enableSpellMastery();
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami(), new CounselOfTheSoratami()));

        castTalentTargetingOpponent();
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, -1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("A revealed split card is cast as one half, chosen with its target before it is put on the stack")
    void castsRevealedSplitCardAsOneHalf() {
        WearTear wearTear = new WearTear();
        harness.setLibrary(player2, topSeven(wearTear));
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID fountainId = harness.getPermanentId(player2, "Fountain of Youth");

        castTalentTargetingOpponent();
        harness.handleCardChosen(player1, 0);

        // Fuse applies only from a hand (CR 702.102a), so only the halves are offered.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Wear — Destroy target artifact", "Tear — Destroy target enchantment");
        harness.handleListChoice(player1, "Wear — Destroy target artifact");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        harness.handlePermanentChosen(player1, fountainId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Wear");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertOnBattlefield(player2, "Angelic Chorus");
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(wearTear.getId()));
    }

    @Test
    @CardUsed(WearTear.class)
    @DisplayName("A revealed split card with no castable half joins the other revealed cards in the graveyard")
    void revealedSplitCardWithoutCastableHalfGoesToGraveyard() {
        WearTear wearTear = new WearTear();
        harness.setLibrary(player2, topSeven(wearTear));

        castTalentTargetingOpponent();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(wearTear).hasSize(7);
    }

    @Test
    @CardUsed({RuleOfLaw.class})
    @DisplayName("Under Rule of Law the revealed spell can't be cast after Talent itself, so it isn't offered and goes to the graveyard")
    void ruleOfLawStopsTheFreeCast() {
        harness.addToBattlefield(player1, new RuleOfLaw());
        harness.setLibrary(player2, topSeven(new CounselOfTheSoratami()));

        castTalentTargetingOpponent();
        int handBefore = gd.playerHands.get(player1.getId()).size();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Counsel of the Soratami");
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(7);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A targeted revealed spell chooses its target before its cost increase is asked")
    void targetIsChosenBeforeTheCostIncrease() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock shock = new Shock();
        harness.setLibrary(player2, topSeven(shock));
        harness.setHand(player1, new ArrayList<>(List.of(new TalentOfTheTelepath())));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == shock && player2.getId().equals(se.getTargetId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
