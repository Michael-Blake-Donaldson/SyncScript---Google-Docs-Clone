import { create } from "zustand";

type AppState = {
  workspaceId?: string;
  setWorkspaceId: (workspaceId: string) => void;
  darkMode: boolean;
  toggleDarkMode: () => void;
};

export const useAppStore = create<AppState>((set) => ({
  workspaceId: undefined,
  setWorkspaceId: (workspaceId) => set({ workspaceId }),
  darkMode: true,
  toggleDarkMode: () => set((state) => ({ darkMode: !state.darkMode })),
}));
