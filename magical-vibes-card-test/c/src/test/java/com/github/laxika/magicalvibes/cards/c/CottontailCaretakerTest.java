package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BloodstoneGoblin;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LurrusOfTheDreamDen;
import com.github.laxika.magicalvibes.cards.p.PaintersServant;
import com.github.laxika.magicalvibes.cards.v.VizierOfTheMenagerie;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CottontailCaretaker.class, BloodstoneGoblin.class, DoubleMajor.class, GlorySeeker.class,
        GrizzlyBears.class, PaintersServant.class, VizierOfTheMenagerie.class, LurrusOfTheDreamDen.class})
class CottontailCaretakerTest extends BaseCardTest {

    @Test
    @DisplayName("The chosen white creature card's paid offspring makes a 1/1 token copy")
    void perpetuallyGivesOffspringToChosenWhiteCreatureCardInHand() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), new GrizzlyBears(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCaretakerAndChoose(seeker);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castKickedCreature(player1, 1);
        resolveAllTriggers();

        assertThat(tokens()).singleElement().satisfies(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("Only white creature cards in your hand are offered")
    void offersOnlyWhiteCreatureCards() {
        GlorySeeker seeker = new GlorySeeker();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new CottontailCaretaker(), bears, seeker));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .containsExactly(seeker);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The granted offspring is optional")
    void grantedOffspringIsOptional() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castCaretakerAndChoose(seeker);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(tokens()).isEmpty();
    }

    @Test
    @DisplayName("The granted offspring follows the card to the top of its library and is paid when cast from there")
    void grantedOffspringIsPaidWhenCastFromTheTopOfTheLibrary() {
        GlorySeeker seeker = new GlorySeeker();
        harness.addToBattlefield(player1, new VizierOfTheMenagerie());
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCaretakerAndChoose(seeker);
        gd.playerHands.get(player1.getId()).remove(seeker);
        gd.playerDecks.get(player1.getId()).addFirst(seeker);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder()
                .costChoices(new CastCostChoices(null, List.of(), List.of(), null, false, true)).build());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(tokens()).singleElement()
                .satisfies(token -> assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The granted offspring follows the card to the graveyard and is paid when cast from there")
    void grantedOffspringIsPaidWhenCastFromTheGraveyard() {
        GlorySeeker seeker = new GlorySeeker();
        harness.addToBattlefield(player1, new LurrusOfTheDreamDen());
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCaretakerAndChoose(seeker);
        gd.playerHands.get(player1.getId()).remove(seeker);
        gd.playerGraveyards.get(player1.getId()).add(seeker);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromGraveyardPaying(player1, gd.playerGraveyards.get(player1.getId()).indexOf(seeker), null,
                CastCostChoices.paying(true, List.of()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(tokens()).singleElement()
                .satisfies(token -> assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cast from exile, a second granted offspring is paid as a repeated cost and makes a second token")
    void secondGrantedOffspringIsPaidWhenCastFromExile() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castCaretakerAndChoose(seeker);
        castCaretakerAndChoose(seeker);
        gd.playerHands.get(player1.getId()).remove(seeker);
        harness.setExile(player1, List.of(seeker));
        gd.grantExilePlayPermission(seeker.getId(), player1.getId(), Duration.PERMANENT);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castFromExilePaying(player1, seeker.getId(), null, CastCostChoices.paying(true, List.of("{1}")));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(tokens()).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cast from the top of the library, a second granted offspring is paid as a repeated cost")
    void secondGrantedOffspringIsPaidWhenCastFromTheTopOfTheLibrary() {
        GlorySeeker seeker = new GlorySeeker();
        harness.addToBattlefield(player1, new VizierOfTheMenagerie());
        harness.setHand(player1, List.of(new CottontailCaretaker(), new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        castCaretakerAndChoose(seeker);
        castCaretakerAndChoose(seeker);
        gd.playerHands.get(player1.getId()).remove(seeker);
        gd.playerDecks.get(player1.getId()).addFirst(seeker);

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder()
                .costChoices(CastCostChoices.paying(true, List.of("{1}"))).build());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(tokens()).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A copy of the spell doesn't copy the perpetually granted offspring")
    void spellCopyDoesNotCopyGrantedOffspring() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker, new DoubleMajor()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        castCaretakerAndChoose(seeker);

        harness.castKickedCreature(player1, 0);
        harness.castAndResolveInstant(player1, 0, seeker.getId());
        resolveAllTriggers();

        assertThat(tokens()).extracting(token -> gqs.getEffectivePower(gd, token))
                .containsExactlyInAnyOrder(2, 1);
    }

    @Test
    @DisplayName("Paying the granted offspring doesn't kick the spell")
    void payingGrantedOffspringDoesNotKickTheSpell() {
        GlorySeeker seeker = new GlorySeeker();
        Permanent goblin = harness.addToBattlefieldAndReturn(player1, new BloodstoneGoblin());
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        castCaretakerAndChoose(seeker);

        harness.castKickedCreature(player1, 0);
        resolveAllTriggers();

        assertThat(tokens()).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, goblin)).isEqualTo(2);
    }

    @Test
    @DisplayName("Resolves without a choice when there is no white creature card in hand")
    void resolvesWithoutChoiceWhenThereIsNoWhiteCreatureInHand() {
        harness.setHand(player1, List.of(new CottontailCaretaker(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Cottontail Caretaker");
        harness.assertInHand(player2, "Glory Seeker");
    }

    @Test
    @DisplayName("Resolves without a choice when the hand is empty")
    void resolvesWithoutChoiceWhenHandIsEmpty() {
        harness.setHand(player1, List.of(new CottontailCaretaker()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Cottontail Caretaker");
    }

    @Test
    @DisplayName("Paying one granted offspring doesn't pay another granted instance")
    void payingOneOffspringCostDoesNotPayAnotherGrantedInstance() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        castCaretakerAndChoose(seeker);
        castCaretakerAndChoose(seeker);

        harness.castKickedCreature(player1, 0);
        resolveAllTriggers();

        assertThat(tokens()).hasSize(1);
    }

    @Test
    @DisplayName("Paying one of the repeated granted offspring costs makes one token copy")
    void payingOneRepeatedOffspringCostCreatesOneCopy() {
        grantThreeOffspringInstances();
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}"));
        resolveAllTriggers();
        assertThat(tokens()).hasSize(1);
    }

    @Test
    @DisplayName("Paying two of the repeated granted offspring costs makes two token copies")
    void payingTwoRepeatedOffspringCostsCreatesTwoCopies() {
        grantThreeOffspringInstances();
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{1}", "{1}"));
        resolveAllTriggers();
        assertThat(tokens()).hasSize(2);
    }

    @Test
    @DisplayName("The log doesn't name the card chosen from the hand")
    void logDoesNotNameTheChosenHandCard() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        castCaretakerAndChoose(seeker);

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Glory Seeker"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("perpetually gains offspring {1}"));
    }

    @Test
    @DisplayName("A creature card in hand made white by Painter's Servant can be chosen")
    void offersCreatureCardMadeWhiteByPaintersServant() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefieldAndReturn(player2, new PaintersServant()).setChosenColor(CardColor.WHITE);
        harness.setHand(player1, List.of(new CottontailCaretaker(), bears));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        castCaretakerAndChoose(bears);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.perpetualAbilities(bears.getId())).isNotEmpty();
    }

    private void grantThreeOffspringInstances() {
        GlorySeeker seeker = new GlorySeeker();
        harness.setHand(player1, List.of(new CottontailCaretaker(), new CottontailCaretaker(),
                new CottontailCaretaker(), seeker));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        for (int i = 0; i < 3; i++) {
            castCaretakerAndChoose(seeker);
        }
    }

    /** Casts the Cottontail Caretaker first in hand and chooses {@code card} for its enters trigger. */
    private void castCaretakerAndChoose(Card card) {
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(card.getId()));
        resolveAllTriggers();
    }

    private List<Permanent> tokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }
}
