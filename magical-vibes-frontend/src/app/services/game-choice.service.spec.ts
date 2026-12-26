import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { GameChoiceService } from './game-choice.service';
import { Card, Game, InteractionPromptNotification, MessageType, Permanent, WebsocketService } from './websocket.service';

const ME = 'me';

function setup(game: Game | null = null) {
  const sent: any[] = [];
  const ws = { currentUser: { userId: ME }, send: (m: unknown) => sent.push(m) };
  TestBed.configureTestingModule({
    providers: [{ provide: WebsocketService, useValue: ws }],
  });
  const service = TestBed.inject(GameChoiceService);
  service.init(signal(game), () => [], () => [], () => 0);
  return { service, sent };
}

function prompt(p: Partial<InteractionPromptNotification>): InteractionPromptNotification {
  return { type: MessageType.INTERACTION_PROMPT, prompt: 'p', ...p } as InteractionPromptNotification;
}

function card(id: string, type = 'CREATURE'): Card {
  return { id, name: id, type } as unknown as Card;
}

describe('GameChoiceService permanent pick', () => {
  it('shows the choices that are cards in a graveyard or in exile and answers with the one picked', () => {
    const { service, sent } = setup();
    service.handleInteractionPrompt(prompt({
      shape: 'PERMANENT_PICK', permanentIds: ['bear', 'exiled'], playerIds: [], cards: [card('exiled')],
    }));
    expect(service.permanentChoiceCards.map(c => c.id)).toEqual(['exiled']);

    service.choosePermanent('exiled');

    expect(sent.length).toBe(1);
    expect(sent[0].id).toBe('exiled');
    expect(service.permanentChoiceCards).toEqual([]);
  });

  it('shows no cards when every choice is on the battlefield', () => {
    const { service } = setup();
    service.handleInteractionPrompt(prompt({ shape: 'PERMANENT_PICK', permanentIds: ['bear'], playerIds: [] }));
    expect(service.permanentChoiceCards).toEqual([]);
  });
});

describe('GameChoiceService multi-permanent pick', () => {
  it('does not answer below the minimum count', () => {
    const { service, sent } = setup();
    service.handleInteractionPrompt(prompt({
      shape: 'MULTI_PERMANENT_PICK', permanentIds: ['a', 'b', 'c'], minCount: 2, maxCount: 3,
    }));

    service.toggleMultiPermanentSelection('a');
    service.confirmMultiPermanentChoice();

    expect(sent.length).toBe(0);
    expect(service.choosingMultiplePermanents).toBe(true);
    expect(service.canConfirmMultiPermanentChoice).toBe(false);

    service.toggleMultiPermanentSelection('b');
    expect(service.canConfirmMultiPermanentChoice).toBe(true);
    service.confirmMultiPermanentChoice();

    expect(sent.length).toBe(1);
    expect(sent[0].ids).toEqual(['a', 'b']);
  });

  it('allows an empty answer when no minimum was sent', () => {
    const { service, sent } = setup();
    service.handleInteractionPrompt(prompt({
      shape: 'MULTI_PERMANENT_PICK', permanentIds: ['a'], maxCount: 1,
    }));

    service.confirmMultiPermanentChoice();

    expect(sent.length).toBe(1);
  });
});

describe('GameChoiceService graveyard index pick over a card pool', () => {
  it('shows the pool cards the server sent, not a guess from the graveyards', () => {
    const land = card('land', 'LAND');
    const bear = card('bear');
    const game = {
      playerIds: [ME, 'opp'], playerNames: ['Me', 'Opp'], graveyards: [[land], [bear]],
    } as unknown as Game;
    const { service, sent } = setup(game);
    service.handleInteractionPrompt(prompt({
      shape: 'GRAVEYARD_INDEX_PICK', cardIndices: [0, 1], cards: [land, bear], allGraveyards: true,
    }));

    const shown = service.graveyardChoiceCards;
    expect(shown.map(e => e.card.id)).toEqual(['land', 'bear']);
    expect(shown.map(e => e.owner)).toEqual(['Me', 'Opp']);

    service.chooseGraveyardCard(0);
    expect(sent[0].index).toBe(0);
  });

  it('shows a pool card that is not in a graveyard as exiled', () => {
    const bear = card('bear');
    const hidden = { id: 'hidden', name: 'Face-down card' } as unknown as Card;
    const game = {
      playerIds: [ME, 'opp'], playerNames: ['Me', 'Opp'], graveyards: [[], [bear]],
    } as unknown as Game;
    const { service } = setup(game);
    service.handleInteractionPrompt(prompt({
      shape: 'GRAVEYARD_INDEX_PICK', cardIndices: [0, 1], cards: [bear, hidden], allGraveyards: true,
    }));

    const shown = service.graveyardChoiceCards;
    expect(shown.map(e => e.card.name)).toEqual(['bear', 'Face-down card']);
    expect(shown.map(e => e.owner)).toEqual(['Opp', 'Exile']);
  });
});

