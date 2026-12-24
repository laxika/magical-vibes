import { Subject } from 'rxjs';
import { Router } from '@angular/router';
import { DeckBuilderComponent } from './deck-builder.component';
import { BrowseCardInfo, MessageType, WebsocketService } from '../../services/websocket.service';

describe('Commander deck builder', () => {
  function builder() {
    const sent: any[] = [];
    const messages = new Subject<any>();
    const ws = { availableDecks: [], availableSets: [], isConnected: () => true,
      getMessages: () => messages, onDisconnected: () => new Subject<void>(),
      send: (message: any) => sent.push(message) } as unknown as WebsocketService;
    const component = new DeckBuilderComponent({ navigate: () => {} } as unknown as Router, ws);
    component.ngOnInit();
    return { component, sent, messages };
  }
  const card = { setCode: 'TST', collectorNumber: '1', name: 'Commander', implemented: true,
    typeLine: 'Legendary Creature' } as BrowseCardInfo;
  const partner = { ...card, setCode: 'OTH', collectorNumber: '2', name: 'Partner' } as BrowseCardInfo;

  it('takes a second commander from the main deck, but no third, and returns either one', () => {
    const { component, sent } = builder();
    component.changeFormat('COMMANDER');
    component.deckEntries.set([{ cardInfo: card, count: 1 }, { cardInfo: partner, count: 2 }]);
    component.selectCommander(0, new Event('click'));
    component.selectCommander(0, new Event('click'));
    expect(component.commanders()).toEqual([{ cardInfo: card }, { cardInfo: partner }]);
    expect(component.deckCardCount()).toBe(1);
    component.selectCommander(0, new Event('click'));
    expect(component.commanders()).toEqual([{ cardInfo: card }, { cardInfo: partner }]);
    expect(component.deckCardCount()).toBe(1);
    component.validateDeck();
    expect(sent[0].deck.commanders).toEqual([{ setCode: 'TST', collectorNumber: '1', count: 1 },
      { setCode: 'OTH', collectorNumber: '2', count: 1 }]);
    component.clearCommander(0);
    expect(component.commanders()).toEqual([{ cardInfo: partner }]);
    expect(component.deckEntries().map(entry => [entry.cardInfo.name, entry.count])).toEqual([['Partner', 1], ['Commander', 1]]);
    component.ngOnDestroy();
  });

  it('moves one copy from the main deck into the commander slot', () => {
    const { component } = builder();
    component.changeFormat('COMMANDER');
    component.deckEntries.set([{ cardInfo: card, count: 2 }]);
    component.selectCommander(0, new Event('click'));
    expect(component.commanders()).toEqual([{ cardInfo: card }]);
    expect(component.deckCardCount()).toBe(1);
    component.clearCommander(0);
    expect(component.commanders()).toEqual([]);
    expect(component.deckCardCount()).toBe(2);
    component.ngOnDestroy();
  });

  it('saves an invalid draft with format, commander and sideboard intact', () => {
    const { component, sent } = builder();
    component.deckName.set('Draft'); component.changeFormat('COMMANDER'); component.commanders.set([{ cardInfo: card }]);
    component.sideboard.set([{ cardInfo: card, count: 1 }]);
    component.validation.set({ errors: ['Incorrect deck size'], legalityUpdatedAt: null });
    component.saveDeck();
    expect(sent[0]).toMatchObject({ type: MessageType.SAVE_DECK, name: 'Draft', format: 'COMMANDER',
      entries: [], commanders: [{ setCode: 'TST', collectorNumber: '1', count: 1 }],
      sideboard: [{ setCode: 'TST', collectorNumber: '1', count: 1 }] });
    component.ngOnDestroy();
  });

  const chooser = { ...card, name: 'Chooser', cardText: 'If Chooser is your commander, choose a color before the game begins. '
    + 'Chooser is the chosen color.\nPartner' } as BrowseCardInfo;

  it('sends the color chosen for a commander that asks for one, and forgets it with the commander', () => {
    const { component, sent } = builder();
    component.changeFormat('COMMANDER');
    component.deckEntries.set([{ cardInfo: chooser, count: 1 }, { cardInfo: partner, count: 1 }]);
    component.selectCommander(0, new Event('click'));
    component.selectCommander(0, new Event('click'));
    expect(component.commanders().map(commander => component.choosesColor(commander))).toEqual([true, false]);
    component.validateDeck();
    expect(sent[0].deck.commanders[0]).toEqual({ setCode: 'TST', collectorNumber: '1', count: 1 });
    component.validation.set({ errors: ['Choose a color for Chooser, your commander.'] });
    component.chooseCommanderColor(0, 'RED');
    expect(component.validation()).toBeNull();
    component.validateDeck();
    expect(sent[1].deck.commanders).toEqual([{ setCode: 'TST', collectorNumber: '1', count: 1, chosenColor: 'RED' },
      { setCode: 'OTH', collectorNumber: '2', count: 1 }]);
    component.chooseCommanderColor(0, '');
    component.validateDeck();
    expect(sent[2].deck.commanders[0]).toEqual({ setCode: 'TST', collectorNumber: '1', count: 1 });
    component.chooseCommanderColor(0, 'RED');
    component.clearCommander(0);
    component.selectCommander(0, new Event('click'));
    expect(component.commanders()).toEqual([{ cardInfo: partner }, { cardInfo: chooser }]);
    component.ngOnDestroy();
  });

  it('restores the chosen color of a saved commander', () => {
    const { component, messages, sent } = builder();
    messages.next({ type: MessageType.LOAD_DECK_RESPONSE, deck: { id: 'custom-1', name: 'Saved', format: 'COMMANDER', entries: [],
      sideboard: [], commanders: [{ setCode: 'TST', collectorNumber: '1', count: 1, chosenColor: 'GREEN' }] } });
    messages.next({ type: MessageType.CARD_LIST_RESPONSE, setCode: 'TST', cards: [chooser] });
    expect(component.commanders()).toEqual([{ cardInfo: chooser, chosenColor: 'GREEN' }]);
    component.validateDeck();
    expect(sent[sent.length - 1].deck.commanders[0].chosenColor).toBe('GREEN');
    component.ngOnDestroy();
  });

  it('hydrates a saved deck before allowing an update of its id', () => {
    const { component, messages, sent } = builder();
    messages.next({ type: MessageType.LOAD_DECK_RESPONSE, deck: { id: 'custom-1', name: 'Saved',
      format: 'COMMANDER', entries: [], sideboard: [], commanders: [{ setCode: 'TST', collectorNumber: '1', count: 1 },
        { setCode: 'OTH', collectorNumber: '2', count: 1 }] } });
    messages.next({ type: MessageType.CARD_LIST_RESPONSE, setCode: 'UNRELATED', cards: [] });
    expect(component.editingId()).toBeUndefined();
    messages.next({ type: MessageType.CARD_LIST_RESPONSE, setCode: 'TST', cards: [card] });
    expect(component.editingId()).toBeUndefined();
    messages.next({ type: MessageType.CARD_LIST_RESPONSE, setCode: 'OTH', cards: [partner] });
    expect(component.editingId()).toBe('custom-1');
    expect(component.commanders().map(commander => commander.cardInfo.name)).toEqual(['Commander', 'Partner']);
    component.saveDeck();
    expect(sent[sent.length - 1]).toMatchObject({ type: MessageType.SAVE_DECK, id: 'custom-1' });
    component.ngOnDestroy();
  });
});
