package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A free cast's payment asked once its targets were chosen: paid, the cast goes on with those targets; declined or
 * unpayable, the cast flow it came from is answered as declined (CR 601.2h, 734.1).
 */
@ExtendWith(MockitoExtension.class)
class PayFreeCastCostIncreaseHandlerTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    @Mock private GameLogService gameLogService;
    @Mock private SpellCastingService spellCastingService;
    @Mock private ExileFreeCastSupport exileFreeCastSupport;
    @Mock private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Mock private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @Mock private PermanentChoiceSpellHandlerService permanentChoiceSpellHandlerService;

    private PayFreeCastCostIncreaseHandler handler;
    private GameData gd;
    private Player player;
    private Card card;

    @BeforeEach
    void setUp() {
        handler = new PayFreeCastCostIncreaseHandler(gameLogService);
        ReflectionTestUtils.setField(handler, "spellCastingService", spellCastingService);
        ReflectionTestUtils.setField(handler, "exileFreeCastSupport", exileFreeCastSupport);
        ReflectionTestUtils.setField(handler, "exileFreeCastQueueSupport", exileFreeCastQueueSupport);
        ReflectionTestUtils.setField(handler, "freeCastCostIncreaseSupport", freeCastCostIncreaseSupport);
        ReflectionTestUtils.setField(handler, "permanentChoiceSpellHandlerService", permanentChoiceSpellHandlerService);
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER_ID, "Alice");
        player = new Player(PLAYER_ID, "Alice");
        card = new Card();
        card.setName("Taxed Shock");
        card.setType(CardType.INSTANT);
    }

    private PermanentChoiceContext.ExileCastSpellTarget exileCastTarget() {
        return new PermanentChoiceContext.ExileCastSpellTarget(card, PLAYER_ID, List.of(),
                StackEntryType.INSTANT_SPELL, false);
    }

    private PendingMayAbility question(PayFreeCastCostIncreaseEffect.PausedCast origin, UUID targetId) {
        PayFreeCastCostIncreaseEffect.AfterTargets afterTargets = new PayFreeCastCostIncreaseEffect.AfterTargets(
                origin, exileCastTarget(), targetId, List.of(targetId));
        return new PendingMayAbility(card, PLAYER_ID,
                List.of(new PayFreeCastCostIncreaseEffect(card.getId(), Zone.EXILE, afterTargets)),
                GameText.plain("Pay {3}?"));
    }

    @Test
    @DisplayName("Declining a queued card's cost increase after its target logs it and skips the card")
    void decliningAQueuedCardsIncreaseAfterItsTargetSkipsIt() {
        handler.handle(gd, player, false, question(new PayFreeCastCostIncreaseEffect.QueueCast(), UUID.randomUUID()));

        verify(gameLogService).append(eq(gd), argThat(entry -> entry.plainText()
                .equals("Alice doesn't pay the cost increase of Taxed Shock.")));
        verify(exileFreeCastQueueSupport).resumeAfterCostIncreaseDecision(gd, PLAYER_ID, card.getId(), false);
        verify(spellCastingService, never()).payFreeCastCostIncreases(any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    @DisplayName("Declining forgets the haste the cast would have given the spell")
    void decliningForgetsGrantedHaste() {
        gd.spellsGrantedHasteOnEntry.add(card.getId());

        handler.handle(gd, player, false, question(new PayFreeCastCostIncreaseEffect.QueueCast(), UUID.randomUUID()));

        assertThat(gd.spellsGrantedHasteOnEntry).doesNotContain(card.getId());
    }

    @Test
    @DisplayName("An unpayable exile cast leaves the uncast card's log line to its own flow and answers it as declined")
    void unpayableExileCastLogsNothingAndDeclines() {
        FreeCastKickerOffer offer = new FreeCastKickerOffer(false, false, false, true, 0);

        handler.abandonUnpayable(gd, PLAYER_ID,
                question(new PayFreeCastCostIncreaseEffect.ExileCast(offer), UUID.randomUUID()));

        verify(gameLogService, never()).append(any(), any());
        verify(exileFreeCastSupport).resumeAfterCostIncreaseDecision(eq(gd),
                argThat(caster -> caster.getId().equals(PLAYER_ID)), eq(card.getId()), eq(offer), eq(false));
    }

    @Test
    @DisplayName("An unpayable queued card logs that it can't be cast and skips it")
    void unpayableQueuedCardLogsOnceAndSkipsIt() {
        handler.abandonUnpayable(gd, PLAYER_ID,
                question(new PayFreeCastCostIncreaseEffect.QueueCast(), UUID.randomUUID()));

        verify(gameLogService).append(eq(gd), argThat(entry -> entry.plainText()
                .equals("Taxed Shock can't be cast: its cost can't be paid.")));
        verify(exileFreeCastQueueSupport).resumeAfterCostIncreaseDecision(gd, PLAYER_ID, card.getId(), false);
    }

    @Test
    @DisplayName("Accepting a payment the pool can't cover with its targets' tax answers the cast as declined")
    void acceptingWithoutTheTargetingTaxDeclinesTheCast() {
        UUID targetId = UUID.randomUUID();
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.EXILE, 0,
                List.of(targetId))).thenReturn(false);

        handler.handle(gd, player, true, question(new PayFreeCastCostIncreaseEffect.QueueCast(), targetId));

        verify(exileFreeCastQueueSupport).resumeAfterCostIncreaseDecision(gd, PLAYER_ID, card.getId(), false);
        verify(permanentChoiceSpellHandlerService, never()).handleExileCastSpellTarget(any(), any(), any());
    }

    @Test
    @DisplayName("Paying after the target pays the increase, moves the card and completes the target choice again")
    void payingAfterTheTargetCompletesTheTargetChoice() {
        UUID targetId = UUID.randomUUID();
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.EXILE, 0,
                List.of(targetId))).thenReturn(true);

        handler.handle(gd, player, true, question(new PayFreeCastCostIncreaseEffect.QueueCast(), targetId));

        verify(spellCastingService).payFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.EXILE, 0, List.of(targetId));
        verify(freeCastCostIncreaseSupport).leaveZone(gd, card.getId(), Zone.EXILE,
                new PayFreeCastCostIncreaseEffect.QueueCast());
        verify(permanentChoiceSpellHandlerService).handleExileCastSpellTarget(gd, targetId, exileCastTarget());
        assertThat(gd.freeCastTargetsChosenBeforePayment).contains(card.getId());
    }

    private StackEntry graveyardTargetingEntry() {
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, PLAYER_ID, card.getName(), List.of(), 0,
                PLAYER_ID, null);
        entry.setTargetCardIds(List.of(UUID.randomUUID()));
        return entry;
    }

    private PendingMayAbility questionAfterGraveyardTargets(StackEntry entry) {
        return new PendingMayAbility(card, PLAYER_ID, List.of(new PayFreeCastCostIncreaseEffect(card.getId(),
                Zone.EXILE, new PayFreeCastCostIncreaseEffect.AfterGraveyardTargets(
                        new PayFreeCastCostIncreaseEffect.QueueCast(), entry, List.of()))), GameText.plain("Pay {1}?"));
    }

    @Test
    @DisplayName("Paying after the graveyard card targets moves the card out of its zone and goes on with the cast")
    void payingAfterGraveyardTargetsGoesOnWithTheCast() {
        StackEntry entry = graveyardTargetingEntry();
        when(spellCastingService.canPayFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.EXILE, 0, List.of()))
                .thenReturn(true);

        handler.handle(gd, player, true, questionAfterGraveyardTargets(entry));

        verify(spellCastingService).payFreeCastCostIncreases(gd, PLAYER_ID, card, Zone.EXILE, 0, List.of());
        verify(freeCastCostIncreaseSupport).leaveZone(gd, card.getId(), Zone.EXILE,
                new PayFreeCastCostIncreaseEffect.QueueCast());
        verify(exileFreeCastQueueSupport).completeCastAfterGraveyardTargets(gd, entry, entry.getTargetCardIds());
    }

    @Test
    @DisplayName("Declining a queued card's payment after its graveyard card targets skips it as an uncast card")
    void decliningAQueuedCardAfterGraveyardTargetsSkipsIt() {
        StackEntry entry = graveyardTargetingEntry();
        entry.setCopy(true);

        handler.handle(gd, player, false, questionAfterGraveyardTargets(entry));

        verify(exileFreeCastQueueSupport).resumePreparedCastAfterCostIncreaseDecision(gd,
                new PayFreeCastCostIncreaseEffect.QueueEntryCast(entry, card), Zone.EXILE, false);
        verify(exileFreeCastQueueSupport, never()).resumeAfterCostIncreaseDecision(any(), any(), any(),
                anyBoolean());
        verify(exileFreeCastQueueSupport, never()).completeCastAfterGraveyardTargets(any(), any(), any());
    }
}