describe('GameChoiceService looked-at cards distribution', () => {
  function distribute(destinations: string[], cardIds: string[]) {
    const ctx = setup();
    ctx.service.handleInteractionPrompt(prompt({
      shape: 'CARD_DISTRIBUTION', cards: cardIds.map(id => card(id)), options: destinations,
    }));
    return ctx;
  }

  it('asks for each destination in order and answers the card index for each', () => {
    const { service, sent } = distribute(['Hand', 'Top of library', 'Bottom of library'], ['a', 'b', 'c']);
    const library = service.library;

    expect(library.distributingCards).toBe(true);
    expect(library.distributionNextDestination).toBe('Hand');
    library.selectDistributionCard(2);
    expect(library.distributionNextDestination).toBe('Top of library');
    library.confirmDistribution();
    expect(sent.length).toBe(0);

    library.selectDistributionCard(0);

    expect(library.distributionComplete).toBe(true);
    expect(library.distributionPlacements.map(p => p.destination + ':' + p.card.id))
      .toEqual(['Hand:c', 'Top of library:a', 'Bottom of library:b']);
    library.confirmDistribution();
    expect(sent.length).toBe(1);
    expect(sent[0].shape).toBe('CARD_DISTRIBUTION');
    expect(sent[0].order).toEqual([2, 0, 1]);
    expect(library.distributingCards).toBe(false);
  });

  it('undoes the last placement', () => {
    const { service } = distribute(['Hand', 'Bottom of library', 'Exile'], ['a', 'b', 'c']);
    const library = service.library;

    library.selectDistributionCard(1);
    library.undoDistribution();

    expect(library.distributionAssigned).toEqual([]);
    expect(library.distributionNextDestination).toBe('Hand');
    expect(library.distributionAvailableCards.length).toBe(3);
  });

  it('puts the last card into the last destination with two cards', () => {
    const { service, sent } = distribute(['Hand', 'Graveyard'], ['a', 'b']);
    const library = service.library;

    library.selectDistributionCard(1);
    library.confirmDistribution();

    expect(sent[0].order).toEqual([1, 0]);
  });
});

