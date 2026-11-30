package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.a.AwakenTheMaelstrom;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({InvasionOfAlara.class, AwakenTheMaelstrom.class, CounselOfTheSoratami.class,
        GrizzlyBears.class, HillGiant.class, Plains.class, ThaliaGuardianOfThraben.class})
class InvasionOfAlaraTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles until it finds two qualifying cards and offers one for a free cast")
    void findsTwoQualifyingCardsAndCastsOne() {
        CounselOfTheSoratami castCard = new CounselOfTheSoratami();
        GrizzlyBears handCard = new GrizzlyBears();
        HillGiant secondQualifyingCard = new HillGiant();
        Plains land = new Plains();
        setLibrary(List.of(land, secondQualifyingCard, castCard, handCard));
        castInvasion();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(secondQualifyingCard, castCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(handCard);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(1));

        assertThat(gd.playerHands.get(player1.getId())).contains(secondQualifyingCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(land, handCard);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == castCard
                && entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Offers the only qualifying card when the library has fewer than two")
    void offersOnlyOneQualifyingCard() {
        CounselOfTheSoratami onlyQualifyingCard = new CounselOfTheSoratami();
        Plains land = new Plains();
        setLibrary(List.of(land, onlyQualifyingCard));
        castInvasion();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(onlyQualifyingCard);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == onlyQualifyingCard
                && entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("The free-cast choice may be declined, then one qualifying card goes to hand")
    void declineFreeCastPutsOneQualifyingCardIntoHand() {
        CounselOfTheSoratami first = new CounselOfTheSoratami();
        GrizzlyBears second = new GrizzlyBears();
        setLibrary(List.of(first, second));
        castInvasion();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(1));

        assertThat(gd.playerHands.get(player1.getId())).contains(second);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(first);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining to pay the chosen card's cost increase lets the caster choose the hand card; the other stays exiled")
    void unpaidCostIncreaseLeavesTheHandChoice() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        GrizzlyBears bears = new GrizzlyBears();
        setLibrary(List.of(counsel, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Plains());

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(1));

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(counsel);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(counsel);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == counsel);
    }

    @Test
    @CardUsed({Shock.class, BloodPet.class})
    @DisplayName("A targeted chosen card chooses its target before its cost increase is asked, and the other card goes to hand only once it is cast")
    void targetIsChosenBeforeTheCostIncrease() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        Plains land = new Plains();
        setLibrary(List.of(land, shock, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bloodPet.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
        gs.activateAbility(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(bloodPet), 0, null,
                null, null);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bloodPet.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(plains.isTapped()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @CardUsed({Shock.class})
    @DisplayName("Declining the cost increase after the target is chosen lets the caster choose the hand card; the other stays exiled")
    void decliningAfterTheTargetLeavesTheHandChoice() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        setLibrary(List.of(shock, bears));
        castInvasion();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Plains());

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(1));

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(shock);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        harness.assertLife(player2, 20);
    }

    private void castInvasion() {
        harness.setHand(player1, List.of(new InvasionOfAlara()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        gs.playCard(gd, player1, 0, 0, player2.getId(), null);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void setLibrary(List<com.github.laxika.magicalvibes.model.Card> cards) {
        harness.setLibrary(player1, cards);
    }

    @Test
    @DisplayName("Returns all exiled cards to the library when none qualify")
    void noQualifyingCardsReturnToLibrary() {
        Plains first = new Plains();
        InvasionOfAlara second = new InvasionOfAlara();
        setLibrary(List.of(first, second));

        castInvasion();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Skips nonland cards with mana value greater than four")
    void skipsExpensiveNonlandCards() {
        InvasionOfAlara expensive = new InvasionOfAlara();
        GrizzlyBears first = new GrizzlyBears();
        HillGiant second = new HillGiant();
        Plains untouched = new Plains();
        setLibrary(List.of(expensive, first, second, untouched));
        castInvasion();

        var search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(first, second);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, expensive);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == first
                && entry.getEntryType() == StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Declining to cast the only qualifying card puts it in hand")
    void declineOnlyQualifyingCardPutsItIntoHand() {
        CounselOfTheSoratami card = new CounselOfTheSoratami();
        Plains land = new Plains();
        setLibrary(List.of(land, card));
        castInvasion();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Awaken the Maelstrom cannot be cast without an opponent's permanent to target")
    void defeatWithoutLegalTargetsLeavesBattleExiled() {
        setLibrary(List.of());
        castInvasion();
        gd.playerBattlefields.get(player2.getId()).clear();
        var battle = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof InvasionOfAlara)
                .findFirst().orElseThrow();
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));

        harness.passBothPriorities();

        assertThat(gd.exiledCards).extracting(entry -> entry.card()).contains(battle.getCard());
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Defeating the Siege offers a choice before casting its targeted back face")
    void defeatOffersCastChoice() {
        setLibrary(List.of());
        castInvasion();
        harness.addToBattlefield(player2, new Plains());
        var battle = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof InvasionOfAlara)
                .findFirst().orElseThrow();
        battle.setCounterCount(CounterType.DEFENSE, 0);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(BattleDefeatSupport.class)
                .checkAfterDefenseRemoved(gd, battle));

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
    }

    @Test
    @DisplayName("Cards are exiled and named also when none qualifies")
    void exilesAndNamesCardsWhenNoneQualifies() {
        setLibrary(List.of(new Plains()));

        castInvasion();

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("exiles")
                && line.plainText().contains("Plains"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("bottom"));
    }

    @Test
    @DisplayName("Every card exiled before the free-cast choice is named")
    void namesTheExiledCards() {
        setLibrary(List.of(new Plains(), new GrizzlyBears()));

        castInvasion();

        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("exiles")
                && line.plainText().contains("Plains") && line.plainText().contains("Grizzly Bears"));
    }
}
