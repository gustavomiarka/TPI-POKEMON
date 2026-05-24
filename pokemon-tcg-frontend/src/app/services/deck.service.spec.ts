import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach, afterEach } from 'vitest';
import { DeckService, DeckResponse } from './deck.service';

describe('DeckService', () => {
  let service: DeckService;
  let originalFetch: any;
  let fetchMock: any;

  const mockDeck: DeckResponse = {
    id: 'deck-123',
    userId: 'user-123',
    name: 'Standard Water Deck',
    cards: [],
    isValid: true,
    validationErrors: []
  };

  beforeEach(() => {
    originalFetch = globalThis.fetch;
    fetchMock = vi.fn();
    globalThis.fetch = fetchMock;

    TestBed.configureTestingModule({
      providers: [DeckService]
    });
    service = TestBed.inject(DeckService);
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
  });

  it('should successfully instantiate DeckService', () => {
    expect(service).toBeTruthy();
  });

  // ==========================================
  // CREATE OR UPDATE DECK
  // ==========================================

  it('should successfully create or update a deck and return the response', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(mockDeck)
      })
    );

    const result = await service.createOrUpdateDeck('Standard Water Deck', 'user-123', ['card-1']);

    expect(result).toEqual(mockDeck);
    expect(fetchMock).toHaveBeenCalledWith('/api/decks', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ name: 'Standard Water Deck', userId: 'user-123', cardIds: ['card-1'] })
    });
  });

  it('should throw backend custom validation error when deck save is not ok', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false,
        json: () => Promise.resolve({ error: 'El mazo debe tener exactamente 60 cartas' })
      })
    );

    await expect(
      service.createOrUpdateDeck('Standard Water Deck', 'user-123', [])
    ).rejects.toThrow('El mazo debe tener exactamente 60 cartas');
  });

  it('should fallback to default error message on deck save fail if no error key is provided', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false,
        json: () => Promise.resolve({})
      })
    );

    await expect(
      service.createOrUpdateDeck('Standard Water Deck', 'user-123', [])
    ).rejects.toThrow('Error al guardar el mazo');
  });

  // ==========================================
  // GET USER DECKS
  // ==========================================

  it('should fetch and return all decks for a specific user ID', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve([mockDeck])
      })
    );

    const result = await service.getUserDecks('user-123');

    expect(result).toEqual([mockDeck]);
    expect(fetchMock).toHaveBeenCalledWith('/api/decks/user/user-123');
  });

  it('should throw an error if loading user decks fails', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await expect(service.getUserDecks('user-123')).rejects.toThrow('Error al cargar los mazos');
  });

  // ==========================================
  // GET DECK BY ID
  // ==========================================

  it('should fetch and return a deck by its deck ID', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(mockDeck)
      })
    );

    const result = await service.getDeck('deck-123');

    expect(result).toEqual(mockDeck);
    expect(fetchMock).toHaveBeenCalledWith('/api/decks/deck-123');
  });

  it('should throw an error if the deck ID is not found', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await expect(service.getDeck('invalid-deck')).rejects.toThrow('Mazo no encontrado');
  });

  // ==========================================
  // DELETE DECK
  // ==========================================

  it('should send a DELETE request and successfully delete a deck', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true
      })
    );

    await service.deleteDeck('deck-123');

    expect(fetchMock).toHaveBeenCalledWith('/api/decks/deck-123', {
      method: 'DELETE'
    });
  });

  it('should throw an error if deleting the deck fails', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await expect(service.deleteDeck('deck-123')).rejects.toThrow('Error al eliminar el mazo');
  });
});
