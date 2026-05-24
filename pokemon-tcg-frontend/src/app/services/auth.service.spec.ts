import { TestBed } from '@angular/core/testing';
import { vi, describe, it, expect, beforeEach, afterEach } from 'vitest';
import { AuthService, UserSession } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let originalFetch: any;
  let originalLocalStorage: any;
  let fetchMock: any;
  let localStorageMock: any;

  const mockUser: UserSession = {
    id: 'user-123',
    username: 'TrainerRed',
    theme: 'dark',
    token: 'mock-jwt-token-xyz'
  };

  beforeEach(() => {
    // Mock fetch
    originalFetch = globalThis.fetch;
    fetchMock = vi.fn();
    globalThis.fetch = fetchMock;

    // Mock localStorage
    originalLocalStorage = globalThis.localStorage;
    const store: Record<string, string> = {};
    localStorageMock = {
      getItem: vi.fn((key) => store[key] || null),
      setItem: vi.fn((key, val) => { store[key] = val ? val.toString() : ''; }),
      removeItem: vi.fn((key) => { delete store[key]; }),
      clear: vi.fn(() => { for (const k in store) delete store[k]; })
    };
    Object.defineProperty(globalThis, 'localStorage', {
      value: localStorageMock,
      writable: true,
      configurable: true
    });
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    Object.defineProperty(globalThis, 'localStorage', {
      value: originalLocalStorage,
      writable: true,
      configurable: true
    });
  });

  // ==========================================
  // STARTUP & LOCAL STORAGE CASES
  // ==========================================

  it('should restore session from localStorage on startup if present', () => {
    localStorageMock.setItem('pokemontcg_session', JSON.stringify(mockUser));

    // Instantiate service to trigger constructor cache check
    service = TestBed.inject(AuthService);

    expect(localStorageMock.getItem).toHaveBeenCalledWith('pokemontcg_session');
    expect(service.session()).toEqual(mockUser);
    expect(service.isLoggedIn()).toBe(true);
    expect(service.theme()).toBe('dark');
  });

  it('should clean cache and initialize as null on startup if localStorage JSON is corrupted', () => {
    localStorageMock.setItem('pokemontcg_session', '{corrupt-json');

    service = TestBed.inject(AuthService);

    expect(localStorageMock.removeItem).toHaveBeenCalledWith('pokemontcg_session');
    expect(service.session()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
    expect(service.theme()).toBe('dark'); // default theme
  });

  // ==========================================
  // LOGIN FLOWS
  // ==========================================

  it('should execute login successfully, update signal, and write cache', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve({ user: mockUser, token: 'mock-jwt-token-xyz' })
      })
    );

    service = TestBed.inject(AuthService);
    const result = await service.login('TrainerRed', 'password123');

    expect(result).toEqual(mockUser);
    expect(fetchMock).toHaveBeenCalledWith('/api/users/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'TrainerRed', password: 'password123' })
    });
    expect(service.session()).toEqual(mockUser);
    expect(localStorageMock.setItem).toHaveBeenCalledWith('pokemontcg_session', JSON.stringify(mockUser));
  });

  it('should throw an error and keep state clean if login fails', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false,
        json: () => Promise.resolve({ error: 'Credenciales inválidas' })
      })
    );

    service = TestBed.inject(AuthService);

    await expect(service.login('TrainerRed', 'wrong_pass')).rejects.toThrow('Credenciales inválidas');
    expect(service.session()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  // ==========================================
  // REGISTER FLOWS
  // ==========================================

  it('should execute register successfully, update signal, and cache it', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve({ user: mockUser, token: 'mock-jwt-token-xyz' })
      })
    );

    service = TestBed.inject(AuthService);
    const result = await service.register('TrainerRed', 'password123', 'dark');

    expect(result).toEqual(mockUser);
    expect(fetchMock).toHaveBeenCalledWith('/api/users/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'TrainerRed', password: 'password123', theme: 'dark' })
    });
    expect(service.session()).toEqual(mockUser);
    expect(localStorageMock.setItem).toHaveBeenCalledWith('pokemontcg_session', JSON.stringify(mockUser));
  });

  it('should throw an error and keep state clean if registration fails', async () => {
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false,
        json: () => Promise.resolve({ error: 'El usuario ya existe' })
      })
    );

    service = TestBed.inject(AuthService);

    await expect(service.register('TrainerRed', 'password123')).rejects.toThrow('El usuario ya existe');
    expect(service.session()).toBeNull();
  });

  // ==========================================
  // THEME UPDATE FLOWS
  // ==========================================

  it('should update theme successfully on backend, signal, and local cache when logged in', async () => {
    // Bootstrap with active user
    localStorageMock.setItem('pokemontcg_session', JSON.stringify(mockUser));
    localStorageMock.setItem('token', 'mock-jwt-token-xyz');
    service = TestBed.inject(AuthService);

    const updatedUser = { ...mockUser, theme: 'light' };
    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: true,
        json: () => Promise.resolve(updatedUser)
      })
    );

    await service.updateTheme('light');

    expect(fetchMock).toHaveBeenCalledWith('/api/users/user-123/theme?theme=light', {
      method: 'PUT',
      headers: {
        'Authorization': 'Bearer mock-jwt-token-xyz'
      }
    });
    expect(service.session()).toEqual(updatedUser);
    expect(service.theme()).toBe('light');
    expect(localStorageMock.setItem).toHaveBeenCalledWith('pokemontcg_session', JSON.stringify(updatedUser));
  });

  it('should do nothing and make no fetch call if trying to update theme when not logged in', async () => {
    service = TestBed.inject(AuthService);

    await service.updateTheme('light');

    expect(fetchMock).not.toHaveBeenCalled();
    expect(service.theme()).toBe('dark');
  });

  it('should not update local state if theme update call to server fails', async () => {
    localStorageMock.setItem('pokemontcg_session', JSON.stringify(mockUser));
    service = TestBed.inject(AuthService);

    fetchMock.mockImplementationOnce(() =>
      Promise.resolve({
        ok: false
      })
    );

    await service.updateTheme('light');

    expect(fetchMock).toHaveBeenCalled();
    // Local state remains dark
    expect(service.session()).toEqual(mockUser);
    expect(service.theme()).toBe('dark');
  });

  // ==========================================
  // LOGOUT FLOWS
  // ==========================================

  it('should clear signals and remove cache on logout', () => {
    localStorageMock.setItem('pokemontcg_session', JSON.stringify(mockUser));
    service = TestBed.inject(AuthService);

    expect(service.isLoggedIn()).toBe(true);

    service.logout();

    expect(service.session()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
    expect(localStorageMock.removeItem).toHaveBeenCalledWith('pokemontcg_session');
  });
});
