import { Injectable } from '@angular/core';
import { CardTemplate } from './card.service';

export interface DeckResponse {
  id: string;
  userId: string;
  name: string;
  cards: CardTemplate[];
  isValid: boolean;
  validationErrors: string[];
}

@Injectable({
  providedIn: 'root'
})
export class DeckService {

  async createOrUpdateDeck(name: string, userId: string, cardIds: string[]): Promise<DeckResponse> {
    const token = localStorage.getItem('token');
    const headers: HeadersInit = { 'Content-Type': 'application/json' };
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
    const res = await fetch('/api/decks', {
      method: 'POST',
      headers,
      body: JSON.stringify({ name, userId, cardIds })
    });

    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.error || 'Error al guardar el mazo');
    }
    return res.json();
  }

  async getUserDecks(userId: string): Promise<DeckResponse[]> {
    const token = localStorage.getItem('token');
    const url = `/api/decks/user/${userId}`;
    const res = token
      ? await fetch(url, { headers: { 'Authorization': `Bearer ${token}` } })
      : await fetch(url);
    if (!res.ok) {
      throw new Error('Error al cargar los mazos');
    }
    return res.json();
  }

  async getDeck(deckId: string): Promise<DeckResponse> {
    const token = localStorage.getItem('token');
    const url = `/api/decks/${deckId}`;
    const res = token
      ? await fetch(url, { headers: { 'Authorization': `Bearer ${token}` } })
      : await fetch(url);
    if (!res.ok) {
      throw new Error('Mazo no encontrado');
    }
    return res.json();
  }

  async deleteDeck(deckId: string): Promise<void> {
    const token = localStorage.getItem('token');
    const url = `/api/decks/${deckId}`;
    const res = token
      ? await fetch(url, { method: 'DELETE', headers: { 'Authorization': `Bearer ${token}` } })
      : await fetch(url, { method: 'DELETE' });
    if (!res.ok) {
      throw new Error('Error al eliminar el mazo');
    }
  }
}
