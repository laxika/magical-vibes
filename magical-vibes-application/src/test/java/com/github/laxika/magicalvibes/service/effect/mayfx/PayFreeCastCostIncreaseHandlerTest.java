package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastCardWithoutPayingManaCostIfAbleEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceSpellHandlerService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A free cast's payment asked once its targets were chosen and then declined answers the cast flow it came from as
 * declined; a hand offer's card, which left the hand as its cast began, goes back to it (CR 734.1).
 */
@ExtendWith(MockitoExtension.class)
class PayFreeCastCostIncreaseHandlerTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    @Mock private GameLogService gameLogService;
    @Mock private SpellCastingService spellCastingService;
    @Mock private MayCastHandlerService mayCastHandlerService;
    @Mock private CastCardWithoutPayingManaCostIfAbleEffectHandler castCardWithoutPayingManaCostIfAbleEffectHandler;
    @Mock private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Mock private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;

    private PayFreeCastCostIncreaseHandler handler;
    private GameData gd;
    private Player player;
    private Card card;

    @BeforeEach
    void setUp() {
        handler = new PayFreeCastCostIncreaseHandler(gameLogService);
        ReflectionTestUtils.setField(handler, "spellCastingService", spellCastingService);
        ReflectionTestUtils.setField(handler, "mayCastHandlerService", mayCastHandlerService);
        ReflectionTestUtils.setField(handler, "castCardWithoutPayingManaCostIfAbleEffectHandler",
                castCardWithoutPayingManaCostIfAbleEffectHandler);
        ReflectionTestUtils.setField(handler, "exileFreeCastQueueSupport", exileFreeCastQueueSupport);
        ReflectionTestUtils.setField(handler, "freeCastCostIncreaseSupport", freeCastCostIncreaseSupport);
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER_ID, "Alice");
        player = new Player(PLAYER_ID, "Alice");
        card = new Card();
        card.setName("Taxed Shock");
        card.setType(CardType.INSTANT);
    }

    private PermanentChoiceContext.HandCastSpellTarget handCastTarget() {
        return new PermanentChoiceContext.HandCastSpellTarget(card, PLAYER_ID, List.of(),
                StackEntryType.INSTANT_SPELL, 0, false, false, Zone.HAND, null, null, null);
    }

    private PendingMayAbility question(PayFreeCastCostIncreaseEffect.PausedCast origin) {
        UUID targetId = UUID.randomUUID();
        PayFreeCastCostIncreaseEffect.AfterTargets afterTargets = new PayFreeCastCostIncreaseEffect.AfterTargets(
                origin, handCastTarget(), targetId, List.of(targetId));
        return new PendingMayAbility(card, PLAYER_ID,
                List.of(new PayFreeCastCostIncreaseEffect(card.getId(), Zone.HAND, afterTargets)),
                GameText.plain("Pay {3}?"));
    }

    @Test
    @DisplayName("Declining a hand offer's {N} after its target returns the card to the hand and declines the offer")
    void decliningAHandOffersGenericCostAfterItsTargetDeclinesTheOffer() {
        PendingMayAbility offer = new PendingMayAbility(card, PLAYER_ID,
                List.of(new MayCastFromHandWithoutPayingManaCostEffect(false).payingRatherThanManaCost(2)),
                GameText.plain("Cast it?"));
        PayFreeCastCostIncreaseEffect.HandOfferCast handOffer =
                new PayFreeCastCostIncreaseEffect.HandOfferCast(offer, 2);

        handler.handle(gd, player, false, question(handOffer));

        verify(mayCastHandlerService).declineHandOfferAfterTargets(gd, player, handOffer, handCastTarget(), true);
        verify(mayCastHandlerService, never()).resumeHandOfferAfterCostDecision(any(), any(), any(), anyBoolean(),
                anyBoolean());
    }

    @Test
    @DisplayName("Declining a graveyard play's cost increase logs that it isn't paid and declines the play without a line")
    void decliningAGraveyardPlaysIncreaseLogsOnceAndDeclinesQuietly() {
        PayFreeCastCostIncreaseEffect.GraveyardPlay graveyardCast = new PayFreeCastCostIncreaseEffect.GraveyardPlay(
                new PendingMayAbility(card, PLAYER_ID, List.of(), GameText.plain("Play it?")), null, PLAYER_ID,
                false, false);

        handler.handle(gd, player, false, question(graveyardCast));

        verify(gameLogService).append(eq(gd), argThat(entry -> entry.plainText()
                .equals("Alice doesn't pay the cost increase of Taxed Shock.")));
        verify(mayCastHandlerService).resumeGraveyardCastAfterCostIncreaseDecision(gd, player, graveyardCast, false,
                true);
    }

    @Test
    @DisplayName("Declining a hand cast's cost increase after its target answers that cast as declined")
    void decliningAHandCastsIncreaseAfterItsTargetResumesTheCast() {
        handler.handle(gd, player, false, question(new PayFreeCastCostIncreaseEffect.HandCast()));

        verify(castCardWithoutPayingManaCostIfAbleEffectHandler).resumeAfterCostIncreaseDecision(gd, player, card,
                false);
        verify(mayCastHandlerService, never()).declineHandOfferAfterTargets(any(), any(), any(), any(),
                anyBoolean());
    }

    @Test
    @DisplayName("A cost unpayable once its targets are chosen answers the cast as declined, without asking")
    void unpayableAfterTargetsAnswersTheCastAsDeclined() {
        handler.abandonUnpayable(gd, PLAYER_ID, question(new PayFreeCastCostIncreaseEffect.HandCast()));

        verify(castCardWithoutPayingManaCostIfAbleEffectHandler).resumeAfterCostIncreaseDecision(eq(gd),
                argThat(caster -> caster.getId().equals(PLAYER_ID)), eq(card), eq(false));
        verify(spellCastingService, never()).payFreeCastCostIncreases(any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("An unpayable cast whose flow logs the uncast card itself adds no line of its own")
    void unpayableCastWhoseFlowLogsTheUncastCardLogsNothing() {
        handler.abandonUnpayable(gd, PLAYER_ID, question(new PayFreeCastCostIncreaseEffect.HandCast()));

        verify(gameLogService, never()).append(any(), any());
    }

    @Test
    @DisplayName("An unpayable hand offer logs that its card can't be cast and declines the offer without a line")
    void unpayableHandOfferLogsOnceAndDeclinesQuietly() {
        PendingMayAbility offer = new PendingMayAbility(card, PLAYER_ID,
                List.of(new MayCastFromHandWithoutPayingManaCostEffect(false)), GameText.plain("Cast it?"));
        PayFreeCastCostIncreaseEffect.HandOfferCast handOffer =
                new PayFreeCastCostIncreaseEffect.HandOfferCast(offer, 0);

        handler.abandonUnpayable(gd, PLAYER_ID, question(handOffer));

        verify(gameLogService).append(eq(gd), argThat(entry -> entry.plainText()
                .equals("Taxed Shock can't be cast: its cost can't be paid.")));
        verify(mayCastHandlerService).declineHandOfferAfterTargets(eq(gd),
                argThat(caster -> caster.getId().equals(PLAYER_ID)), eq(handOffer), eq(handCastTarget()), eq(true));
    }

    @Test
    @DisplayName("An unpayable graveyard play logs that its card can't be cast and declines it without a line")
    void unpayableGraveyardPlayLogsOnceAndDeclinesQuietly() {
        PayFreeCastCostIncreaseEffect.GraveyardPlay graveyardCast = new PayFreeCastCostIncreaseEffect.GraveyardPlay(
                new PendingMayAbility(card, PLAYER_ID, List.of(), GameText.plain("Play it?")), null, PLAYER_ID,
                false, false);

        handler.abandonUnpayable(gd, PLAYER_ID, question(graveyardCast));

        verify(gameLogService).append(eq(gd), argThat(entry -> entry.plainText()
                .equals("Taxed Shock can't be cast: its cost can't be paid.")));
        verify(mayCastHandlerService).resumeGraveyardCastAfterCostIncreaseDecision(eq(gd), any(), eq(graveyardCast),
                eq(false), eq(true));
    }

    @Test
    @DisplayName("Accepting a payment its pool can't cover with its targets' tax answers the cast as declined")
    void acceptingWithoutTheTargetingTaxDeclinesTheCast() {
        PendingMayAbility question = question(new PayFreeCastCostIncreaseEffect.HandCast());
        PayFreeCastCostIncreaseEffect.AfterTargets afterTargets = (PayFreeCastCostIncreaseEffect.AfterTargets)
                ((PayFreeCastCostIncreaseEffect) question.effects().getFirst()).paused();
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.HAND, 0,
                afterTargets.targetIds())).thenReturn(false);

        handler.handle(gd, player, true, question);

        verify(castCardWithoutPayingManaCostIfAbleEffectHandler).resumeAfterCostIncreaseDecision(gd, player, card,
                false);
    }

    private StackEntry graveyardCastEntry() {
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, PLAYER_ID, card.getName(), List.of(), 0,
                PLAYER_ID, null);
        entry.setTargetCardIds(List.of(UUID.randomUUID()));
        return entry;
    }

    private PendingMayAbility questionAfterGraveyardTargets(StackEntry entry) {
        return new PendingMayAbility(card, PLAYER_ID, List.of(new PayFreeCastCostIncreaseEffect(card.getId(),
                Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.AfterGraveyardTargets(
                        new PayFreeCastCostIncreaseEffect.HandCast(), entry, List.of()))), GameText.plain("Pay {1}?"));
    }

    @Test
    @DisplayName("Paying after the graveyard card targets moves the card out of its graveyard and goes on with the cast")
    void payingAfterGraveyardTargetsGoesOnWithTheCast() {
        StackEntry entry = graveyardCastEntry();
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.GRAVEYARD, 0, List.of()))
                .thenReturn(true);

        handler.handle(gd, player, true, questionAfterGraveyardTargets(entry));

        verify(spellCastingService).payFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.GRAVEYARD, 0, List.of());
        verify(freeCastCostIncreaseSupport).leaveZone(gd, card.getId(), Zone.GRAVEYARD,
                new PayFreeCastCostIncreaseEffect.HandCast());
        verify(exileFreeCastQueueSupport).completeCastAfterGraveyardTargets(gd, entry, entry.getTargetCardIds());
    }

    private PendingMayAbility graveyardCastManaQuestion(StackEntry entry) {
        return new PendingMayAbility(card, PLAYER_ID, List.of(new PayFreeCastCostIncreaseEffect(card.getId(),
                Zone.GRAVEYARD, new PayFreeCastCostIncreaseEffect.GraveyardCastMana(entry))),
                GameText.plain("Pay {1}{U}?"), card.getId(), "{1}{U}");
    }

    @Test
    @DisplayName("Accepting a graveyard cast's mana question goes on with its cast, which pays that mana")
    void acceptingAGraveyardCastsManaQuestionGoesOnWithItsCast() {
        StackEntry entry = graveyardCastEntry();

        handler.handle(gd, player, true, graveyardCastManaQuestion(entry));

        verify(exileFreeCastQueueSupport).resumeGraveyardCastAfterManaDecision(gd, entry, true);
        verify(spellCastingService, never()).canPayFreeCastCostIncreases(any(), any(), any(), any(), anyInt());
        verify(spellCastingService, never()).payFreeCastCostIncreases(any(), any(), any(), any(), anyInt());
    }

    @Test
    @DisplayName("Declining a graveyard cast's mana question goes on with its cast as declined")
    void decliningAGraveyardCastsManaQuestionDeclinesItsCast() {
        StackEntry entry = graveyardCastEntry();

        handler.handle(gd, player, false, graveyardCastManaQuestion(entry));

        verify(exileFreeCastQueueSupport).resumeGraveyardCastAfterManaDecision(gd, entry, false);
    }

    @Test
    @DisplayName("Declining after the graveyard card targets answers the cast it came from as declined")
    void decliningAfterGraveyardTargetsDeclinesTheCast() {
        StackEntry entry = graveyardCastEntry();

        handler.handle(gd, player, false, questionAfterGraveyardTargets(entry));

        verify(castCardWithoutPayingManaCostIfAbleEffectHandler).resumeAfterCostIncreaseDecision(gd, player, card,
                false);
        verify(exileFreeCastQueueSupport, never()).completeCastAfterGraveyardTargets(any(), any(), any());
    }

    @Test
    @DisplayName("Declining a queued card's payment after its graveyard card targets skips it as an uncast card")
    void decliningAQueuedCardAfterGraveyardTargetsSkipsIt() {
        StackEntry entry = graveyardCastEntry();
        entry.setCopy(true);
        PendingMayAbility question = new PendingMayAbility(card, PLAYER_ID, List.of(new PayFreeCastCostIncreaseEffect(
                card.getId(), Zone.EXILE, new PayFreeCastCostIncreaseEffect.AfterGraveyardTargets(
                        new PayFreeCastCostIncreaseEffect.QueueCast(), entry, List.of()))), GameText.plain("Pay {1}?"));

        handler.handle(gd, player, false, question);

        verify(exileFreeCastQueueSupport).resumePreparedCastAfterCostIncreaseDecision(gd,
                new PayFreeCastCostIncreaseEffect.QueueEntryCast(entry, card), Zone.EXILE, false);
        verify(exileFreeCastQueueSupport, never()).resumeAfterCostIncreaseDecision(any(), any(), any(),
                anyBoolean());
    }

    @Test
    @DisplayName("Declining after the graveyard card targets forgets the graveyard cast that paused for them")
    void decliningAfterGraveyardTargetsForgetsThePausedGraveyardCast() {
        StackEntry entry = graveyardCastEntry();
        gd.pausedGraveyardCasts.put(card.getId(), new GameData.PausedGraveyardCast(
                new PermanentChoiceContext.GraveyardCastSpellTarget(card, PLAYER_ID, List.of(),
                        StackEntryType.INSTANT_SPELL, true, true),
                GameText.plain("Bob"), false));

        handler.handle(gd, player, false, questionAfterGraveyardTargets(entry));

        assertThat(gd.pausedGraveyardCasts).isEmpty();
    }

    private PermanentChoiceContext.GraveyardCastSpellTarget graveyardCastTarget() {
        return new PermanentChoiceContext.GraveyardCastSpellTarget(card, PLAYER_ID, List.of(),
                StackEntryType.INSTANT_SPELL, true, true);
    }

    /** Has the mocked cost increase payment spend the one colorless mana in the caster's pool. */
    private void payingSpendsThePool(List<UUID> targetIds) {
        ManaPool pool = new ManaPool();
        pool.add(ManaColor.COLORLESS, 1);
        gd.playerManaPools.put(PLAYER_ID, pool);
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.GRAVEYARD, 0, targetIds))
                .thenReturn(true);
        when(spellCastingService.payFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.GRAVEYARD, 0, targetIds))
                .thenAnswer(call -> {
            gd.playerManaPools.put(PLAYER_ID, new ManaPool());
            return true;
        });
    }

    @Test
    @DisplayName("Paying after the graveyard card targets records the paid mana on the paused cast, to give it back")
    void payingAfterGraveyardTargetsRecordsThePaymentOnThePausedCast() {
        StackEntry entry = graveyardCastEntry();
        gd.pausedGraveyardCasts.put(card.getId(), new GameData.PausedGraveyardCast(graveyardCastTarget(), null, false));
        payingSpendsThePool(List.of());

        handler.handle(gd, player, true, questionAfterGraveyardTargets(entry));

        assertThat(gd.pausedGraveyardCasts.get(card.getId()).poolBeforeMana().get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying a graveyard cast's increase after its target hands the paid mana to the target choice's completion")
    void payingAGraveyardCastsIncreaseAfterItsTargetHandsThePaymentToItsCompletion() {
        PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService =
                mock(PermanentChoiceSpellHandlerService.class);
        ReflectionTestUtils.setField(handler, "permanentChoiceSpellHandlerService", permanentChoiceSpellHandlerService);
        UUID chosenId = UUID.randomUUID();
        payingSpendsThePool(List.of(chosenId));
        PendingMayAbility question = new PendingMayAbility(card, PLAYER_ID,
                List.of(new PayFreeCastCostIncreaseEffect(card.getId(), Zone.GRAVEYARD,
                        new PayFreeCastCostIncreaseEffect.AfterTargets(new PayFreeCastCostIncreaseEffect.HandCast(),
                                graveyardCastTarget(), chosenId, List.of(chosenId)))),
                GameText.plain("Pay {1}?"));

        handler.handle(gd, player, true, question);

        verify(permanentChoiceSpellHandlerService).handleGraveyardCastSpellTarget(gd, chosenId, graveyardCastTarget());
        assertThat(gd.pausedGraveyardCasts.get(card.getId()).poolBeforeMana().get(ManaColor.COLORLESS)).isEqualTo(1);
    }
}
