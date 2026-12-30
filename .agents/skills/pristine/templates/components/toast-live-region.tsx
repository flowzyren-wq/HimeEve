import React, { createContext, useCallback, useContext, useState, type ReactNode } from "react";

export interface ToastMessage {
  id: string;
  text: string;
  undoLabel?: string;
  onUndo?: () => void;
}

const ToastCtx = createContext<(msg: Omit<ToastMessage, "id">) => void>(() => {});

export const useToast = () => useContext(ToastCtx);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const pushToast = useCallback((msg: Omit<ToastMessage, "id">) => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
    setToasts((prev) => [...prev, { ...msg, id }]);
    // Actionable Undo toasts get >= 8000ms per WCAG 2.2.1; passive confirmations get 4500ms
    const ttl = msg.onUndo ? 8000 : 4500;
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, ttl);
  }, []);

  return (
    <ToastCtx.Provider value={pushToast}>
      {children}
      {/* Always pre-mounted in DOM so VoiceOver/NVDA register the live region before mutations! */}
      <div role="status" aria-live="polite" aria-atomic="false" className="toast-viewport">
        {toasts.map((t) => (
          <div key={t.id} className="toast-card">
            <span>{t.text}</span>
            {t.onUndo && (
              <button
                type="button"
                onClick={() => {
                  t.onUndo?.();
                  setToasts((prev) => prev.filter((x) => x.id !== t.id));
                }}
                className="toast-undo-btn"
              >
                {t.undoLabel || "Undo"}
              </button>
            )}
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}
