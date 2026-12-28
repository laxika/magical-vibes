package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.g.GladeOfThePumpSpells;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChitinousCrawler.class, GrizzlyBears.class, Plains.class, ThayanEvokers.class,
        GladeOfThePumpSpells.class})
class ChitinousCrawlerTest extends BaseCardTest {

    @Test
    void beginningOfCombatConjuresDuplicateOfTargetCreatureCard() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class))
                .isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        List<Card> graveyard = gd.playerGraveyards.get(player1.getId());
        assertThat(graveyard).hasSize(2);
        assertThat(graveyard).contains(target);
        assertThat(graveyard.stream()
                .filter(card -> !card.getId().equals(target.getId()))
                .map(Card::getName)
                .toList()).containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("The exiled card can't be cast once the ability has resolved")
    void descendCannotDeferCastingUntilAfterResolution() {
        GrizzlyBears target = new GrizzlyBears();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(target);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.activateAbility(player1, 0, 0, null, null);

        PendingInteraction.GraveyardExileCostChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardExileCostChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(0, 1, 2, 3, 4, 5, 6, 7);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(target.getId())).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        harness.addMana(player1, ManaColor.GREEN, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The exiled card can be cast while the ability resolves")
    void descendCanCastTheExiledCardWhileTheAbilityResolves() {
        GrizzlyBears target = new GrizzlyBears();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(target);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.findExiledCard(target.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(target.getId());
    }

    @Test
    @DisplayName("A land card exiled this way is played as the turn's land play while the ability resolves")
    void descendPlaysAnExiledLandAsTheLandPlay() {
        Plains land = new Plains();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(land);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(land.getId())).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(land.getId()));
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A land card exiled this way isn't offered when no land play is left, and stays in exile")
    void descendOffersNoLandWithoutALandPlayLeft() {
        Plains land = new Plains();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(land);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());
        gd.payLandDrop(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.findExiledCard(land.getId())).isNotNull();
    }

    @Test
    void descendCannotBeActivatedWithFewerThanEightPermanentCards() {
        harness.setGraveyard(player1, IntStream.range(0, 7)
                .mapToObj(ignored -> (Card) new Plains())
                .toList());
        harness.addToBattlefield(player1, new ChitinousCrawler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("8 or more permanent cards");
    }

    @Test
    void beginningOfCombatTargetsOnlyCreatureCardsInYourGraveyard() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target, new Plains()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).containsExactly(target);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    void beginningOfCombatDoesNotConjureWhenTargetLeavesGraveyard() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addToBattlefield(player1, new ChitinousCrawler());
        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.setGraveyard(player1, List.of());

        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    void beginningOfCombatDoesNotTriggerOnOpponentsTurn() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new ChitinousCrawler());
        harness.forceActivePlayer(player2);

        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    void beginningOfCombatDoesNothingWithoutCreatureCardsInYourGraveyard() {
        harness.setGraveyard(player1, List.of(new Plains()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    void descendCannotBeActivatedOutsideMainPhase() {
        harness.setGraveyard(player1, IntStream.range(0, 8)
                .mapToObj(ignored -> (Card) new Plains()).toList());
        harness.addToBattlefield(player1, new ChitinousCrawler());
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    void conjuringTheDuplicateTriggersConjureAbilities() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addToBattlefield(player1, new ChitinousCrawler());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The shared log names the player whose graveyard gets the duplicate, not \"your graveyard\"")
    void logNamesThePlayerWhoseGraveyardGetsTheDuplicate() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("your graveyard"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures a duplicate of Grizzly Bears into their graveyard."));
    }

    @Test
    @DisplayName("A land with a mana cost of its own is played only by paying it")
    void descendPlayPaysTheLandsOwnManaCost() {
        GladeOfThePumpSpells glade = exileGladeAndAcceptThePlay(true);

        harness.assertOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.findExiledCard(glade.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A land whose own mana cost can't be paid stays in exile and uses no land play")
    void descendPlayWithoutTheLandsManaCostLeavesItInExile() {
        GladeOfThePumpSpells glade = exileGladeAndAcceptThePlay(false);

        harness.assertNotOnBattlefield(player1, "Glade of the Pump Spells");
        assertThat(gd.findExiledCard(glade.getId())).isNotNull();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }

    private GladeOfThePumpSpells exileGladeAndAcceptThePlay(boolean withMana) {
        GladeOfThePumpSpells glade = new GladeOfThePumpSpells();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(glade);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());
        if (withMana) {
            harness.addMana(player1, ManaColor.GREEN, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
        }

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        return glade;
    }

    @Test
    @CardUsed({KazanduMammoth.class})
    @DisplayName("An exiled creature card with a land back face can be played as the land")
    void descendPlaysTheLandBackFaceOfACreatureCard() {
        KazanduMammoth mammoth = new KazanduMammoth();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(mammoth);
        IntStream.range(0, 7).mapToObj(ignored -> (Card) new Plains()).forEach(graveyard::add);
        harness.setGraveyard(player1, graveyard);
        harness.addToBattlefield(player1, new ChitinousCrawler());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Play Kazandu Valley");

        assertThat(findPermanent(player1, "Kazandu Valley").getOriginalCard()).isSameAs(mammoth);
        assertThat(gd.findExiledCard(mammoth.getId())).isNull();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }
}