describe('GameChoiceService cast step prompts', () => {
  const cast = { card: card('spell'), step: 'PAYMENT', cancellable: true };

  it('records the cast a prompt asks about and forgets it once the prompt is answered', () => {
    const { service } = setup();
    service.handleInteractionPrompt(prompt({ shape: 'LIST_PICK', options: ['Pay', "Don't cast it"], cast }));
    expect(service.casting.castInProgress()).toEqual(cast);
    service.chooseFromList('Pay');
    expect(service.casting.castInProgress()).toBeNull();
  });

  it('cancels the cast and closes its prompt', () => {
    const { service, sent } = setup();
    service.handleInteractionPrompt(prompt({ shape: 'LIST_PICK', options: ['Pay', "Don't cast it"], cast }));
    service.cancelCast();
    expect(sent).toEqual([{ type: MessageType.CANCEL_CAST }]);
    expect(service.choosingFromList).toBe(false);
    expect(service.casting.castInProgress()).toBeNull();
  });

  it('keeps the prompt open when its cast can\'t be cancelled', () => {
    const { service, sent } = setup();
    service.handleInteractionPrompt(prompt({ shape: 'MULTI_CARD_PICK', cards: [], cardIds: [],
      cast: { ...cast, step: 'GRAVEYARD_TARGETS', cancellable: false } }));
    service.cancelCast();
    expect(sent).toEqual([]);
    expect(service.choosingGraveyardCards).toBe(true);
  });

  it('answers the graveyard cards a cast exiles once the minimum is reached, never more than the maximum', () => {
    const { service, sent } = setup();
    const ids = ['a', 'b', 'c', 'd'];
    service.handleInteractionPrompt(prompt({ shape: 'MULTI_CARD_PICK', cards: ids.map(id => card(id)), cardIds: ids,
      minCount: 2, maxCount: 3, cast: { ...cast, step: 'COSTS' } }));
    expect(service.casting.castInProgress()?.step).toBe('COSTS');

    service.toggleGraveyardCardSelection(0);
    service.confirmGraveyardCardChoice();
    expect(sent).toEqual([]);
    expect(service.choosingGraveyardCards).toBe(true);

    [1, 2, 3].forEach(index => service.toggleGraveyardCardSelection(index));
    service.confirmGraveyardCardChoice();
    expect(sent.length).toBe(1);
    expect(sent[0].shape).toBe('MULTI_CARD_PICK');
    expect(sent[0].ids).toEqual(['a', 'b', 'c']);
    expect(service.choosingGraveyardCards).toBe(false);
    expect(service.casting.castInProgress()).toBeNull();
  });

  it('answers the permanents a cast sacrifices, and starts empty when the next cost asks again', () => {
    const { service, sent } = setup();
    const ask = prompt({ shape: 'MULTI_PERMANENT_PICK', permanentIds: ['a', 'b', 'c'], minCount: 1, maxCount: 1,
      cast: { ...cast, step: 'COSTS' } });
    service.handleInteractionPrompt(ask);
    service.toggleMultiPermanentSelection('b');
    service.confirmMultiPermanentChoice();
    expect(sent[0].shape).toBe('MULTI_PERMANENT_PICK');
    expect(sent[0].ids).toEqual(['b']);
    expect(service.casting.castInProgress()).toBeNull();

    service.handleInteractionPrompt(ask);
    expect(service.casting.castInProgress()?.step).toBe('COSTS');
    expect(service.multiPermanentSelectedIds().size).toBe(0);
    service.toggleMultiPermanentSelection('b');
    service.confirmMultiPermanentChoice();
    expect(sent[1].ids).toEqual(['b']);
  });

  it('lets mana sources be tapped while a cast waits on its payment', () => {
    const { service } = setup();
    const land = { id: 'forest', tapped: false, summoningSick: false,
      card: { type: 'LAND', activatedAbilities: [{ isManaAbility: true }] } } as unknown as Permanent;
    service.handleInteractionPrompt(prompt({ shape: 'LIST_PICK', options: ['Pay', "Don't cast it"], cast }));
    expect(service.payingMana).toBe(true);
    expect(service.canTapForMana(land)).toBe(true);
  });

  it('doesn\'t let mana sources be tapped for a list pick that isn\'t a payment', () => {
    const { service } = setup();
    const land = { id: 'forest', tapped: false, summoningSick: false,
      card: { type: 'LAND', activatedAbilities: [{ isManaAbility: true }] } } as unknown as Permanent;
    service.handleInteractionPrompt(prompt({ shape: 'LIST_PICK', options: ['Pay the kicker cost', "Don't pay the kicker cost"],
      cast: { ...cast, step: 'KICKER' } }));
    expect(service.payingMana).toBe(false);
    expect(service.canTapForMana(land)).toBe(false);
  });

  it('lets mana sources be tapped for a list with an option that pays mana, greyed out until the pool can pay it', () => {
    const { service, sent } = setup();
    const land = { id: 'forest', tapped: false, summoningSick: false,
      card: { type: 'LAND', activatedAbilities: [{ isManaAbility: true }] } } as unknown as Permanent;
    service.handleInteractionPrompt(prompt({ shape: 'LIST_PICK', manaPayment: true,
      options: ['Discard a card', 'Pay {2}', 'Lose 3 life'], disabledOptions: ['Pay {2}'] }));
    expect(service.canTapForMana(land)).toBe(true);

    service.updateListChoicePayable({ G: 1 });
    service.chooseFromList('Pay {2}');
    expect(sent.length).toBe(0);

    service.updateListChoicePayable({ G: 2 });
    service.chooseFromList('Pay {2}');
    expect(sent[0].choice).toBe('Pay {2}');
    expect(service.payingMana).toBe(false);
  });
});
