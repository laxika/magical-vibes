package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.cards.b.BelovedBeggar;
import com.github.laxika.magicalvibes.cards.b.BlexVexingPest;
import com.github.laxika.magicalvibes.cards.b.BruceBanner;
import com.github.laxika.magicalvibes.cards.g.GenerousSoul;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.s.SearchForBlex;
import com.github.laxika.magicalvibes.cards.t.TheIncredibleHulk;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.service.JacksonConfig;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BruceBanner.class, TheIncredibleHulk.class, BlexVexingPest.class, SearchForBlex.class,
        BelovedBeggar.class, GenerousSoul.class, GrizzlyBears.class, LightningStrike.class})
class StackEntryViewFactoryTest extends BaseCardTest {

    private final StackEntryViewFactory factory = new StackEntryViewFactory(new CardViewFactory());

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("A modal double-faced card's back-face creature spell shows its back face")
    void backFacePermanentSpellShowsItsBackFace() {
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, 1);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("The Incredible Hulk");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("A modal double-faced card's front-face spell shows its front face")
    void frontFaceSpellShowsItsFrontFace() {
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0, 0);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Bruce Banner");
        assertThat(card.backFaceUp()).isFalse();
    }

    @Test
    @DisplayName("A modal double-faced card's back-face sorcery spell shows its back face")
    void backFaceSorcerySpellShowsItsBackFace() {
        harness.setHand(player1, List.of(new BlexVexingPest()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castModalSorcery(player1, 0, 1, List.of());

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Search for Blex");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("A spell cast with disturb shows its back face")
    void disturbSpellShowsItsBackFace() {
        harness.setGraveyard(player1, List.of(new BelovedBeggar()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castFlashback(player1, 0);

        CardView card = stackCardView();
        assertThat(card.name()).isEqualTo("Generous Soul");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("An ability of a permanent that entered as its modal double-faced card's back face shows that back face")
    void abilityOfBackFaceUpPermanentShowsItsBackFace() {
        Permanent hulk = castAndResolveHulk();

        dealDamageTo(hulk);

        StackEntry trigger = gd.stack.getLast();
        CardView card = factory.create(trigger, List.of(), hulk, (shown, view) -> view).card();
        assertThat(card.name()).isEqualTo("The Incredible Hulk");
        assertThat(card.backFaceUp()).isTrue();
    }

    @Test
    @DisplayName("An ability of a back-face-up permanent is sent to the players with its back face up")
    void abilityOfBackFaceUpPermanentIsSentBackFaceUp() {
        Permanent hulk = castAndResolveHulk();

        dealDamageTo(hulk);
        harness.publishState();

        JsonNode card = latestStackTop().get("card");
        assertThat(card.get("name").asString()).isEqualTo("The Incredible Hulk");
        assertThat(card.get("backFaceUp").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("An ability of a front-face-up double-faced permanent shows its front face")
    void abilityOfFrontFaceUpPermanentShowsItsFrontFace() {
        Permanent bruce = addCreatureReady(player1, new BruceBanner());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, 1, null);

        CardView card = factory.create(gd.stack.getLast(), List.of(), bruce, (shown, view) -> view).card();
        assertThat(card.name()).isEqualTo("Bruce Banner");
        assertThat(card.backFaceUp()).isFalse();
    }

    private Permanent castAndResolveHulk() {
        harness.setHand(player1, List.of(new BruceBanner()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();
        return findPermanent(player1, "The Incredible Hulk");
    }

    private void dealDamageTo(Permanent permanent) {
        harness.setHand(player1, List.of(new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, permanent.getId());
        harness.passBothPriorities();
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
    }

    private JsonNode latestStackTop() {
        ObjectMapper json = new JacksonConfig().objectMapper();
        JsonNode top = null;
        for (String message : connectionOf(player2).getSentMessages()) {
            JsonNode stack = json.readTree(message).get("stack");
            if (stack != null && !stack.isEmpty()) {
                top = stack.get(stack.size() - 1);
            }
        }
        assertThat(top).as("a message with a stack").isNotNull();
        return top;
    }

    private CardView stackCardView() {
        return factory.create(gd.stack.getLast(), List.of(), null, (shown, view) -> view).card();
    }
}
